# T-Lift

Deuxième copie de G-Lift, pour une autre personne sur le même compte Claude. Même code web que `web/index.html`, publié comme une app Claude séparée avec sa propre base de données.

L'APK est la même que celle de G-Lift, avec trois différences : le nom **T-Lift**, l'icône **TL** et l'identifiant `fr.gab.tlift`, qui permet de l'installer à côté de G-Lift. Elle ouvre l'adresse de la copie T-Lift (`MainActivity.java`).

Construction : `KS_PASS=... SDK_DIR=... ./android/build.sh` (même prérequis que G-Lift). La clé de signature n'est pas dans le dépôt.
