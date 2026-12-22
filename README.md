# G-Lift

Carnet de musculation perso : séances en mode focus, charges reprises de la dernière fois, récap de fin de séance, progression (1RM estimé, records), nutrition avec estimation des macros par photo, compteur d'eau, séances de Pilates Reformer (ressorts, reps, durée), journées de snowboard (chiffres de la montre), suivi corporel (analyse, FFMI), conseils et bilan de la semaine.

## Structure

| Dossier | Contenu |
|---|---|
| `web/index.html` | L'application (une seule page HTML/CSS/JS) |
| `android/` | Application Android « coque » (WebView plein écran, icône GL, animation de lancement) |

## Fonctionnement

L'app web tourne comme **artifact Claude** (claude.ai). Elle utilise les capacités fournies par Claude via `claude.use(...)` :

- `db` : stockage des séances, repas, eau bue, mesures et réglages
- `sample` : appels à Claude (estimation des macros, lecture de captures, pictogrammes, analyses)
- `assets` : images des exercices
- `ui`, `user`

Ouverte en dehors de Claude, la page s'affiche mais **rien n'est enregistré** et les fonctions Claude sont désactivées. Pour la rendre autonome, il faudrait remplacer ces appels par une base de données (Firebase, Supabase…) et l'API Anthropic.

## Installer G-Lift pour toi

G-Lift tourne comme une **app Claude** (un « artifact » sur claude.ai) : tes données sont stockées sur **ton** compte Claude et personne d'autre n'y a accès. L'APK de ce dépôt ouvre l'app de son auteur, qui est privée : pour l'utiliser, il te faut **ta propre copie**.

### 1. Récupérer le code

Sur ce dépôt, ouvre [`web/index.html`](web/index.html), puis **⋯ → Download** (ou le bouton de téléchargement) pour récupérer le fichier.

### 2. Créer ta copie sur Claude

Il te faut un compte Claude.

1. Ouvre une conversation sur [claude.ai](https://claude.ai) ou dans l'app Claude.
2. Joins le fichier `index.html` et écris :

   > Publie cette page comme artifact, avec les capacités db, sample (avec images), assets, user et ui.

3. Claude publie **ton** G-Lift et te donne son lien. Tes séances, repas et mesures seront enregistrés sur ton compte, et toi seul y as accès.

### 3. L'installer sur ton téléphone

**Option simple (Android et iPhone)** : ouvre le lien de ton G-Lift dans ton navigateur, connecte-toi à Claude, puis :

- Chrome (Android) : **⋮ → Ajouter à l'écran d'accueil**
- Samsung Internet : **☰ → Ajouter la page à → Écran d'accueil**
- Safari (iPhone) : **Partager → Sur l'écran d'accueil**

**Option APK (Android)** : l'APK donne une vraie app plein écran avec l'icône GL et l'animation de lancement. Elle doit pointer vers **ton** lien : remplace la constante `START` dans [`android/src/fr/gab/carnet/MainActivity.java`](android/src/fr/gab/carnet/MainActivity.java) par l'adresse de ton G-Lift, puis construis l'APK (voir plus bas).

Pour installer une APK :

1. Ouvre le fichier `.apk` sur ton téléphone.
2. Android bloque l'installation d'une app hors Play Store : touche **Paramètres**, active **Autoriser cette source**, reviens et touche **Installer**.
3. Si Play Protect affiche un avertissement, choisis **Installer quand même**.
4. Au premier lancement, connecte-toi à Claude **avec ton email et le code reçu** (la connexion « Continuer avec Google » est souvent bloquée dans ce type d'app).

### Bon à savoir

- **Tes données ne sont jamais partagées** : elles restent sur ton compte Claude, pas dans ce dépôt ni dans l'APK.
- **Mises à jour** : quand ta copie est modifiée sur Claude, l'APK affiche directement la nouvelle version, sans réinstallation.
- Les fonctions qui utilisent Claude (estimation des macros, lecture des captures, pictogrammes, analyses) passent par ton compte Claude.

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
