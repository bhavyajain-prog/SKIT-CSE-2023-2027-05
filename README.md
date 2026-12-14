# SKIT-CSE-2023-2027-05

A monorepo college project with a Spring Boot backend and a React/TypeScript frontend, currently in scaffolding stage.

## Make commands

Run `make` to list them. Needs `make`, Docker, Java 25 and Node.

| Command | What it does |
|---|---|
| `make test` | Backend tests, then frontend lint and build |
| `make test-backend` | Backend tests; starts a throwaway Postgres on `localhost:5432` |
| `make test-frontend` | Frontend `npm ci`, lint and build |
| `make test-db` / `make test-db-down` | Start / remove the test Postgres |
| `make dev-db` / `make dev-db-down` | Start / stop a dev Postgres on `localhost:5433` (data kept in a volume) |
| `make dev-backend` | Backend on `:8080` against the dev Postgres (reads `JWT_SECRET` etc. from `.env`) |
| `make dev-frontend` | Vite dev server on `:5173` |
| `make up` / `make down` | Build and start / stop the full Docker stack on `:3000` |
| `make build`, `make logs`, `make ps`, `make restart` | Docker image build, log follow, status, rebuild and recreate |
| `make clean` | Remove `backend/target` and `frontend/dist` |

The sections below show the underlying commands.

## Getting started

### Run everything with Docker

Needs Docker with Compose. Starts PostgreSQL, the backend and the frontend:

```bash
cp .env.example .env   # then set POSTGRES_PASSWORD
docker compose up --build
```

The app runs on `http://localhost:3000` (change with `APP_PORT`). nginx serves the
frontend and forwards `/api` to the backend, which is not exposed on its own.
Data lives in the `db-data` volume; `docker compose down -v` wipes it.

### Backend setup

```bash
cd backend
./mvnw spring-boot:run
```

The backend runs on `http://localhost:8080` and needs Java 25 and PostgreSQL.

Tests need a PostgreSQL database `backend_test` on `localhost:5432` (user and password
`postgres`); every run rebuilds its schema from the Flyway migrations. For a throwaway one:
```bash
docker run -d --name kronos-test-pg -p 5432:5432 -e POSTGRES_PASSWORD=postgres -e POSTGRES_DB=backend_test postgres:18
./mvnw test
```

### Frontend setup

```bash
cd frontend
npm install
npm run dev
```

The frontend runs on `http://localhost:5173` (Vite dev server).

Build for production:
```bash
npm run build
```

Check lint and types (there is no test runner yet):
```bash
npm run lint && npm run build
```

<!-- CI verification commit -->