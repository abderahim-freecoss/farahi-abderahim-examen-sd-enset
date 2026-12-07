# POC bancaire agentique

[Architecture technique et diagramme de classes](docs/architecture.md)

## Captures à fournir pour le rapport PDF

Chaque capture de test doit montrer l’action et son résultat. Utiliser des données fictives et masquer les jetons, clés et mots de passe. Les cases seront cochées après réception des captures.

| Question | Fichier conseillé | Contenu à capturer |
| --- | --- | --- |
| 1 | 01-repo.png | Dépôt et historique des commits |
| 2 | 02-architecture.png | Schéma d’architecture rendu |
| 2 | 03-classes.png | Diagramme de classes rendu |
| 3 | 04-beneficiaire-valide.png | Création valide puis présence dans la liste après projection |
| 3 | 05-rib-invalide.png | Rejet d’un RIB invalide |
| 3–4 | 06-axon.png | Événements de création et de changement d’état dans Axon Server |
| 4 | 07-virement.png | Création d’un virement et lecture de son état PENDING |
| 4 | 08-montant-minimum.png | Rejet du montant de 100 DH |
| 4 | 09-solde-insuffisant.png | Rejet d’un montant supérieur au solde simulé |
| 4 | 10-transitions.png | Transition autorisée, puis rejet d’une transition depuis un état terminal |
| 5 | 11-mcp.png | Découverte des outils et résultat d’un appel MCP en lecture |
| 5 | 12-chat.png | Question posée au chatbot et réponse appuyée sur les données de test |
| 6 | 13-eureka-config.png | Services enregistrés dans Eureka et résultat servi par Config Server |
| 6 | 14-gateway.png | Requête métier réussie via la passerelle |
| 7 | 15-interface.png | Parcours depuis l’interface et rendu mobile |
| 8 | 16-compose.png | Services démarrés et états affichés par Docker Compose |
| 8 | 17-pipeline.png | Exécution du pipeline avec étapes de compilation, test et déploiement |
| 9 | 18-securite.png | Schéma des frontières de confiance et preuve des contrôles effectivement activés |
| 5 | 19-telegram.png | Si le canal est activé, une question et sa réponse dans la discussion Telegram privée de démonstration |

## Lancer et tester le POC

Prérequis de développement : JDK 17, Maven, Node 22, Docker Compose et Python 3 pour le scénario de test.

```bash
mvn -B clean verify
npm --prefix frontend ci
npm --prefix frontend run build
docker compose up -d --build
python scripts/smoke.py
```

Docker assemble les images Java et React. Les services Java montent les JAR générés par Maven en lecture seule. Après préparation des images et des caches, le même environnement peut démarrer avec `docker compose up -d --no-build --pull never` et les JAR déjà présents. Pour désactiver le modèle externe, laisser `CHAT_API_KEY` vide. Le chatbot continue en mode local et affiche les outils MCP utilisés.

| Composant | Adresse sur la machine |
| --- | --- |
| Interface React | http://127.0.0.1:13000 |
| Passerelle API | http://127.0.0.1:18080 |
| Eureka | http://127.0.0.1:18761 |
| Config Server | http://127.0.0.1:18888/beneficiaire-service/default |
| Console Axon | http://127.0.0.1:18024 |

Le scénario PowerShell ou Bash utilise `python scripts/smoke.py`. Il crée des données fictives et vérifie les deux projections, les rejets métier, les transitions et les résultats MCP en passant par la passerelle. Exemple de RIB bénéficiaire accepté par la simulation : `000000000000000000000098`. Avec le RIB débité `000000000000000000000010`, le solde simulé est de 250 DH.

Le workflow GitHub Actions compile et teste les modules et React, déploie temporairement la pile sur le runner et exécute le scénario distribué. La [proposition de sécurité](docs/securite.md) précise les contrôles présents dans le POC et ceux à ajouter avant un déploiement réel.

## Bot Telegram facultatif

Le bot s’active avec `TELEGRAM_ENABLED=true`. Fournir au conteneur `TELEGRAM_BOT_TOKEN` et `TELEGRAM_ALLOWED_CHAT_IDS` (identifiants numériques des discussions privées autorisées, séparés par des virgules). Le fichier [`.env.example`](.env.example) liste les variables à renseigner dans le `.env` local ignoré par Git. En mode Docker, `OPENAI_API_KEY` ou `CHAT_API_KEY` active le modèle externe. Sans clé, le bot répond avec les données de démonstration via MCP. Redémarrer le service après modification des variables. Le bot utilise les méthodes officielles [getUpdates et sendMessage](https://core.telegram.org/bots/api#getupdates).
