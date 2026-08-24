#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Verificação da aplicação em navegador real.
#
# Roda o Playwright dentro de um container — nenhum Node ou browser precisa
# estar instalado na máquina. Exige apenas que o ambiente já esteja no ar:
#
#     docker compose up -d
#     scripts/e2e.sh
#
# As credenciais vêm do .env, as mesmas que o seed usou para criar o usuário.
# Capturas ficam em e2e/output/. Sai com código 1 se algo falhar.
# ---------------------------------------------------------------------------
set -euo pipefail

readonly IMAGE="mcr.microsoft.com/playwright:v1.56.0-noble"
readonly PROJECT_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
readonly OUTPUT_DIR="$PROJECT_ROOT/e2e/output"

if [[ ! -f "$PROJECT_ROOT/.env" ]]; then
  echo "Erro: .env não encontrado. Rode 'cp .env.example .env' e defina os segredos." >&2
  exit 2
fi

read_env() {
  grep "^$1=" "$PROJECT_ROOT/.env" | head -1 | cut -d= -f2-
}

DEMO_EMAIL="$(read_env DEMO_USER_EMAIL)"
DEMO_PASSWORD="$(read_env DEMO_USER_PASSWORD)"
FRONTEND_PORT="$(read_env FRONTEND_PORT)"
BASE_URL="http://localhost:${FRONTEND_PORT:-4200}"

if [[ -z "$DEMO_EMAIL" || -z "$DEMO_PASSWORD" ]]; then
  echo "Erro: DEMO_USER_EMAIL e DEMO_USER_PASSWORD precisam estar definidos no .env." >&2
  exit 2
fi

# Falhar aqui com uma mensagem clara é melhor do que deixar o Playwright
# acumular timeouts contra um endereço que não responde.
if ! curl -fsS -o /dev/null "$BASE_URL/healthz" 2>/dev/null; then
  echo "Erro: a aplicação não respondeu em $BASE_URL. Suba com 'docker compose up -d'." >&2
  exit 2
fi

mkdir -p "$OUTPUT_DIR"

echo "Verificando $BASE_URL"

exec docker run --rm \
  --network host \
  -u "$(id -u):$(id -g)" \
  -e HOME=/tmp \
  -e PLAYWRIGHT_BROWSERS_PATH=/ms-playwright \
  -e BASE_URL="$BASE_URL" \
  -e OUTPUT_DIR=/out \
  -e DEMO_EMAIL="$DEMO_EMAIL" \
  -e DEMO_PASSWORD="$DEMO_PASSWORD" \
  -v "$PROJECT_ROOT/e2e:/work" \
  -v "$OUTPUT_DIR:/out" \
  -w /work \
  "$IMAGE" \
  sh -c 'npm ls playwright >/dev/null 2>&1 || npm i --no-audit --no-fund --silent playwright@1.56.0; node check.mjs'
