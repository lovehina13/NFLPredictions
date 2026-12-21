# 🏈 NFL Predictions

Une application Android pour pronostiquer les matchs de NFL et se mesurer, tout au long de la saison, aux cotes d'ESPN, à l'indice FPI et à une intelligence artificielle.

L'interface est en français.

## Fonctionnalités

### Les matchs de la semaine

- Tous les matchs de la semaine, avec les logos des équipes et l'horaire à l'heure locale.
- Navigation d'une semaine à l'autre, de la saison régulière jusqu'au Super Bowl.
- Les équipes au repos.
- Les scores en direct pendant les matchs, mis à jour automatiquement.

### Trois avis sur chaque match

Chaque match affiche les chances de victoire des deux équipes selon trois sources :

| Source | Ce qu'elle reflète |
|---|---|
| **ESPN** | les cotes des parieurs, converties en pourcentages |
| **FPI** | le *Football Power Index*, le modèle statistique d'ESPN |
| **IA** | l'analyse de Claude, qui réévalue ces chiffres selon l'actualité, les blessures, la météo, la forme et les enjeux |

L'IA accompagne son pourcentage d'un court résumé qui explique son choix.

Un bouton **Rafraîchir** actualise les trois avis pour les matchs à venir de la semaine en cours.

### Mes pronostics

- Je touche une équipe pour la choisir : un carré **bleu** marque mon choix.
- Après le match, le carré devient **vert** ✓ si j'ai vu juste, **rouge** ✗ sinon.
- Je peux saisir mes pronostics à l'avance, ou après coup pour les matchs déjà joués.

### Le bilan

Qui a le meilleur flair ? L'onglet **Bilan** compare les bons pronostics de **moi**, **ESPN**, **FPI** et **l'IA**, semaine par semaine et sur toute la saison, playoffs compris.

L'IA n'est jugée que sur les matchs qu'elle a analysés avant le coup d'envoi. Les chiffres retenus pour chacun sont les derniers relevés avant le match.

### Les rappels

Quatre heures avant chaque horaire de match, l'application actualise les trois avis et envoie une notification pour penser à ses pronostics. Les matchs qui commencent à la même heure sont regroupés dans une seule notification.

## Bon à savoir

- Une connexion internet est nécessaire. Les pronostics et les relevés déjà enregistrés restent consultables sans connexion.
- L'analyse de l'IA nécessite une clé API Anthropic personnelle, à saisir dans les paramètres. Son utilisation est payante. Le reste de l'application fonctionne sans.
- Les données restent sur le téléphone, sans compte à créer. Pour l'analyse de l'IA, les informations sur les matchs sont envoyées à Anthropic ; les pronostics ne le sont pas.
- L'application est conçue pour un usage personnel et n'est pas distribuée sur le Play Store.

## Avertissement

Projet personnel, sans lien avec la NFL, ESPN ou Anthropic. Les noms et logos des équipes appartiennent à leurs propriétaires respectifs. Les pourcentages sont des estimations et ne constituent pas un conseil pour parier.

## Licence

Distribué sous [licence MIT](LICENSE.md).
