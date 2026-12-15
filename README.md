# G-Lift

Carnet de musculation perso : séances en mode focus, charges reprises de la dernière fois, récap de fin de séance, progression (1RM estimé, records), nutrition avec estimation des macros par photo, suivi corporel (analyse, FFMI), conseils et bilan de la semaine.

## Structure

| Dossier | Contenu |
|---|---|
| `web/index.html` | L'application (une seule page HTML/CSS/JS) |
| `android/` | Application Android « coque » (WebView plein écran, icône GL, animation de lancement) |

## Fonctionnement

L'app web tourne comme **artifact Claude** (claude.ai). Elle utilise les capacités fournies par Claude via `claude.use(...)` :

- `db` : stockage des séances, repas, mesures et réglages
- `sample` : appels à Claude (estimation des macros, lecture de captures, pictogrammes, analyses)
- `assets` : images des exercices
- `ui`, `user`

Ouverte en dehors de Claude, la page s'affiche mais **rien n'est enregistré** et les fonctions Claude sont désactivées. Pour la rendre autonome, il faudrait remplacer ces appels par une base de données (Firebase, Supabase…) et l'API Anthropic.

## Construire l'APK

Voir `android/build.sh` (sans Gradle : aapt2, javac, D8, zipalign, apksigner).

```bash
cd android
SDK_DIR=/chemin/vers/sdk KS_PASS='ton-mot-de-passe' ./build.sh
```

L'APK charge l'URL de l'artifact définie dans `android/src/fr/gab/carnet/MainActivity.java` (constante `START`).

**Garde la même clé de signature** (`.jks`) pour pouvoir mettre à jour l'app installée. Elle n'est jamais publiée sur GitHub (voir `.gitignore`).

## Licence

MIT, voir [LICENSE](LICENSE).
