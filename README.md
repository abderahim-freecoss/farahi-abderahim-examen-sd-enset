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
