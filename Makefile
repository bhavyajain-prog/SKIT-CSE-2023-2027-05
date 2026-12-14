# Common tasks. Run `make` to list them.
# Docker targets read .env (copy .env.example); `make dev-backend` also needs
# JWT_SECRET from it.

TEST_DB   := kronos-test-db
DEV_DB    := kronos-dev-db
COMPOSE   := docker compose
MVN       := cd backend && ./mvnw -ntp

.DEFAULT_GOAL := help
.PHONY: help test test-backend test-frontend test-db test-db-down \
        dev-db dev-db-down dev-backend dev-frontend \
        up down build logs ps restart clean

help: ## List the targets
	@grep -E '^[a-zA-Z_-]+:.*## ' $(MAKEFILE_LIST) | awk -F':.*## ' '{printf "  %-14s %s\n", $$1, $$2}'

# ---- tests -----------------------------------------------------------------
test: test-backend test-frontend ## Run backend tests and frontend lint + build

test-backend: test-db ## Backend tests against a throwaway Postgres (port 5432)
	$(MVN) test

test-frontend: ## Frontend lint and type-checked build
	cd frontend && npm ci && npm run lint && npm run build

test-db: ## Start the Postgres the backend tests expect (localhost:5432)
	@docker inspect $(TEST_DB) >/dev/null 2>&1 && docker start $(TEST_DB) >/dev/null || \
	  docker run -d --name $(TEST_DB) -p 5432:5432 -e POSTGRES_USER=postgres \
	    -e POSTGRES_PASSWORD=postgres -e POSTGRES_DB=backend_test postgres:17 >/dev/null
	@until docker exec $(TEST_DB) pg_isready -U postgres >/dev/null 2>&1; do sleep 1; done

test-db-down: ## Remove the test Postgres
	-docker rm -f $(TEST_DB)

# ---- dev servers -----------------------------------------------------------
dev-db: ## Start a dev Postgres (localhost:5433, data kept in a volume)
	@docker inspect $(DEV_DB) >/dev/null 2>&1 && docker start $(DEV_DB) >/dev/null || \
	  docker run -d --name $(DEV_DB) -p 5433:5432 -v kronos-dev-data:/var/lib/postgresql/data \
	    -e POSTGRES_USER=kronos -e POSTGRES_PASSWORD=kronos -e POSTGRES_DB=kronos postgres:17 >/dev/null
	@until docker exec $(DEV_DB) pg_isready -U kronos >/dev/null 2>&1; do sleep 1; done

dev-db-down: ## Stop the dev Postgres (keeps its data)
	-docker stop $(DEV_DB)

dev-backend: dev-db ## Backend on :8080 against the dev Postgres
	set -a; [ -f .env ] && . ./.env; set +a; \
	DB_URL=jdbc:postgresql://localhost:5433/kronos DB_USERNAME=kronos DB_PASSWORD=kronos \
	  $(MVN) spring-boot:run

dev-frontend: ## Vite dev server on :5173
	cd frontend && npm install && npm run dev

# ---- docker ----------------------------------------------------------------
up: ## Build and start the full stack (http://localhost:3000)
	$(COMPOSE) up --build -d

down: ## Stop the full stack (keeps the database volume)
	$(COMPOSE) down

build: ## Build the backend and frontend images
	$(COMPOSE) build

logs: ## Follow the stack logs
	$(COMPOSE) logs -f

ps: ## Show stack containers
	$(COMPOSE) ps

restart: ## Rebuild and restart the stack
	$(COMPOSE) up --build -d --force-recreate

clean: ## Remove build output (backend/target, frontend/dist)
	rm -rf backend/target frontend/dist
