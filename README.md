# AMP Stock

Application de gestion de stock, import/export, ventes, achats, finance et assistance IA.

## Stack

- Backend: Java 21, Spring Boot 3, Spring Security, JWT simplifie, Swagger/OpenAPI
- Frontend: Angular 20, TypeScript, Tailwind CSS v4, Angular Material disponible, Chart.js disponible
- Donnees: PostgreSQL cible, Redis cible, donnees initiales integrees
- IA: integration Groq optionnelle avec reponse locale si `GROQ_API_KEY` est absent

## Demarrage rapide avec PostgreSQL local

La configuration par defaut utilise PostgreSQL local:

- Host: `localhost`
- Port: `5432`
- Database: `erp_pfe`
- User: `erp`
- Password: `erp`

```bash
cd backend
mvn spring-boot:run
```

Dans un autre terminal:

```bash
cd frontend
npm install
npm start
```

En mode Angular local, `npm start` active un proxy: `/api/**` est envoye vers `http://localhost:8080`.

## Demarrage avec Docker optionnel

```bash
docker compose up --build
```

- Frontend: http://localhost:4200
- Backend API: http://localhost:8080/api/v1
- Swagger: http://localhost:8080/swagger-ui.html

Compte administrateur:

- Email: `admin@erp.local`
- Mot de passe: `admin123`

## Structure

```text
backend/   API Spring Boot modulaire
frontend/  Application Angular
docs/      Architecture, UML, modele relationnel et guide
```

## Fonctionnalites principales

- Tableau de bord: KPI stock/ventes/achats/finance, alertes sous seuil, activite recente et exports CSV.
- Catalogue: recherche, filtres, categories, referentiels, creation, modification et suppression controlee de produits.
- Stock: depots, mouvements entree/sortie/ajustement, alertes rupture et actualisation automatique du stock.
- Operations: ventes, achats, paiements, clients, fournisseurs et dossiers import/export.
- Assistant IA: suggestions de questions, historique de session et fallback local si Groq n'est pas configure.
- Authentification: connexion, creation de compte, reinitialisation de mot de passe, utilisateurs et evenements stockes en PostgreSQL.

## Notes

Cette version privilegie un monolithe modulaire propre. Les modules restent organises pour permettre une extraction future en microservices.
