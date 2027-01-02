<p align="center"><a href="https://ubuntu3010-lang.github.io/pixel-studio-android/fr.html"><img width="100%" src="docs/site/banner.png" alt="Pixel Studio · Panneaux LED Bluetooth pour Android"></a></p>

<div align="center">

[English](README.md) · [简体中文](README.zh.md) · **Français**

**[↓ Télécharger Pixel Studio · 1.0 Alpha 25](https://github.com/ubuntu3010-lang/pixel-studio-android/releases/download/v1.0-alpha.25/PixelStudio-1.0-alpha.25.apk)**　·　**[▶ Essayer la démo interactive](https://ubuntu3010-lang.github.io/pixel-studio-android/fr.html)**

Android 7+　·　Bluetooth　·　[SHA-256](SHA256SUMS)　·　[GitHub Releases](https://github.com/ubuntu3010-lang/pixel-studio-android/releases/tag/v1.0-alpha.25)

[Démo hors ligne (ZIP)](https://github.com/ubuntu3010-lang/pixel-studio-android/raw/refs/heads/main/downloads/Pixel-Studio-Demo.zip) · Décompresse le fichier et ouvre la page HTML dans ton navigateur, sans installation.

</div>

# Pixel Studio

Pixel Studio est une **alternative gratuite à iPixel Color pour Android**. [Vérifier la compatibilité de mon panneau et changer d’application](#ipixel-color).

Pilote tes panneaux LED Bluetooth depuis un téléphone Android, même quand son écran est verrouillé. Tu peux lancer un minuteur sur un panneau pendant qu’un autre suit son planning. Chacun conserve son mode, sa luminosité et ses réglages de notifications.

- **Direct** permet d’afficher l’heure, de lancer un minuteur ou un chronomètre, de compter les points, d’envoyer un message et de dessiner.
- **Programme** automatise la météo, l’emploi du temps, les rappels et l’horloge de nuit. Tu choisis les notifications Android ou iPhone à afficher.

| [Minuteur](https://ubuntu3010-lang.github.io/pixel-studio-android/fr.html?mode=timer) | [Score](https://ubuntu3010-lang.github.io/pixel-studio-android/fr.html?mode=score) | [Météo](https://ubuntu3010-lang.github.io/pixel-studio-android/fr.html?mode=weather) |
| :---: | :---: | :---: |
| [![Minuteur](docs/site/timer.png)](https://ubuntu3010-lang.github.io/pixel-studio-android/fr.html?mode=timer) | [![Score](docs/site/score.png)](https://ubuntu3010-lang.github.io/pixel-studio-android/fr.html?mode=score) | [![Météo](docs/site/weather.png)](https://ubuntu3010-lang.github.io/pixel-studio-android/fr.html?mode=weather) |

Pixel Studio fonctionne sans PC ni compte et propose dix langues. L’horloge et le planning fonctionnent hors ligne. La météo nécessite une connexion Internet.

Facultatif · Installe [Pixel Relay](https://github.com/ubuntu3010-lang/pixel-studio-android/releases/download/v1.0-alpha.23/PixelRelay-1.0-alpha.23.apk) uniquement sur le second Android pour partager ses notifications. Le test entre deux appareils physiques reste à faire.

## Nouveautés de l’Alpha 25

Après une longue coupure, Pixel Studio recherche ton panneau mémorisé au retour du Bluetooth, sans rouvrir l’appli. Le diagnostic indique la durée de la dernière reconnexion. Si l’affichage échoue, l’appli espace les essais.

[Des GIF gratuits pour ton panneau](https://ubuntu3010-lang.github.io/pixel-studio-android/fr.html#gifs) · 64 × 16 · Une couleur

Direct → Dessin pixel → Image ou GIF → Importer → Aperçu → Envoyer l’animation

### Autres fonctions

- **Anime tes dessins.** Pars de l’un des six motifs, d’une image ou d’un GIF. Modifie jusqu’à 16 images et choisis 0,5, 1 ou 2 secondes par image. Garde le téléphone à portée Bluetooth pendant la lecture.
- **Envoie un message arc-en-ciel** sur iPixel ou choisis un défilement lent ou rapide. En Direct, l’horloge revient après 30 secondes.
- **Lance un Pomodoro.** Quatre séances de 25 minutes alternent avec trois pauses de 5 minutes. Les chiffres changent de couleur et l’heure revient huit secondes après le dernier décompte.
- **Ajoute le widget Android** pour ouvrir le minuteur, le dessin ou les messages. En mode Programme, il ouvre les réglages et laisse la routine active.
- **Retrouve ton panneau après une relance.** Pixel Studio recherche le panneau mémorisé avant la reconnexion automatique de l’iPhone. Sur un ACT1033 sous Android 7, la liaison a repris seule après les erreurs Bluetooth 133 et 22.

[Comparer avec iPixel Color](https://ubuntu3010-lang.github.io/pixel-studio-android/compare-fr.html) · [Envoyer un retour privé](https://ubuntu3010-lang.github.io/pixel-studio-android/fr.html#feedback) · [Guide de l’Alpha 25](docs/alpha25.fr.md)

<a id="ipixel-color"></a>

## Comment passer d’iPixel Color à Pixel Studio ?

Allume le panneau et ferme iPixel Color pour libérer la connexion Bluetooth. Installe Pixel Studio sous Android 7 ou plus récent. Ouvre Panneaux, lance la recherche et sélectionne ton modèle. Dès Android 12, autorise les appareils à proximité. Sous Android 7 à 11, active la localisation pour la recherche.

| Panneau | Compatibilité |
| --- | --- |
| iPixel Color ACT1033 · 64 × 16 | Testé sur un vrai panneau avec Android 7 |
| iDotMatrix | Expérimental · 32 × 32 |
| CoolLEDX | Expérimental · 16 lignes, de 32 à 248 colonnes par pas de 8 |

### [Signaler un bug](https://github.com/ubuntu3010-lang/pixel-studio-android/issues/new?template=bug.yml)　·　[Proposer une idée](https://github.com/ubuntu3010-lang/pixel-studio-android/issues/new?template=idea.yml)

Les retours sur GitHub sont publics. Écris dans ta langue. Évite les données personnelles, les notifications, les adresses des appareils et les sauvegardes.

<details>
<summary>Alpha 23</summary>

- Dans **Réglages → Android → Autre téléphone**, touche **Relier un Android**. Tu peux suspendre et reprendre la connexion sans refaire le jumelage. Cette fonction est expérimentale.
- Au premier démarrage, choisis la langue, le mode et le panneau. Tu peux aussi essayer l’aperçu sans panneau.
- Dans **Direct**, place tes outils favoris en tête et enregistre tes messages et dessins dans la bibliothèque locale de chaque panneau. Les notifications en sont exclues.
- Pendant les 30 dernières secondes, les chiffres du minuteur virent au rouge et clignotent de plus en plus vite. En pause, ils restent fixes. Tu peux ajouter 30 secondes, même en pause. Le signal visuel de fin reste affiché huit secondes avant le retour à l’horloge.
- Dans **Réglages → Affichage LED → Horloge**, choisis la police, la couleur et le format 12 ou 24 heures.
- Après cinq minutes de déconnexion, un avertissement apparaît dans la notification du service et le diagnostic. Sur batterie, les tentatives de reconnexion sont espacées. L’avertissement disparaît dès que le panneau confirme la reprise de l’affichage.
- Les catégories affichent leurs horaires. Ouvre une catégorie pour modifier un jour de la semaine indépendamment des autres. Dans **Planning → Vacances**, règle l’heure de la météo. Si le service ne répond pas après deux essais, le panneau utilise le dernier relevé du jour datant de moins de trois heures, ou affiche l’heure.
- **Réglages → Centre de diagnostic** regroupe les tests de connexion, de défilement, de nuit et de météo. Les essais visuels se lancent pendant l’horloge de jour.
- En Direct, touche une durée puis **Démarrer**. **Score** affiche 0–0 depuis l’horloge. Si un décompte ou un chrono est actif, utilise **Afficher 0–0** pour le remplacer.

</details>

# Installation et guide technique

## Autorisations Android dans l’Alpha 25

L’Alpha 25 cible Android 15 (API 35) et conserve Android 7 (API 24) comme minimum. Ouvre **Réglages → Autorisations** sur le téléphone qui pilote le panneau.

- Sur Android 12 ou plus récent, autorise les appareils à proximité pour rechercher un panneau. Relier un iPhone nécessite aussi la diffusion Bluetooth. Sur Android 7 à 11, la recherche demande la localisation. Pixel Studio ne demande aucun accès à la localisation en arrière-plan.
- **Notifications Pixel Studio** permet d’afficher les alertes de l’application sur le téléphone. Le panneau peut fonctionner sans cet accès. La lecture des notifications des autres applications reste séparée et désactivée par défaut.
- En mode Programme sur Android 12 ou plus récent, autorise les **Alarmes précises** pour respecter les horaires. Sinon, Android peut décaler un rappel ou faire manquer un créneau court. Après avoir changé les autorisations, reviens dans Pixel Studio pour vérifier la connexion.

Dans l’Alpha 25, les rappels de lecture et de coucher durent au maximum 30 secondes. Après un message temporaire, le panneau reprend l’heure, le programme ou l’outil Direct en cours. La météo conserve ses deux minutes et les messages personnalisés gardent leur durée configurée. Si la liaison Bluetooth se coupe, le dernier affichage peut rester visible jusqu’à la reconnexion.

## Piloter chaque panneau séparément

Le premier onglet affiche **Direct** ou **Programme**. Le mode se choisit uniquement dans **Réglages → Mode actif**. Le planning et les réglages sont conservés. Quand tu passes à Programme, les compteurs se mettent en pause. Reviens dans Direct et touche **Reprendre** pour continuer.

Dans **Panneaux**, touche le panneau à piloter. Une coche indique ta sélection. Touche à nouveau sa ligne pour le renommer ou gérer sa connexion. Chaque panneau conserve son mode, ses compteurs, ses dessins, ses horaires, sa luminosité, ses notifications et son état d’allumage. Tu peux lancer un minuteur sur un panneau pendant que l’autre suit son programme. Les panneaux supplémentaires démarrent en Direct. La langue, le thème et le jumelage des téléphones restent communs. Le nombre de connexions simultanées dépend du téléphone. Les essais à plusieurs panneaux sont simulés.

## Panneaux Bluetooth compatibles

Dans **Panneaux → Aperçu des formats**, compare l’horloge, un message et le score sur dix formats sans interrompre le panneau. Le rendu adapte la taille des chiffres et place les secondes en dessous sur les petits écrans hauts. Un message peut tenir sur deux lignes avant de devoir défiler. La grille du dessin suit les dimensions utilisables. Le modèle 64 × 20 accepte 16 lignes de contenu. Les anciens dessins 64 × 16 gardent leurs proportions et leur fichier d’origine jusqu’à la première modification.

- iPixel Color communique sa taille à la synchronisation. Seul l’ACT1033 de 64 × 16 a été testé sur matériel.
- [iDotMatrix](https://github.com/arfipod/open-idotmatrix/blob/main/docs/PROTOCOL.md) est expérimental. Vérifie que le modèle `IDM-` mesure bien 32 × 32 avant de confirmer. Le nom Bluetooth ne suffit pas à connaître sa taille. Le réglage matériel de luminosité démarre à 5 %.
- [CoolLEDX](https://github.com/UpDryTwist/coolledx-driver) est expérimental. Le panneau doit annoncer 16 lignes et 32 à 248 colonnes par multiples de huit. Chaque canal de couleur est binaire, ce qui limite les couleurs et la gradation de nuit. Il faut une caractéristique FFF1 avec réponse et une taille de paquet Bluetooth suffisante.

Les deux pilotes gèrent l’affichage fixe, le défilement, l’alimentation et la luminosité. Les tests comparent les trames à des références et simulent les écrans. Une écriture Bluetooth réussie ne garantit pas l’affichage physique.

## Sauvegarde et reconnexion

Ouvre **Réglages → Sauvegarde → Exporter** et choisis un dossier privé. Pixel Studio relit le fichier JSON après écriture. Le fichier contient le planning, les vacances, les catégories et leurs textes, les priorités, la ville et ses coordonnées, la langue, le thème, les réglages LED, le dessin en cours, les préférences de notification et les filtres des applications. Il est lisible en clair. Ne le joins jamais à un rapport public.

**Importer** vérifie le fichier et recalcule les horaires avant d’afficher un aperçu. **Restaurer** remplace les réglages indiqués. Exporte ta configuration actuelle avant de la remplacer. Les jumelages, les autorisations, les sources actives, les alertes reçues, le mode et les compteurs en cours ne sont pas transférés. Sur un nouveau téléphone, reconnecte le panneau et active les sources voulues.

Au démarrage, le panneau mémorisé a la priorité sur la reconnexion automatique de l’iPhone pendant 15 secondes au maximum.

Depuis la version 1.0-alpha.19, si la liaison Bluetooth s’établit mais que deux tentatives d’identification échouent, Pixel Studio demande à Android de reconnecter ce panneau en arrière-plan. Si la liaison ne se rétablit pas dans les 35 secondes, les essais directs reprennent. Le Bluetooth du téléphone reste actif. Une connexion suspendue manuellement reste en pause jusqu’à ce que tu choisisses **Panneaux → Reconnecter le panneau**.

## Notifications et rappels Android

Le menu **Réglages** reste identique en Direct et en Programme. Dans **Téléphones**, choisis **Android** ou **iPhone** pour établir la connexion. Ouvre **Notifications** pour choisir les apps et le contenu. L’interrupteur **Notifications en Direct** est désactivé par défaut pour chaque panneau. Il contrôle uniquement l’affichage en Direct. Une alerte dure au maximum 30 secondes. Le minuteur et le chronomètre continuent à tourner. La fin du minuteur et les messages manuels restent prioritaires.

Aucun iPhone requis. Ouvre **Réglages → Android → Ce téléphone** et coche **Notifications**, **Rappels** ou les deux. Les deux options sont désactivées par défaut. Le bouton **Ouvrir les réglages Android** permet d’accorder ou de retirer à Pixel Studio l’accès aux notifications du téléphone. Cette autorisation donne un accès étendu à leur contenu.

**Autre téléphone** (expérimental). Installe **Pixel Relay** sur l’autre Android et jumelle les téléphones en Bluetooth. Dans Pixel Studio, ouvre **Réglages → Android → Autre téléphone → Relier un Android**. Choisis l’appareil et les alertes, puis confirme. Dans Pixel Relay, sélectionne le téléphone qui pilote le bandeau, autorise l’accès aux notifications et touche **Partager les alertes**. Les titres et messages sont facultatifs. Les rappels incluent leur titre. **Arrêter** dans Pixel Studio suspend la reconnexion. **Oublier cet Android** efface la liaison dans Pixel Studio. Le transfert physique entre deux Android reste à valider.

Après la compilation de Pixel Studio, `bash relay/build.sh` crée `build/PixelRelay.apk`. Le relais n’a pas accès à Internet et ne conserve aucun historique de notification.

Seules les nouvelles alertes sont traitées. Un rappel doit produire une notification pour que son titre apparaisse. La reconnaissance utilise la catégorie Android et certaines applications de tâches et de calendrier. Les autres alertes suivent les règles des notifications ordinaires. Dans **Réglages → Notifications**, choisis les champs et les applications autorisées. Les listes Android et iPhone sont indépendantes. Le texte est visible par tous sur le panneau pendant 30 secondes au maximum. Aucun historique des alertes n’est enregistré.

## Ce que le panneau affiche

- Une horloge avec secondes et deux niveaux de luminosité, jour et nuit.
- Un bulletin météo de deux minutes puis les matières de la journée, avec alternance des semaines A et B.
- Des messages personnalisés programmés par jour, heure et durée.
- Des rappels de lecture et de coucher, ainsi que les notifications d’un iPhone associé si la liaison est activée.

La nuit et pendant les cours, les notifications restent masquées. Le bouton d’alimentation laisse le planning intact.

## Premier essai

1. Activer **Programme** dans **Réglages → Mode actif**. Dans **Studio → Simulation**, choisir une date et déplacer le curseur. Cette simulation ne commande pas les LED.
2. Dans **Réglages → Mon planning**, remplacer la semaine fictive et ajouter les vacances. Pour alterner deux matières, utiliser par exemple `Dessin (A) / Musique (B)`. La semaine du lundi 3 janvier 2000 sert de repère B.
3. Dans **Réglages → Catégories**, choisir les contenus et leurs horaires. **Priorités** détermine lequel s’affiche en cas de chevauchement.
4. Alimenter le panneau et fermer les autres applications qui le pilotent. Dans **Panneaux**, rechercher puis sélectionner le panneau. Sur Android 7, la détection Bluetooth LE nécessite la localisation.
5. Ouvre **Réglages → iPhone**. Si Android connaît encore ton iPhone et que Pixel Studio a perdu la liaison, touche **Utiliser l’iPhone déjà jumelé**. Ce bouton apparaît lorsqu’un seul iPhone est reconnu parmi les appareils Bluetooth basse consommation jumelés. Pour un premier jumelage, suis le **Guide de connexion**. Choisis ensuite les apps et les champs dans **Notifications**.

### Météo et fuseau horaire

Dans **Réglages → Ville météo**, remplace Paris par un nom et les coordonnées approximatives de la ville. Seules les coordonnées sont envoyées à [Open-Meteo](https://open-meteo.com/) pour le bulletin en °C. Le planning et l’horloge suivent le fuseau du téléphone.

## Compiler et tester

Prévoir Linux, Bash, Node.js 20, un JDK récent, zip, Android SDK Platform 35 et Build Tools 35.0.0. Le script utilise `ANDROID_HOME` ou, par défaut, `$HOME/Android/Sdk`.

```sh
bash test.sh
bash build.sh
adb install -r build/PixelStudio.apk
```

La dernière commande est facultative et nécessite un appareil de test autorisé dans ADB. Le script reconstruit les données de démonstration et génère une clé locale de développement dans `build/`. Ne pas utiliser cette clé de test pour une distribution de production. L’identifiant Android est `fr.pixelstudio.community`.

## Compatibilité et limites

Le matériel testé associe Android 7 et un panneau ACT1033 de 64 × 16 LED. Les autres tailles reconnues par [PanelProfile.java](src/fr/pixelstudio/community/PanelProfile.java) ont uniquement été simulées. Les autorisations ont été testées sur un émulateur Android 15. La liaison avec un panneau physique reste à valider sur cette version. Une liaison interrompue peut laisser la dernière image affichée. L’horloge à la seconde est prévue pour un téléphone alimenté sur secteur.

La version présentée ici utilise un planning d’exemple. Les tests locaux couvrent notamment une année de transitions, les priorités, les notifications simulées, la mise en page des caractères et l’encodage des trames. Ils ne remplacent pas un essai du matériel.

## Vie privée

Le planning, les appareils associés et les préférences sont stockés sur le téléphone. Les coordonnées configurées pour la météo sont envoyées à Open-Meteo. Le partage iPhone utilise [Apple Notification Center Service](https://developer.apple.com/library/archive/documentation/CoreBluetooth/Reference/AppleNotificationCenterServiceSpecification/Specification/Specification.html) sans compte iCloud dans l’application.

Par défaut, le panneau montre le nom de l’app et le titre des rappels autorisés. Le titre d’une notification peut révéler un contact ou un groupe. Les champs sélectionnés sont lisibles par toute personne devant le panneau. Les alertes différées restent temporairement en mémoire. Éviter de joindre des données personnelles aux rapports de problème.

## Sources et droits

Le code original est publié pour consultation, sans licence générale de réutilisation. Les composants tiers conservent leurs propres conditions.

- Police [Lato](assets/Lato-LICENSE.txt) sous SIL Open Font License 1.1.
- Certificat racine public [ISRG Root X1](https://letsencrypt.org/certificates/) pour la connexion météo sur les anciens appareils.
- Références techniques du protocole [ble-led-panel](https://github.com/akandr/ble-led-panel), [go-ipxl](https://github.com/yyewolf/go-ipxl) et [pypixelcolor](https://github.com/lucagoc/pypixelcolor).
