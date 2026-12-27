# Pixel Studio

[English](README.md) · [简体中文](README.zh.md) · **Français**

**[Télécharger l’APK Android signée · 0.31](https://github.com/ubuntu3010-lang/pixel-studio-android/raw/refs/heads/main/downloads/PixelStudio-0.31.apk)** · [SHA-256](SHA256SUMS)

Installe l’APK sur le téléphone Android et ouvre Pixel Studio Community une première fois. Dans **Réglages → Langue**, le globe donne accès à dix langues, dont le chinois simplifié. Par défaut, l’application suit la langue du téléphone et utilise l’anglais si elle ne la connaît pas. Les textes saisis restent dans leur langue d’origine. Certaines indications techniques restent en français.

Un téléphone Android pilote un panneau LED iPixel par Bluetooth, même écran verrouillé. Le planning tourne sur le téléphone. Une fois l’application installée, le PC peut rester éteint.

![Deux exemples de l'horloge sur une grille de 64 × 16 pixels](docs/horloge.png)

## Ce que le panneau affiche

- Une horloge avec secondes et deux niveaux de luminosité, jour et nuit.
- Un bulletin météo de deux minutes puis les matières de la journée, avec alternance des semaines A et B.
- Des messages personnalisés programmés par jour, heure et durée.
- Des rappels de lecture et de coucher, ainsi que les notifications d’un iPhone associé si la liaison est activée.

La nuit et pendant les cours, les notifications restent masquées. Le bouton d’alimentation laisse le planning intact.

## Premier essai

1. Dans **Studio → Simulation**, choisir une date et déplacer le curseur. Cette simulation ne commande pas les LED.
2. Dans **Planning → Modifier**, remplacer la semaine fictive et ajouter les vacances. Pour alterner deux matières, utiliser par exemple `Dessin (A) / Musique (B)`. La semaine du lundi 3 janvier 2000 sert de repère B.
3. Dans **Réglages → Catégories**, choisir les contenus et leurs horaires. **Priorités** détermine lequel s’affiche en cas de chevauchement.
4. Alimenter le panneau et fermer les autres applications qui le pilotent. Dans **Réglages → Bandeau LED**, rechercher puis sélectionner le panneau. Sur Android 7, la détection Bluetooth LE nécessite la localisation.
5. Pour les alertes facultatives, suivre **Réglages → iPhone → Guide de connexion**, puis choisir les apps et les champs dans **Notifications**.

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

Le projet cible Android 7 et un panneau ACT1033 de 64 × 16 LED. Les autres tailles reconnues par [PanelProfile.java](src/fr/pixelstudio/community/PanelProfile.java) ont uniquement été simulées. Les Android récents et les autres protocoles Bluetooth restent à valider. Une liaison interrompue peut laisser la dernière image affichée. L’horloge à la seconde est prévue pour un téléphone alimenté sur secteur.

La version présentée ici utilise un planning d’exemple. Les tests locaux couvrent notamment une année de transitions, les priorités, les notifications simulées, la mise en page des caractères et l’encodage des trames. Ils ne remplacent pas un essai du matériel.

## Vie privée

Le planning, les appareils associés et les préférences sont stockés sur le téléphone. Les coordonnées configurées pour la météo sont envoyées à Open-Meteo. Le partage iPhone utilise [Apple Notification Center Service](https://developer.apple.com/library/archive/documentation/CoreBluetooth/Reference/AppleNotificationCenterServiceSpecification/Specification/Specification.html) sans compte iCloud dans l’application.

Par défaut, le panneau montre le nom de l’app et le titre des rappels autorisés. Le titre d’une notification peut révéler un contact ou un groupe. Les champs sélectionnés sont lisibles par toute personne devant le panneau. Les alertes différées restent temporairement en mémoire. Éviter de joindre des données personnelles aux rapports de problème.

## Sources et droits

Le code original est publié pour consultation, sans licence générale de réutilisation. Les composants tiers conservent leurs propres conditions.

- Police [Lato](assets/Lato-LICENSE.txt) sous SIL Open Font License 1.1.
- Certificat racine public [ISRG Root X1](https://letsencrypt.org/certificates/) pour la connexion météo sur les anciens appareils.
- Références techniques du protocole [ble-led-panel](https://github.com/akandr/ble-led-panel), [go-ipxl](https://github.com/yyewolf/go-ipxl) et [pypixelcolor](https://github.com/lucagoc/pypixelcolor).
