# Pixel Studio 1.0 Alpha 24

Cette version de test ajoute des outils dans Direct. Les réglages du panneau et les horaires du mode Programme sont conservés. Le widget n’active jamais le mode Direct à ta place.

## Faire une animation

1. Dans Direct, ouvre **Dessin pixel** puis **Motifs**. Choisis un cœur et touche **+ Image**.
2. Choisis un deuxième motif ou modifie quelques pixels. Touche **+ Image** à nouveau.
3. Sélectionne une vignette pour la charger dans la grille. Modifie le dessin puis touche **Remplacer** pour enregistrer la modification dans cette image.
4. Choisis une durée de 0,5, 1 ou 2 secondes par image. **Aperçu** lance la boucle sur le téléphone. **Envoyer l’animation** la lance sur le panneau. **Envoyer le dessin** envoie uniquement la grille actuelle.
5. Pour arrêter la boucle sur le panneau, choisis **Horloge** et affiche l’heure.

Chaque panneau conserve localement un montage de 16 images maximum. Une annulation reste possible pour la dernière modification du montage tant que l’écran de l’application reste chargé. La bibliothèque peut aussi conserver séparément chaque dessin enregistré. L’export du planning n’inclut pas le montage.

## Importer une image ou un GIF

Dans **Dessin pixel → Image ou GIF**, sélectionne un fichier de 4 Mio maximum. Règle le contraste et utilise **Inverser** pour obtenir une silhouette claire. La transparence reste éteinte. Les proportions sont conservées et les images sont rendues dans la couleur du panneau. L’application traite le fichier sur le téléphone. Elle enregistre les pixels du dessin ou du montage après importation.

Le décodeur accepte les images fixes de 24 mégapixels maximum, avec un côté de 8 192 pixels au plus. Les GIF sont limités à 1 048 576 pixels par image. Seules les 8 premières secondes sont échantillonnées, en 16 images au plus. Importer plusieurs images remplace le montage du panneau. La fluidité dépend de la liaison Bluetooth. Le téléphone doit rester à portée pour faire avancer la boucle.

## Messages et minuteur

Dans **Message**, choisis le rendu normal, un arc-en-ciel par blocs de LED ou une vitesse de défilement lente ou rapide. Seuls les messages trop longs défilent. Le rendu multicolore est expérimental et désactivé sur iDotMatrix. Le message disparaît après 30 secondes.

Dans **Minuteur → Pomodoro**, touche **Démarrer** pour lancer quatre séances de 25 minutes séparées par trois pauses de 5 minutes. Les chiffres sont ambrés pendant le travail et verts pendant la pause, puis passent au rouge à l’approche de zéro. Après la dernière séance, le signal de fin laisse place à l’horloge au bout de 8 secondes. Le compteur est interrompu en cas de redémarrage du téléphone.

## Widget Android

Ajoute le widget **Pixel Studio** depuis l’écran d’accueil Android. Ses trois raccourcis ouvrent le minuteur, le dessin ou les messages du panneau sélectionné. Si le mode Programme est actif, ils ouvrent les réglages. Aucun envoi ni changement de mode automatique.

## Reconnexion Bluetooth

Au démarrage, Pixel Studio laisse Android libérer l’ancienne connexion et recherche le panneau mémorisé avant de se reconnecter. L’iPhone attend la première confirmation d’affichage ou un délai maximal de 15 secondes. Si l’identification échoue plusieurs fois, l’application libère aussi la connexion du panneau côté serveur Bluetooth sans désactiver la radio du téléphone. Un panneau mis en pause reste en pause.

## Périmètre des essais

Les tests automatisés couvrent les dix langues, le minuteur, les transitions, la création d’animations, les profils et les liaisons Bluetooth simulées. Un composant temporaire sans accès au Bluetooth ni au réseau a testé le décodage PNG et GIF, la restauration d’une animation et d’un Pomodoro et l’indépendance des profils sur Android 7. Les trois raccourcis du widget ont été testés sur le lanceur Samsung. Sur un panneau iPixel Color ACT1033 de 64 × 16 pixels, l’édition personnelle a envoyé les six motifs, des animations, un PNG, un GIF et des messages. Le texte multicolore était lisible. Samsung verrouillé, le minuteur a affiché zéro puis l’horloge a repris au bout de huit secondes.

La cadence des animations peut varier. Avec le correctif, la liaison a repris après une mise à jour et trois arrêts forcés suivis de relances, écran verrouillé. Deux erreurs Bluetooth (133 et 22) ont été suivies d’une reprise automatique sans redémarrage du téléphone. Le système nécessite toujours une relance manuelle après un arrêt forcé par l’utilisateur. Les sept phases du Pomodoro ont été testées en accéléré. Un cycle continu de 1 h 55 reste à vérifier.
