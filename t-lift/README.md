# T-Lift

Deuxième copie de G-Lift, pour une autre personne sur le même compte Claude. Code web : `t-lift/web/index.html`, publié comme une app Claude séparée avec sa propre base de données. C'est le code de G-Lift (`web/index.html`) avec en plus un **profil réglable** (femme ou homme, objectif : perdre du gras, maintenir, prendre du muscle) utilisé par les conseils, l'analyse du corps, le calcul des objectifs et les analyses de Claude.

L'APK est la même que celle de G-Lift, avec trois différences : le nom **T-Lift**, l'icône **TL** et l'identifiant `fr.gab.tlift`, qui permet de l'installer à côté de G-Lift. Elle ouvre l'adresse de la copie T-Lift (`MainActivity.java`).

Construction : `KS_PASS=... SDK_DIR=... ./android/build.sh` (même prérequis que G-Lift). La clé de signature n'est pas dans le dépôt.
