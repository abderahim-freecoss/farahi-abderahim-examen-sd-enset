# Architecture technique

Le POC gère des bénéficiaires et des virements en dirhams. React passe par Spring Cloud Gateway réactif. Eureka assure la découverte des six services Maven, et Config Server fournit leur configuration depuis un dépôt natif. Axon Server distribue les messages et conserve les événements. Chaque service métier utilise sa propre base H2 pour les projections et les positions de lecture.

```mermaid
flowchart LR
  User[Client bancaire] --> UI[React]
  UI --> GW[Gateway réactive]
  GW --> B[Service bénéficiaires]
  GW --> V[Service virements]
  GW --> C[Chatbot]
  C -->|MCP tools/call| B
  C -->|MCP tools/call| V
  B <-->|Commandes, requêtes et événements| A[(Axon Server)]
  V <-->|Commandes, requêtes et événements| A
  B --> BH[(H2 bénéficiaires)]
  V --> VH[(H2 virements)]
  GW -.-> E[Eureka]
  B -.-> E
  V -.-> E
  C -.-> E
  GW -.-> F[Config Server]
  B -.-> F
  V -.-> F
  C -.-> F
```

## Écriture et lecture

Une commande validée par un agrégat produit un événement. Axon reconstitue l’état de l’agrégat depuis les événements lors des commandes suivantes. Les projections traitent les événements et alimentent les lectures REST et MCP. Après une écriture, l’interface tient compte du délai de mise à jour de la projection.

Le service bénéficiaires vérifie les champs et simule le contrôle du RIB marocain avec une règle déterministe. Le service virements vérifie l’existence du bénéficiaire dans une projection locale alimentée par ses événements. Il refuse un montant inférieur ou égal à 100 DH ou supérieur au solde simulé. Les montants utilisent BigDecimal. La simulation du solde valide une demande sans effectuer de débit réel.

| État actuel | États accessibles |
| --- | --- |
| PENDING | EXECUTED, REJECTED, CANCELED |
| EXECUTED | Aucun |
| REJECTED | Aucun |
| CANCELED | Aucun |

Un virement normal ou instantané est créé en PENDING. Les transitions autorisées sont explicites et produisent un événement pour chaque changement d’état.

## Assistant et sécurité

Le chatbot découvre les outils MCP et invoque uniquement les outils de lecture des bénéficiaires et des virements. Le POC prévoit un mode local qui répond à partir des résultats MCP et un modèle externe configurable. Les routes MCP restent sur le réseau interne.

Pour un déploiement, utiliser OIDC avec un flux Authorization Code et PKCE, contrôler les droits et la propriété des ressources sur chaque service, et séparer les rôles de consultation et d’exécution. Protéger le trafic avec TLS et l’authentification interservices, isoler Axon et les bases et stocker les secrets hors du dépôt. Appliquer la même autorisation aux outils MCP et limiter les données transmises au modèle. Utiliser exclusivement des données fictives pour la démonstration.

## Diagramme de classes global

```mermaid
classDiagram
  class BeneficiaireAggregate {
    UUID id
    String nom
    String prenom
    String rib
    TypePersonne type
    creer()
  }
  class VirementAggregate {
    UUID id
    EtatVirement etat
    creer()
    changerEtat()
  }
  class BeneficiaireCree
  class VirementCree
  class EtatVirementModifie
  class BeneficiaireProjection
  class VirementProjection
  class Beneficiaire {
    UUID id
    String nom
    String prenom
    String rib
    TypePersonne type
  }
  class Virement {
    UUID id
    UUID beneficiaireId
    String ribCompteDebite
    BigDecimal montant
    String description
    Instant date
    TypeVirement type
    EtatVirement etat
  }
  class BeneficiaireController
  class VirementController
  class AssistantService
  class McpClient
  class OutilsLectureBeneficiaires
  class OutilsLectureVirements
  BeneficiaireController ..> BeneficiaireAggregate : commande via Axon
  VirementController ..> VirementAggregate : commande via Axon
  BeneficiaireAggregate ..> BeneficiaireCree : publie
  VirementAggregate ..> VirementCree : publie
  VirementAggregate ..> EtatVirementModifie : publie
  BeneficiaireProjection ..> BeneficiaireCree : traite
  VirementProjection ..> VirementCree : traite
  VirementProjection ..> EtatVirementModifie : traite
  VirementProjection ..> BeneficiaireCree : référence locale
  BeneficiaireProjection --> Beneficiaire : matérialise
  VirementProjection --> Virement : matérialise
  Beneficiaire "1" <-- "0..*" Virement : référence logique par ID
  OutilsLectureBeneficiaires --> BeneficiaireProjection
  OutilsLectureVirements --> VirementProjection
  AssistantService --> McpClient
  McpClient ..> OutilsLectureBeneficiaires
  McpClient ..> OutilsLectureVirements
```
