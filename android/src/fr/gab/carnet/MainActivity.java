package fr.gab.carnet;

import android.app.Activity;
import android.content.ContentValues;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Base64;
import android.view.View;
import android.view.Gravity;
import android.view.ViewGroup;
import android.view.animation.OvershootInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.webkit.CookieManager;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import org.json.JSONObject;

public class MainActivity extends Activity {
    static final String START = "https://claude.ai/artifact/Xs3jbANtJeFDpBSprxMx7v";
    static final int PICK = 42;
    static final String FULL = "(function(){if(location.pathname.indexOf('/artifact/')<0||window.__carnetFull)return;window.__carnetFull=1;var css=';position:fixed!important;left:0!important;top:0!important;right:0!important;bottom:0!important;width:100vw!important;height:100%!important;max-width:none!important;max-height:none!important;border:0!important;margin:0!important;z-index:2147483647!important';function fix(){var b=null,ba=0;[].forEach.call(document.querySelectorAll('iframe'),function(f){var r=f.getBoundingClientRect(),a=r.width*r.height;if(a>ba){ba=a;b=f}});if(b&&ba>40000&&b.getAttribute('data-carnet')!=='1'){b.setAttribute('data-carnet','1');b.style.cssText+=css}}fix();new MutationObserver(fix).observe(document.documentElement,{childList:true,subtree:true});setInterval(fix,2000)})();";
    static final long SHOT_MAX = 10 * 60 * 1000;
    FrameLayout root;
    WebView web;
    boolean needLoad = false;
    long lastGone = 0;
    static volatile boolean visible = false;
    FrameLayout splash;
    boolean animDone = false, pageDone = false, hidden = false;
    Handler h = new Handler(Looper.getMainLooper());
    ValueCallback<Uri[]> pending;
    Uri cameraUri;
    /** Photo reçue alors que la page qui l'attendait n'existe plus (Android a fermé l'app pendant la prise de vue). */
    volatile Uri lostPhoto;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (b == null) clearShot();
        else { cameraUri = b.getParcelable("cameraUri"); lostPhoto = b.getParcelable("lostPhoto"); }
        root = new FrameLayout(this);
        makeWeb();
        if (b == null) { buildSplash(root); } else { hidden = true; }
        setContentView(root);
        Notif.channels(this);
        Notif.scheduleMeal(this);
        if (android.os.Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 7);
        }
        if (b == null || web.restoreState(b) == null) web.loadUrl(START);
    }

    void makeWeb() {
        web = new WebView(this);
        web.setBackgroundColor(Color.parseColor("#120a1f"));
        root.addView(web, 0, new FrameLayout.LayoutParams(-1, -1));
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setSupportMultipleWindows(false);
        s.setJavaScriptCanOpenWindowsAutomatically(true);
        web.addJavascriptInterface(new Bridge(this), "GLiftNative");
        CookieManager cm = CookieManager.getInstance();
        cm.setAcceptCookie(true);
        cm.setAcceptThirdPartyCookies(web, true);
        web.setWebViewClient(new Client());
        web.setWebChromeClient(new Chrome());
    }
    class Client extends WebViewClient {
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                Uri u = r.getUrl();
                String scheme = u.getScheme() == null ? "" : u.getScheme();
                String host = u.getHost() == null ? "" : u.getHost();
                if ((scheme.equals("https") || scheme.equals("http")) && (host.endsWith("claude.ai") || host.endsWith("anthropic.com") || host.endsWith("claudeusercontent.com"))) return false;
                try { startActivity(new Intent(Intent.ACTION_VIEW, u)); } catch (Exception e) { }
                return true;
            }
            @Override public void onPageFinished(WebView v, String url) { CookieManager.getInstance().flush(); v.evaluateJavascript(FULL, null); h.postDelayed(() -> { pageDone = true; maybeHide(); }, 600); }
            /** Android a coupé le moteur de la page (mémoire) : on la recharge au lieu de laisser l'app planter. */
            @Override public boolean onRenderProcessGone(WebView v, RenderProcessGoneDetail d) {
                if (v != web) return true;
                long now = System.currentTimeMillis();
                if (visible && now - lastGone < 10000) return false;
                lastGone = now;
                pending = null;
                root.removeView(web);
                web.destroy();
                makeWeb();
                if (visible) web.loadUrl(START); else needLoad = true;
                return true;
            }
            @Override public void onPageCommitVisible(WebView v, String url) { v.evaluateJavascript(FULL, null); }
    }
    class Chrome extends WebChromeClient {
            @Override public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (pending != null) pending.onReceiveValue(null);
                pending = cb;
                Intent pick = new Intent(Intent.ACTION_GET_CONTENT);
                pick.addCategory(Intent.CATEGORY_OPENABLE);
                pick.setType("image/*");
                Intent chooser = Intent.createChooser(pick, "Choisir une photo");
                try {
                    ContentValues cv = new ContentValues();
                    cv.put(MediaStore.Images.Media.DISPLAY_NAME, "carnet_" + System.currentTimeMillis() + ".jpg");
                    cv.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
                    cameraUri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cv);
                    if (cameraUri != null) {
                        Intent cam = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
                        cam.putExtra(MediaStore.EXTRA_OUTPUT, cameraUri);
                        cam.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
                        chooser.putExtra(Intent.EXTRA_INITIAL_INTENTS, new Intent[]{cam});
                    }
                } catch (Exception e) { cameraUri = null; }
                try { startActivityForResult(chooser, PICK); }
                catch (Exception e) { pending.onReceiveValue(null); pending = null; return false; }
                return true;
            }
    }

    int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    void buildSplash(FrameLayout root) {
        splash = new FrameLayout(this);
        splash.setBackgroundColor(Color.parseColor("#120a1f"));
        splash.setClickable(true);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        ImageView disc = new ImageView(this);
        disc.setImageResource(R.drawable.splash_gl);
        disc.setAdjustViewBounds(true);
        col.addView(disc, new LinearLayout.LayoutParams(dp(170), -2));
        View bar = new View(this);
        android.graphics.drawable.GradientDrawable gd = new android.graphics.drawable.GradientDrawable();
        gd.setColor(Color.parseColor("#25e2ff"));
        gd.setCornerRadius(dp(4));
        bar.setBackground(gd);
        LinearLayout.LayoutParams lb = new LinearLayout.LayoutParams(dp(170), dp(8));
        lb.topMargin = dp(14);
        col.addView(bar, lb);
        TextView name = new TextView(this);
        name.setText("G-Lift");
        name.setTextColor(Color.WHITE);
        name.setTextSize(30);
        name.setTypeface(Typeface.create("sans-serif-black", Typeface.BOLD));
        name.setLetterSpacing(0.04f);
        name.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.topMargin = dp(18);
        col.addView(name, lp);
        TextView sub = new TextView(this);
        sub.setText("Ton carnet de salle");
        sub.setTextColor(Color.parseColor("#bfa6d6"));
        sub.setTextSize(15);
        sub.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(-2, -2);
        lp2.topMargin = dp(4);
        col.addView(sub, lp2);
        splash.addView(col, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        root.addView(splash, new FrameLayout.LayoutParams(-1, -1));

        disc.setAlpha(0f); disc.setScaleX(0.6f); disc.setScaleY(0.6f); disc.setTranslationY(dp(20));
        bar.setPivotX(0f); bar.setScaleX(0f);
        name.setAlpha(0f); name.setTranslationY(dp(24));
        sub.setAlpha(0f);
        disc.animate().alpha(1f).scaleX(1f).scaleY(1f).translationY(0f).setDuration(650).setInterpolator(new OvershootInterpolator(1.6f)).start();
        bar.animate().scaleX(1f).setStartDelay(450).setDuration(450).setInterpolator(new DecelerateInterpolator()).start();
        name.animate().alpha(1f).translationY(0f).setStartDelay(750).setDuration(450).setInterpolator(new DecelerateInterpolator()).start();
        sub.animate().alpha(1f).setStartDelay(1000).setDuration(400).start();
        h.postDelayed(() -> { animDone = true; maybeHide(); }, 1700);
        h.postDelayed(() -> { pageDone = true; maybeHide(); }, 7000);
    }

    void maybeHide() {
        if (hidden || splash == null || !animDone || !pageDone) return;
        hidden = true;
        final View sp = splash;
        sp.animate().alpha(0f).scaleX(1.06f).scaleY(1.06f).setStartDelay(0).setDuration(380).withEndAction(() -> {
            ViewGroup p = (ViewGroup) sp.getParent();
            if (p != null) p.removeView(sp);
        }).start();
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        if (req != PICK) { super.onActivityResult(req, res, data); return; }
        Uri picked = res == RESULT_OK && data != null ? data.getData() : null;
        if (picked == null && res == RESULT_OK) picked = cameraUri;
        if (cameraUri != null && !cameraUri.equals(picked)) {
            try { getContentResolver().delete(cameraUri, null, null); } catch (Exception e) { }
        }
        cameraUri = null;
        if (pending != null) {
            pending.onReceiveValue(picked == null ? null : new Uri[]{picked});
            pending = null;
            clearShot();
        } else lostPhoto = picked;
    }

    /* ---------- photo prise pendant qu'Android avait fermé l'app ---------- */
    void clearShot() { lostPhoto = null; Notif.prefs(this).edit().remove("shotCtx").remove("shotAt").apply(); }

    /** commit() et non apply() : l'app peut être tuée juste après l'ouverture de l'appareil photo. */
    void markShot(String ctx) { Notif.prefs(this).edit().putString("shotCtx", ctx).putLong("shotAt", System.currentTimeMillis()).commit(); }

    /** Ce que la page faisait quand elle a été coupée, avec la photo s'il y en a une ; "" s'il n'y a rien à reprendre. */
    String lostShot() {
        String ctx = Notif.prefs(this).getString("shotCtx", "");
        long age = System.currentTimeMillis() - Notif.prefs(this).getLong("shotAt", 0);
        if (ctx.isEmpty() || age < 0 || age > SHOT_MAX) return "";
        try {
            JSONObject o = new JSONObject().put("ctx", ctx);
            Uri u = lostPhoto;
            if (u != null) try { o.put("img", jpeg64(u)); } catch (Throwable e) { }
            return o.toString();
        } catch (Exception e) { return ""; }
    }

    /** Photo réduite (2048 px environ) et remise à l'endroit, en base64. */
    String jpeg64(Uri u) throws Exception {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        try (InputStream in = getContentResolver().openInputStream(u)) { BitmapFactory.decodeStream(in, null, o); }
        o.inSampleSize = 1;
        while (Math.max(o.outWidth, o.outHeight) / (o.inSampleSize * 2) >= 1536) o.inSampleSize *= 2;
        o.inJustDecodeBounds = false;
        Bitmap b;
        try (InputStream in = getContentResolver().openInputStream(u)) { b = BitmapFactory.decodeStream(in, null, o); }
        if (b == null) throw new Exception("image illisible");
        int rot = 0;
        try (InputStream in = getContentResolver().openInputStream(u)) {
            int k = new ExifInterface(in).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1);
            rot = k == ExifInterface.ORIENTATION_ROTATE_90 ? 90 : k == ExifInterface.ORIENTATION_ROTATE_180 ? 180 : k == ExifInterface.ORIENTATION_ROTATE_270 ? 270 : 0;
        } catch (Exception e) { }
        if (rot != 0) { Matrix m = new Matrix(); m.postRotate(rot); b = Bitmap.createBitmap(b, 0, 0, b.getWidth(), b.getHeight(), m, true); }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        b.compress(Bitmap.CompressFormat.JPEG, 88, out);
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP);
    }

    @Override protected void onSaveInstanceState(Bundle o) {
        super.onSaveInstanceState(o);
        if (!needLoad) web.saveState(o);
        o.putParcelable("cameraUri", cameraUri);
        o.putParcelable("lostPhoto", lostPhoto);
    }

    @Override public void onBackPressed() {
        if (web.canGoBack()) web.goBack(); else super.onBackPressed();
    }

    @Override protected void onPause() { super.onPause(); visible = false; CookieManager.getInstance().flush(); }
    @Override protected void onResume() { super.onResume(); visible = true; if (needLoad) { needLoad = false; web.loadUrl(START); } }
}
