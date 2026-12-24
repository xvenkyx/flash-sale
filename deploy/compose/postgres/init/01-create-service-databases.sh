#!/usr/bin/env bash
# Runs once, the first time the Postgres volume is created.
# Database-per-service: each service owns its database and its own user,
# so no service can read or change another service's tables.
set -euo pipefail

for db in catalog inventory orders payments keycloak; do
  echo "Creating database '${db}' owned by user '${db}'"
  psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname postgres <<-SQL
    CREATE USER ${db} WITH PASSWORD '${SERVICE_DB_PASSWORD}';
    CREATE DATABASE ${db} OWNER ${db};
    REVOKE ALL ON DATABASE ${db} FROM PUBLIC;
SQL
done
