# NFLPredictions

Application Android personnelle de pronostics NFL (un seul utilisateur, non publiée), pour un Samsung Galaxy S26. Interface en français.

## Conventions de travail

- Répondre en français.
- Mettre à jour ce fichier à chaque nouvelle spécification.
- Commiter librement ; **ne pas pousser**, c'est l'utilisateur qui pousse (github.com/lovehina13/NFLPredictions, public).

## Spécification

Deux onglets : **Semaine** et **Bilan**, plus un écran **Paramètres** (engrenage).

**Semaine**
- « Semaine X » avec flèches précédente/suivante. Semaines 19-22 = playoffs.
- Par match : logos, trois barres de % de victoire (ESPN, FPI, IA), résumé IA.
- Pronostic : toucher une équipe (carré **bleu**) ; match terminé : carré **vert** ou **rouge** et score. Score en direct pendant le match.
- Crayon : saisie rétroactive des pronostics sur les matchs terminés (jamais pendant un match).
- « Rafraîchir » : semaine en cours seulement ; relève ESPN + FPI + IA des matchs à venir.

**Bilan**
- Bons pronostics de **moi, ESPN, FPI et IA**, par semaine et cumulés, playoffs inclus.
- Favori = % le plus élevé (un 50-50 ne compte pas). L'IA n'est comptée que sur les matchs analysés avant le coup d'envoi.

**Cotes figées** : le dernier relevé avant le coup d'envoi fait référence. Aucun relevé pendant un match (cotes « live » ignorées). Un match terminé jamais relevé prend les cotes ESPN, sans IA.

**Quelles semaines** : semaine suivante actualisée (ESPN + FPI, sans IA) à chaque chargement ; en cours : « Rafraîchir » et rappels ; passées : seulement les matchs jamais relevés (pour le bilan) ; au-delà de la suivante : aucune cote.

**Scores** : au retour au premier plan puis toutes les 5 min tant que l'app est active, ESPN seul (aucun jeton) pour les semaines ayant un match commencé et non terminé (statut réel, donc prolongations et reports compris).

**Rappels** : 4 h avant chaque horaire de coup d'envoi, une notification par horaire, envoyée même si les pronos sont saisis. Juste avant : relevé ESPN/FPI/IA du créneau. En cas d'échec, notifier avec les derniers relevés et le signaler. Calendrier resynchronisé toutes les 12 h (flex scheduling).

**IA** : informée. Elle reçoit les chiffres du marché et du FPI comme point de départ et les réévalue (blessures, actualité, météo, dynamique, enjeux).

**Widget** : optionnel, contenu à définir par l'utilisateur ; ne pas le concevoir avant.

Pas de mode hors ligne (les données déjà enregistrées restent consultables). Stockage local uniquement.

## Données

**ESPN** (API publique, sans clé, non documentée : tolérer les champs absents ; accès isolé dans `EspnClient`/`EspnParser`)

| Besoin | Endpoint |
|---|---|
| Calendrier, scores, statut, logos, byes | `site.api.espn.com/apis/site/v2/sports/football/nfl/scoreboard?dates=ANNÉE&seasontype=T&week=N` (sans paramètre : semaine courante) |
| Moneyline | `sports.core.api.espn.com/v2/sports/football/leagues/nfl/events/{id}/competitions/{id}/odds` (ignorer les entrées « Live Odds », sans moneyline) |
| FPI | `.../events/{id}/competitions/{id}/predictor` (`gameProjection`, en %) |
| Blessures | `site.api.espn.com/.../nfl/summary?event={id}` |

- `seasontype` : 2 saison régulière, 3 playoffs (semaines ESPN 1, 2, 3, 5 ; la 4 est le Pro Bowl).
- **% ESPN** = moneyline sans marge : brute = `|c|/(|c|+100)` si c < 0, `100/(c+100)` sinon, puis normaliser à 100. Ex. -146/+123 -> 57/43.
- Logos chargés depuis ESPN (non embarqués) : ne pas publier l'app avec.

**IA** : API Anthropic Messages (`claude-sonnet-5-5`, outil `web_search`, repli sans recherche si erreur 400). Clé saisie dans l'app, chiffrée via Android Keystore. Jamais en dur, jamais dans le dépôt. La session claude.ai a été écartée.

## Code (`app/src/main/kotlin/com/lovehina13/nflpredictions`)

Kotlin, Jetpack Compose, Material 3 ; OkHttp, kotlinx.serialization, Coil, WorkManager, AlarmManager. Un seul module.

- `core/` : **Kotlin pur, sans Android**, couvert par les tests (`app/src/test`). Modèles, cotes, bilan, créneaux de rappel, clients ESPN et Claude, `Repository` (règles des cotes figées et des scores).
- `system/` : stockage (`filesDir/data.json`, pas de Room vu le volume), clé API, alarmes, receivers, workers, notifications.
- `ui/` : écrans Compose.
- Semaine en cours = celle d'ESPN, ou la suivante si tous ses matchs sont terminés.

## Build

- Machine de développement : Raspberry Pi arm64, **sans SDK Android** (outils Google x86_64 seulement), pas d'émulateur.
- Vérification locale de `core/` : compilateur Kotlin 2.0.21 (JVM) + JUnit en ligne de commande. `system/` et `ui/` ne sont compilés que par la CI.
- **GitHub Actions** (`.github/workflows/android.yml`) : tests, APK debug et release. En cas d'échec, erreurs publiées en annotations (lisibles par l'API publique des check-runs). Pas de build pour un push ne touchant que la documentation.
- Gradle 8.9 (installé par la CI, pas de wrapper), AGP 8.7.3, Kotlin 2.0.21, Compose BOM 2024.12.01, compileSdk/targetSdk 35, minSdk 34.
- Release minifiée (`app/proguard-rules.pro`), artefact `NFLPredictions-release-apk` ; `-debug-apk` en repli. Version affichée 0.1.0 (`versionName`, choisie par l'utilisateur) / `versionCode` 4 : incrémenter le `versionCode` à chaque livraison, ne jamais le diminuer.
- Signature : clé de debug commitée (`app/debug.keystore`, mot de passe `android`), choix assumé pour mettre à jour sans désinstaller ni perdre les données. Jamais pour une publication.
- Sur le téléphone : autoriser notifications et alarmes exactes, batterie « Non restreinte ».
