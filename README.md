# Lecteur d'histoires

Application Android (français, arabe, anglais) qui lit une histoire à voix haute avec la synthèse vocale d'Android.

## Utilisation

Collez une histoire, une réplique par ligne :

    Narrateur : Il était une fois un vieux pêcheur.
    Vieux : La mer est calme ce matin.
    Femme : Sois prudent !
    Enfant : Je peux venir ?

Noms reconnus : Narrateur, Vieux, Homme, Femme, Enfant, la famille (Papa, Maman, Grand-père…) et des prénoms courants.
L’application donne une voix d’homme ou de femme à chacun ; on peut la changer dans « Choisir les voix ».

Quatre choix en haut de l'écran, chacun garde son propre texte :

- **Histoire** : toutes les répliques à l'écran, une voix par personnage.
- **Film** : une réplique à la fois, en grand sur fond noir. `Scène 1 : le marché` et `(Il entre)` sont montrés mais pas lus.
- **Publicité** : une seule voix, une phrase par écran, sans nom de personnage.
- **Vidéo** : choisissez une vidéo sans son, collez le texte ; l'application crée une nouvelle vidéo avec les voix (Galerie, dossier « Histoires »). `0:05 Mariam : Bonjour` fait parler Mariam à 5 secondes. Si les voix sont plus longues, l'image recommence. « Enregistrer ma voix » montre chaque phrase en grand pour la lire soi-même (pular ou autre langue) ; les phrases non enregistrées gardent la voix du téléphone.

En film et en publicité, les boutons se cachent pendant la lecture pour filmer l'écran ; toucher l'écran fait pause.

Touchez **Lire**. Toucher une ligne fait lire à partir de cette ligne. Après **Pause**, la ligne en cours est relue depuis son début.

## Construire l'APK

GitHub Actions construit l'APK à chaque envoi et le publie dans la version `histoires-latest` de la page Releases.

Le code Android propre à l'application est dans `android-src` (copié dans le projet créé par Capacitor). `cle/debug.keystore` est une clé d'essai publique, pas une clé pour le Play Store.

Tests : `node --test`, et `android-test` sur un téléphone virtuel pour chaque pull request.
