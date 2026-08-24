# CRM de Venda de Carros — Teste Técnico Ímpar

Sistema web de CRM para venda de carros: cadastro de veículos, clientes e oportunidades de venda,
com consulta, filtros e dashboard. Angular + Java (Spring Boot) + PostgreSQL, totalmente
dockerizado.

![Dashboard](docs/screenshots/01-dashboard.png)

---

## Execução

```bash
cp .env.example .env
# gere os segredos locais (detalhes no manual, §2)
sed -i "s|^POSTGRES_PASSWORD=.*|POSTGRES_PASSWORD=$(openssl rand -hex 16)|" .env
sed -i "s|^JWT_SECRET=.*|JWT_SECRET=$(openssl rand -base64 48 | tr -d '\n')|" .env
sed -i "s|^DEMO_USER_PASSWORD=.*|DEMO_USER_PASSWORD=$(openssl rand -hex 12)|" .env

docker compose up --build
```

Aplicação em **http://localhost:4200**. As credenciais de acesso são as que você acabou de gerar
(`grep DEMO_USER .env`).

**Docker e Docker Compose são os únicos pré-requisitos.** Java, Maven e Node não precisam estar
instalados — o projeto foi desenvolvido numa máquina que não tem nenhum deles.

O manual completo, com variáveis de ambiente, migrations, seed e troubleshooting, está em
[`docs/02-manual-de-execucao.md`](docs/02-manual-de-execucao.md).

---

## Stack

| Camada | Tecnologia |
|---|---|
| Frontend | Angular 22 (standalone, signals, zoneless) + Angular Material |
| Backend | Java 21 + Spring Boot 3.5 + Spring Data JPA + Spring Security (JWT) |
| Banco | PostgreSQL 16, schema versionado com Flyway |
| Empacotamento | Docker multi-stage + Docker Compose |

---

## O que está implementado

**Telas** — dashboard com indicadores e distribuição por status; listagem, formulário e detalhe
para veículos, clientes e oportunidades; login. Todas responsivas, de 360 px a 1440 px.

**Regras de negócio** — o status do veículo é derivado das suas oportunidades: negociar reserva,
vender encerra as concorrentes, perder libera. Exclusão com vínculo é bloqueada. As premissas por
trás disso estão em [`docs/06-premissas-e-decisoes.md`](docs/06-premissas-e-decisoes.md).

**Segurança** — autenticação JWT, validação em todas as entradas, erros no padrão RFC 9457 sem
vazar detalhe interno, segredos apenas por variável de ambiente, containers sem root, cabeçalhos
de segurança no nginx, e só o frontend publicando porta.

**Verificação** — 50 testes no backend (unitários, fatia web e integração contra PostgreSQL real
via Testcontainers), 34 no frontend, e 31 checagens em navegador real.

```bash
./scripts/mvn.sh test     # backend
./scripts/e2e.sh          # navegador real (exige o ambiente no ar)
```

---

## Documentação

| Documento | Conteúdo |
|---|---|
| [`docs/00-fonte-teste-tecnico.md`](docs/00-fonte-teste-tecnico.md) | Transcrição fiel do enunciado (fonte de verdade) |
| [`docs/01-plano-de-desenvolvimento.md`](docs/01-plano-de-desenvolvimento.md) | Plano técnico, modelo de domínio, contrato de API, fases |
| [`docs/02-manual-de-execucao.md`](docs/02-manual-de-execucao.md) | **Entrega 2** — instalar, configurar e rodar |
| [`docs/03-documentacao-semantica.md`](docs/03-documentacao-semantica.md) | **Entrega 3** — documentação semântica para desenvolvimento agentificável |
| [`docs/04-qa-agentificavel.md`](docs/04-qa-agentificavel.md) | **Entrega 4** — estratégia de QA para execução agentificável |
| [`docs/05-execucoes-de-testes-ia.md`](docs/05-execucoes-de-testes-ia.md) | **Entrega 5** — registro das execuções de teste com apoio de IA |
| [`docs/06-premissas-e-decisoes.md`](docs/06-premissas-e-decisoes.md) | Premissas assumidas, decisões técnicas e limitações |
| [`AGENTS.md`](AGENTS.md) | Ponto de entrada curto para agentes de IA |

---

## Estrutura

```
backend/    API REST Spring Boot   (Dockerfile multi-stage: Maven → JRE)
frontend/   SPA Angular            (Dockerfile multi-stage: Node → nginx)
e2e/        Verificação em navegador real (Playwright em container)
scripts/    mvn.sh e e2e.sh — rodam as ferramentas em container
docs/       Documentação de entrega
```

---

## Observações da entrega

O uso de IA foi tratado como parte do processo de engenharia, e não como um detalhe. O registro
completo das execuções de teste — incluindo os bugs encontrados, as causas raízes e uma tentativa
de correção que foi descartada — está em
[`docs/05-execucoes-de-testes-ia.md`](docs/05-execucoes-de-testes-ia.md).

O aprendizado mais útil do processo está documentado ali: **suíte verde não é entrega verificada.**
Os defeitos que teriam chegado ao avaliador não apareceram nos testes automatizados, e sim ao
exercitar a aplicação rodando em Docker — um proxy que removia o prefixo `/api`, uma política de
segurança que impedia o carregamento das fontes, e um seed que gravava o status errado. Foi por
isso que a verificação em navegador virou etapa obrigatória, e não opcional.

Premissas, decisões técnicas e limitações conhecidas estão em
[`docs/06-premissas-e-decisoes.md`](docs/06-premissas-e-decisoes.md).
