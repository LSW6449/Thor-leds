# Thor LEDs

Pilotez chaque LED des anneaux de joysticks de l'**AYN Thor** : 115 effets, suivi de l'écran, réaction à la manette
et créateur d'animations.

> **Bêta.** Essayée sur une seule console. Projet indépendant, sans lien avec AYN. À utiliser à vos risques.

**[⬇ Télécharger l'APK](https://github.com/LSW6449/Thor-leds/releases)** · [English](README.md)

| Effets | Créateur |
|---|---|
| ![Liste des effets](docs/effets.png) | ![Créateur d'effets](docs/createur.png) |
| **Aléatoire** | **Personnaliser** |
| ![Mode aléatoire](docs/aleatoire.png) | ![Personnalisation](docs/personnaliser.png) |

## Ce qu'elle fait

- **LED par LED** : 4 par anneau, chacune avec sa couleur
- **[115 effets](docs/EFFETS.md)** : couleurs, mouvements, lueurs, thèmes, et 22 qui réagissent aux sticks, boutons et gâchettes
- **Suivi de l'écran** : les anneaux prennent les couleurs de l'image
- **Créateur d'effets** : jusqu'à 16 images peintes LED par LED, en fondu ou nettes
- **Aléatoire** : effets, couleurs et créations changent tout seuls, parmi vos favoris si vous voulez
- **Ambiances et favoris**, à exporter et importer dans un fichier
- **Six langues** : français, anglais, espagnol, allemand, italien et portugais, à changer avec le bouton en haut
- Tuile de réglages rapides, reprise au démarrage, navigation complète à la manette
- Désactivée, l'application rend la main aux réglages AYN

Hors effets « Manette », aucun effet ne dépasse 3 éclats par seconde sur une LED.

## Installation

1. Téléchargez l'APK depuis la [page des Releases](https://github.com/LSW6449/Thor-leds/releases), sur la console.
2. Ouvrez-le et autorisez l'installation si Android le demande.
3. Lancez **Thor LEDs** et choisissez un effet.

Il faut un AYN Thor avec son système d'origine (Android 13). Sur un autre appareil, l'application s'ouvre mais ne pilote rien.

## Sécurité et vie privée

- **Droits système** : les LED étant interdites aux applications, celle-ci lance un petit programme
  ([`native/thorleds.c`](native/thorleds.c)) avec les droits root, par le service `PServerBinder` déjà présent sur la console.
  Il n'accepte que l'application, ne reçoit que des couleurs et l'ordre de suivre la manette, et s'arrête avec elle.
  La console n'est pas modifiée.
- **Aucun accès à Internet** : l'application n'en demande pas la permission et ne collecte rien.
- **Écran et manette** : lus seulement pendant les effets qui s'en servent. Rien n'est enregistré.

## Fonctionnement

Chaque joystick a une puce HTR3212 (I2C, adresse 0x3c : bus 3 à gauche, bus 6 à droite) qui commande 4 LED RVB.

- **LED par LED** : `native/thorleds.c`, lancé avec les droits système par `PServerBinder` (le service d'AYN), écrit
  dans les deux puces. Il vérifie leur nom avant d'écrire, n'accepte que l'application et s'arrête avec elle.
- **Manette** : pendant les effets « Manette » seulement, le même programme lit la manette intégrée
  (`/dev/input`, en lecture seule). Ni l'écran tactile ni un clavier ne sont écoutés ; rien n'est enregistré.
- **Repli** : `/sys/class/sn3112l/led` et `sn3112r` (`enable` : `1`/`0`, `brightness` : `1-R:V:B`) ne savent colorer
  que l'anneau entier. L'application affiche alors pourquoi la première voie a échoué.

Le suivi de l'écran utilise MediaProjection : Android redemande l'accord à chaque lancement et après un redémarrage.
L'image (64 × 36 pixels) reste en mémoire, rien n'est enregistré ni envoyé.

Diagnostic : `adb logcat -s ThorLeds`.

Ces interfaces ne sont pas documentées par AYN : une mise à jour du firmware peut les changer. Elles sont connues
grâce à [AmbiAnalog](https://github.com/mkaflowski/AmbiAnalog), [Bifrost](https://github.com/Pollux-MoonBench/Bifrost),
[StickLed](https://github.com/merlone28/StickLed) et surtout [StickLab](https://github.com/EmuMcLovin/StickLab/pull/3),
qui a relevé les bus, les registres et la position des LED du Thor.

## Compilation

JDK 17+ et SDK Android 36 : `./gradlew assembleDebug`, et `./gradlew testDebugUnitTest` pour les tests.

Version signée : `./gradlew assembleRelease -PthorKey=/chemin/keystore.properties`. Ce fichier (`storeFile`, `storePassword`,
`keyAlias`, `keyPassword`) et la clé ne doivent jamais être ajoutés au dépôt.

Le programme natif est fourni compilé ; pour le refaire : `ANDROID_NDK=... native/build.sh`.
