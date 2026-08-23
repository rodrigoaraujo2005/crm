# CRM de Venda de Carros — Teste Técnico Ímpar

Sistema web de CRM para venda de carros: cadastro de veículos, clientes e oportunidades de
venda, com consulta, filtros e dashboard. Angular + Java (Spring Boot) + PostgreSQL, totalmente
dockerizado.

## Execução rápida

```bash
cp .env.example .env      # ajuste os valores se quiser
docker compose up --build
```

Aplicação em **http://localhost:4200**.

O manual completo (pré-requisitos, variáveis, migrations, seed, troubleshooting) está em
[`docs/02-manual-de-execucao.md`](docs/02-manual-de-execucao.md).

## Stack

| Camada | Tecnologia |
|---|---|
| Frontend | Angular 22 (standalone, signals, zoneless) + Angular Material |
| Backend | Java 21 + Spring Boot 3.5 + Spring Data JPA + Spring Security (JWT) |
| Banco | PostgreSQL 16, schema versionado com Flyway |
| Empacotamento | Docker multi-stage + Docker Compose |

## Documentação

| Documento | Conteúdo |
|---|---|
| [`docs/00-fonte-teste-tecnico.md`](docs/00-fonte-teste-tecnico.md) | Transcrição fiel do enunciado (fonte de verdade) |
| [`docs/01-plano-de-desenvolvimento.md`](docs/01-plano-de-desenvolvimento.md) | Plano técnico, modelo de domínio, contrato de API, fases |
| [`docs/02-manual-de-execucao.md`](docs/02-manual-de-execucao.md) | **Entrega 2** — como instalar, configurar e rodar |
| [`docs/03-documentacao-semantica.md`](docs/03-documentacao-semantica.md) | **Entrega 3** — documentação semântica para desenvolvimento agentificável |
| [`docs/04-qa-agentificavel.md`](docs/04-qa-agentificavel.md) | **Entrega 4** — estratégia de QA para execução agentificável |
| [`docs/05-execucoes-de-testes-ia.md`](docs/05-execucoes-de-testes-ia.md) | **Entrega 5** — registro das execuções de teste com apoio de IA |
| [`docs/06-premissas-e-decisoes.md`](docs/06-premissas-e-decisoes.md) | Premissas assumidas, decisões técnicas e limitações |
| [`AGENTS.md`](AGENTS.md) | Ponto de entrada para agentes de IA que trabalharem neste repositório |

## Estrutura

```
backend/    API REST Spring Boot   (Dockerfile multi-stage: Maven → JRE)
frontend/   SPA Angular            (Dockerfile multi-stage: Node → nginx)
e2e/        Testes end-to-end Playwright
docs/       Documentação de entrega
```

> Nenhuma ferramenta além de **Docker** e **Docker Compose** é necessária na máquina do
> avaliador. Java, Maven, Node e Angular CLI rodam apenas dentro dos containers.
