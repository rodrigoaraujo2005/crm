#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Executa o Maven do backend dentro de um container.
#
# Existe para que ninguém precise instalar Java ou Maven na máquina: o único
# pré-requisito é o Docker, o mesmo do restante do projeto.
#
# O repositório de dependências fica num volume Docker nomeado, então a segunda
# execução em diante não rebaixa nada.
#
# Uso:
#   scripts/mvn.sh test
#   scripts/mvn.sh -q compile
#   scripts/mvn.sh verify
# ---------------------------------------------------------------------------
set -euo pipefail

readonly IMAGE="maven:3.9-eclipse-temurin-21"
readonly CACHE_VOLUME="impar-crm-maven-repo"
readonly PROJECT_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

# O volume é criado como root; sem este ajuste o Maven rodando com o uid do
# usuário não conseguiria escrever no cache.
if ! docker volume inspect "$CACHE_VOLUME" >/dev/null 2>&1; then
  docker volume create "$CACHE_VOLUME" >/dev/null
  docker run --rm -v "$CACHE_VOLUME:/m2" alpine chown -R "$(id -u):$(id -g)" /m2
fi

# Os testes de integração usam Testcontainers, que precisa falar com o daemon Docker do host.
# Montamos o socket e adicionamos o grupo dono dele — sem isso o container Maven não conseguiria
# subir o PostgreSQL de teste. Com --network host, as portas publicadas pelo Testcontainers ficam
# acessíveis em localhost, como se o Maven rodasse direto na máquina.
readonly DOCKER_SOCKET="/var/run/docker.sock"
docker_group_args=()
if [[ -S "$DOCKER_SOCKET" ]]; then
  docker_group_args=(--group-add "$(stat -c '%g' "$DOCKER_SOCKET")" -v "$DOCKER_SOCKET:$DOCKER_SOCKET")
fi

# O docker-java embarcado no Testcontainers cai na API 1.32 quando não consegue negociar a versão,
# e o Docker Engine 25+ recusa qualquer coisa abaixo de 1.40. Perguntamos a versão ao próprio daemon
# em vez de fixar um número — assim funciona tanto num engine novo quanto num mais antigo. O pom tem
# 1.41 como padrão para quem rodar o Maven sem este script.
api_version_args=()
docker_api_version="$(docker version --format '{{.Server.APIVersion}}' 2>/dev/null || true)"
if [[ -n "$docker_api_version" ]]; then
  api_version_args=("-Ddocker.api.version=$docker_api_version")
fi

exec docker run --rm \
  -u "$(id -u):$(id -g)" \
  "${docker_group_args[@]}" \
  -e HOME=/tmp \
  -e MAVEN_CONFIG=/tmp/.m2 \
  -e TESTCONTAINERS_RYUK_DISABLED=true \
  -e DOCKER_HOST="unix://$DOCKER_SOCKET" \
  -v "$PROJECT_ROOT/backend:/workspace" \
  -v "$CACHE_VOLUME:/m2" \
  -w /workspace \
  --network host \
  "$IMAGE" \
  mvn -B -Dmaven.repo.local=/m2 "${api_version_args[@]}" "$@"
