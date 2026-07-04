# UML

## Diagramme de composants

```mermaid
flowchart LR
  UI["Angular ERP"] --> API["Spring Boot API /api/v1"]
  API --> AUTH["Auth"]
  API --> CAT["Catalog"]
  API --> INV["Inventory"]
  API --> OPS["Purchases / Sales"]
  API --> FIN["Finance"]
  API --> DASH["Dashboard"]
  API --> AI["AI Service"]
  AI --> GROQ["Groq API optional"]
  API --> PG["PostgreSQL"]
  API --> REDIS["Redis"]
```

## Cas d'utilisation

```mermaid
flowchart TD
  Admin["Administrateur"] --> Login["Se connecter"]
  Admin --> Products["Gerer produits"]
  Stock["Responsable Stock"] --> Movement["Enregistrer mouvement stock"]
  Commercial["Responsable Commercial"] --> Sale["Gerer ventes"]
  Accountant["Comptable"] --> Finance["Suivre paiements"]
  Director["Directeur General"] --> Dashboard["Consulter tableau de bord"]
  Director --> Chat["Interroger assistant IA"]
```

## Sequence IA

```mermaid
sequenceDiagram
  participant U as Utilisateur
  participant A as Angular
  participant B as Backend
  participant I as AI Module
  participant G as Groq API
  U->>A: Pose une question metier
  A->>B: POST /api/v1/ai/chat
  B->>I: Contexte dashboard + question
  alt Cle Groq presente
    I->>G: Prompt metier
    G-->>I: Reponse LLM
  else Cle absente
    I-->>B: Reponse locale
  end
  B-->>A: Synthese
```
