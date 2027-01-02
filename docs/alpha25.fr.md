# Pixel Studio 1.0 Alpha 25

## Reprise après une coupure

Pixel Studio recherche le panneau mémorisé au retour du Bluetooth après une coupure prolongée. Si la recherche ne donne rien au bout de cinq secondes, une tentative directe reste possible. Tant que les commandes de luminosité ou d’affichage échouent, les essais restent espacés. Une suspension manuelle reste prioritaire.

Le diagnostic de chaque panneau conserve la durée de la dernière reconnexion mesurée. Le chronomètre inclut la veille du téléphone et s’arrête à la confirmation du contenu ou de la commande d’alimentation. La mesure concerne les coupures commencées et terminées au cours de la même session du service. Les pilotes expérimentaux utilisent le retour d’écriture Bluetooth.

## Galerie de GIF

[Télécharger les animations gratuites](https://ubuntu3010-lang.github.io/pixel-studio-android/fr.html#gifs). Les quatre fichiers sont conçus pour une grille de 64 × 16, en une couleur. Dans Direct, ouvre Dessin pixel puis Image ou GIF. Vérifie le contraste et conserve tes créations avant d’importer car les nouvelles images remplacent l’animation en cours. Sélectionne 0,5 s et vérifie l’aperçu avant l’envoi.

## Vérifications et limites

Sur Android 7 et un iPixel ACT1033, une version de développement a reçu une confirmation du contrôleur 4,56 secondes après le retour du Bluetooth, après 315 secondes de coupure. Le téléphone était verrouillé. L’abonnement iPhone a repris. Le test a réactivé la radio, puis l’application a repris la connexion. Le chronométrage concerne cet essai seulement.

Les tests logiciels simulent aussi vingt absences du panneau de plus de six minutes avec le Bluetooth du téléphone actif. Restent à vérifier physiquement la perte de portée, la coupure de courant et la réception d’une nouvelle alerte iPhone après reprise. Une confirmation du contrôleur ne garantit pas la qualité visuelle de l’affichage.

Le format des sauvegardes et les autorisations restent inchangés. Pour la mise à jour, installe l’APK signé sur l’édition communautaire sans désinstaller celle-ci. Pixel Relay reste facultatif et conserve sa version Alpha 23.
