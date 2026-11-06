#!/usr/bin/env bash
# Desenvolvimento local neste Mac, usando o PostgreSQL compartilhado com Schools.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
PG_BIN="${LOJA_PG_BIN:-/usr/local/opt/postgresql@18/bin}"
NODE_BIN="${LOJA_NODE_BIN:-$ROOT/var/tools/node-v24.21.0-darwin-x64/bin}"
JAVA_LOCAL="${LOJA_JAVA_HOME:-$HOME/Library/Java/JavaVirtualMachines/ms-21.0.9/Contents/Home}"

load_database_config() {
  local key assignment
  local -a overrides=()
  for key in DB_HOST DB_PORT DB_URL DB_USERNAME DB_PASSWORD; do
    if declare -p "$key" >/dev/null 2>&1; then
      overrides+=("$key=${!key}")
    fi
  done
  if [[ -f "$ROOT/.env" ]]; then
    # Arquivo local confiável, ignorado pelo Git; usar sintaxe de shell.
    source "$ROOT/.env"
  fi
  if [[ ${#overrides[@]} -gt 0 ]]; then
    for assignment in "${overrides[@]}"; do export "$assignment"; done
  fi
  DB_HOST="${DB_HOST:-127.0.0.1}"
  DB_PORT="${DB_PORT:-5432}"
  : "${DB_USERNAME:?Defina DB_USERNAME no ambiente ou no .env local}"
  : "${DB_PASSWORD:?Defina DB_PASSWORD no ambiente ou no .env local}"
}

database() {
  local pg_version exists
  export PGPASSWORD="$DB_PASSWORD" PGCONNECT_TIMEOUT=5
  if ! pg_version="$("$PG_BIN/psql" -X -w -h "$DB_HOST" -p "$DB_PORT" -U "$DB_USERNAME" -d postgres -Atc 'SHOW server_version_num')"; then
    echo "PostgreSQL indisponível em $DB_HOST:$DB_PORT. Inicie a instância local (brew services start postgresql@18) e confira as credenciais." >&2
    return 1
  fi
  if [[ "$pg_version" -lt 180000 || "$pg_version" -ge 190000 ]]; then
    echo 'Este projeto exige PostgreSQL 18.' >&2
    return 1
  fi
  exists="$("$PG_BIN/psql" -X -w -h "$DB_HOST" -p "$DB_PORT" -U "$DB_USERNAME" -d postgres -Atc "SELECT 1 FROM pg_database WHERE datname='loja_3d_dev'")"
  if [[ "$exists" != 1 ]]; then
    if [[ -f "$ROOT/var/postgres-local/PG_VERSION" ]]; then
      echo 'Há um cluster antigo em backend/var/postgres-local. Transfira loja_3d_dev por dump/restore antes de iniciar; não será criado um banco vazio em seu lugar.' >&2
      return 1
    fi
    "$PG_BIN/createdb" -h "$DB_HOST" -p "$DB_PORT" -U "$DB_USERNAME" loja_3d_dev
  fi
  unset PGPASSWORD
}

case "${1:-}" in
  banco)
    load_database_config
    database
    ;;
  backend)
    load_database_config
    if [[ -z "${DB_URL:-}" ]]; then database; fi
    export JAVA_HOME="$JAVA_LOCAL"
    export PATH="$JAVA_HOME/bin:$PATH"
    export DB_URL="${DB_URL:-jdbc:postgresql://$DB_HOST:$DB_PORT/loja_3d_dev}"
    export DB_USERNAME DB_PASSWORD
    export DEMO_SEED="${DEMO_SEED:-true}"
    cd "$ROOT"
    exec ./mvnw spring-boot:run
    ;;
  frontend)
    export PATH="$NODE_BIN:$PATH"
    if [[ "$(node -p 'process.versions.node.split(".")[0]')" != 24 ]]; then
      echo 'Node 24 não encontrado. Configure LOJA_NODE_BIN com a pasta bin do Node 24.' >&2
      exit 1
    fi
    cd "$ROOT/../frontend"
    if [[ ! -d node_modules ]]; then npm ci; fi
    exec npm start -- --host 127.0.0.1
    ;;
  parar-banco)
    echo 'O PostgreSQL é compartilhado com Schools. Este script não encerra a instância compartilhada.' >&2
    exit 1
    ;;
  *)
    echo 'Uso: bash backend/scripts/dev-local.sh {banco|backend|frontend|parar-banco}' >&2
    exit 1
    ;;
esac
