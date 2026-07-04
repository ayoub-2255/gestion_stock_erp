# Guide d'installation

## Prerequis

- Docker Desktop
- Java 21 et Maven si execution locale hors Docker
- Node 24 et npm si execution frontend locale

## PostgreSQL local recommande

La configuration par defaut correspond au PostgreSQL 16 local:

```text
POSTGRES_HOST=localhost
POSTGRES_PORT=5432
POSTGRES_DB=openpg
POSTGRES_USER=openpg
POSTGRES_PASSWORD=openpgpwd
```

Le backend initialise automatiquement les tables techniques `app_health` et `audit_events`.

## Docker optionnel

```bash
docker compose up --build
```

## Backend local

```bash
cd backend
mvn spring-boot:run
```

## Frontend local

```bash
cd frontend
npm install
npm start
```

`npm start` utilise `proxy.conf.json` pour envoyer `/api/**` vers `http://localhost:8080`.

## Variables

- `JWT_SECRET`: secret JWT.
- `GROQ_API_KEY`: optionnel, active l'integration IA externe.
- `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD`: configuration PostgreSQL Docker.
