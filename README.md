# POC bancaire agentique

Application de démonstration pour enregistrer des bénéficiaires, créer et suivre des virements simulés en dirhams marocains (MAD), et consulter les données via un assistant web ou Telegram.

[Rapport d’examen (PDF)](rapports/pdf/Farahi_Abderahim_rapport_examen.pdf)

## Architecture

- **Bénéficiaires et virements.** Spring Boot et Axon Framework séparent les commandes des lectures avec CQRS. Axon Server conserve les événements et les projections H2 alimentent les lectures.
- **Assistant.** Le chatbot consulte les deux services métier via des outils MCP en lecture seule. Il fonctionne en mode local et peut utiliser un modèle externe.
- **Accès et configuration.** React est servi par Nginx. Spring Cloud Gateway route les appels API, Eureka assure la découverte des services et Config Server fournit leur configuration.

## Démarrage local

Prérequis : JDK 17, Maven, Docker avec Compose et Python 3 pour le scénario de test. Node 22 est nécessaire pour compiler React directement sur la machine.

```bash
mvn -B clean verify
docker compose up -d --build --wait --wait-timeout 600
python scripts/smoke.py
```

Les conteneurs Java montent en lecture seule les JAR produits par Maven. La construction de l’image frontend compile React avec Vite. Pour compiler le frontend localement :

```bash
npm --prefix frontend ci
npm --prefix frontend run build
```

| Composant | Adresse locale |
| --- | --- |
| Application React | <http://127.0.0.1:13000> |
| Passerelle API | <http://127.0.0.1:18080> |
| Eureka | <http://127.0.0.1:18761> |
| Config Server | <http://127.0.0.1:18888/beneficiaire-service/default> |
| Axon Server | <http://127.0.0.1:18024> |

## API et vérification

| Méthode et chemin via la passerelle | Opération |
| --- | --- |
| `POST /api/beneficiaires` | Créer un bénéficiaire après validation du RIB |
| `GET /api/beneficiaires/{id}` | Consulter un bénéficiaire après projection |
| `POST /api/virements` | Créer un virement de plus de 100 DH, sous réserve du solde simulé |
| `GET /api/virements/{id}` | Consulter un virement et son état |
| `PATCH /api/virements/{id}/etat` | Appliquer une transition autorisée |
| `POST /api/chat` | Interroger les données de lecture via MCP |

Le scénario de test vérifie la projection des bénéficiaires et des virements, les rejets métier, les transitions d’état et les réponses du chatbot. Le [workflow GitHub Actions](.github/workflows/ci.yml) automatise les builds, les tests et le déploiement temporaire sur le runner.

## Modèle externe et Telegram

Le chatbot utilise le mode local par défaut. Pour activer le modèle externe, renseigner `OPENAI_API_KEY` ou `CHAT_API_KEY` dans le fichier local `.env`. Le [modèle de configuration](.env.example) liste les variables disponibles.

Pour activer Telegram, définir `TELEGRAM_ENABLED=true`, fournir `TELEGRAM_BOT_TOKEN` et indiquer dans `TELEGRAM_ALLOWED_CHAT_IDS` les identifiants des discussions privées autorisées, séparés par des virgules. Après modification du fichier, recharger le service :

```bash
docker compose up -d --no-deps chat-bot-service
```

Utiliser uniquement des données fictives dans le POC et conserver les clés hors du dépôt.
