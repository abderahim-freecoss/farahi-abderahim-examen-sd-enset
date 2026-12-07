# Proposition de sécurité

La démonstration utilise des données fictives. Compose publie le frontend, la passerelle et les interfaces de diagnostic sur la boucle locale de la machine. Les routes MCP, Axon gRPC et les bases H2 restent internes. Les contrôles suivants définissent une cible de déploiement.

| Frontière | Mécanisme proposé | Vérification |
| --- | --- | --- |
| Navigateur vers passerelle | OIDC Authorization Code avec PKCE. Token d’accès à durée courte, validation de la signature, de l’émetteur, de l’audience et de l’expiration. HTTPS en entrée. | Une requête sans jeton reçoit 401. Un jeton expiré ou pour une autre audience est rejeté. |
| Passerelle vers services métier | Passer le jeton utilisateur et contrôler les permissions dans les services. Associer chaque bénéficiaire et virement à un identifiant client issu de la session. | Un client ne peut ni lire ni modifier un objet appartenant à un autre client. |
| Exécution d’un virement | Réserver l’exécution et le rejet à un rôle distinct. Autoriser l’annulation au propriétaire, tant que l’état le permet. Journaliser l’acteur, la décision et l’identifiant de l’opération. | Un compte de lecture reçoit 403 en tentant une transition. |
| Chatbot vers MCP | Identité dédiée au chatbot et délégation des droits de lecture de l’utilisateur. Exposer des outils en lecture seule et filtrer les résultats à la source. | Aucune commande d’écriture parmi les outils. Un résultat hors périmètre client reste inaccessible. |
| Services techniques et données | TLS interservices, certificats courts, réseau privé, accès restreints à Axon et aux consoles, chiffrement des volumes et des sauvegardes. | Les consoles sont inaccessibles depuis Internet et les clients non autorisés échouent. |
| Modèle externe | Secrets hors dépôt, quotas, délais d’attente et journalisation sans données sensibles. Envoyer uniquement les données nécessaires après autorisation. | Inspecter les entrées modèles avec des données de test et vérifier l’absence de RIB et de secrets. |

En production, une prise en charge du débit réel exigerait un service de comptes, une réservation idempotente du solde, des écritures comptables et des contrôles supplémentaires. La simulation actuelle conserve volontairement le rôle de validation métier.
