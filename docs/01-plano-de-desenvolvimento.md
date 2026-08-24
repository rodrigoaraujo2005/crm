# Plano de Desenvolvimento — CRM de Venda de Carros

Derivado de [`00-fonte-teste-tecnico.md`](./00-fonte-teste-tecnico.md).
Tudo que não está no PDF aparece aqui marcado como **[PREMISSA]** ou **[DÚVIDA]**.

---

## 1. Rastreabilidade requisito → entrega

| # | Requisito do PDF | Onde é atendido |
|---|---|---|
| R1 | Cadastro de veículos (marca, modelo, ano, preço, cor, km, status) | `Vehicle` + CRUD `/api/v1/vehicles` + telas de veículos |
| R2 | Cadastro de clientes (nome, e-mail, telefone, interesse) | `Customer` + CRUD `/api/v1/customers` + telas de clientes |
| R3 | Oportunidades (cliente+veículo, status, valor, observações) | `Opportunity` + CRUD `/api/v1/opportunities` + telas |
| R4 | Consulta e filtros nas três entidades | Query params + paginação/ordenação em cada `GET` de coleção |
| R5 | Persistência em PostgreSQL | Postgres 16 + JPA/Hibernate + Flyway |
| R6 | Segurança mínima | §8 |
| R7 | 8 telas mínimas | §6 |
| R8 | Dockerfile / Compose / env / execução padronizada / migrations+seed | §7 |
| R9 | 5 entregas obrigatórias | §10 |

---

## 2. Estrutura do repositório

```
crm/
├── docker-compose.yml
├── .env.example
├── .gitignore
├── README.md                        # entrada + link para o manual
├── AGENTS.md                        # ponto de entrada p/ agentes de IA
├── backend/
│   ├── Dockerfile                   # multi-stage: maven:3.9-eclipse-temurin-21 → temurin-21-jre-alpine
│   ├── pom.xml
│   └── src/main/java/br/com/impar/crm/
│       ├── CrmApplication.java
│       ├── config/                  # OpenAPI, CORS, Security, Jackson
│       ├── shared/                  # ProblemDetail handler, PageResponse, BaseEntity
│       ├── vehicle/                 # Controller, Service, Repository, Entity, DTOs, Mapper, Specs
│       ├── customer/
│       ├── opportunity/
│       └── dashboard/
│   └── src/main/resources/
│       ├── application.yml
│       └── db/migration/            # Flyway: V1__schema.sql, V2__reference_data.sql
│   └── src/test/java/...            # unit + @WebMvcTest + Testcontainers
├── frontend/
│   ├── Dockerfile                   # multi-stage: node:22-alpine build → nginx:alpine
│   ├── nginx.conf                   # SPA fallback + proxy /api + headers de segurança
│   └── src/app/
│       ├── core/                    # http interceptors, api services, models, guards
│       ├── shared/                  # componentes reutilizáveis (table, filter-bar, confirm-dialog)
│       └── features/{dashboard,vehicles,customers,opportunities}/
├── e2e/                             # Playwright
└── docs/
    ├── 00-fonte-teste-tecnico.md
    ├── 01-plano-de-desenvolvimento.md
    ├── 02-manual-de-execucao.md            # ENTREGA 2
    ├── 03-documentacao-semantica.md        # ENTREGA 3
    ├── 04-qa-agentificavel.md              # ENTREGA 4
    ├── 05-execucoes-de-testes-ia.md        # ENTREGA 5
    ├── 06-premissas-e-decisoes.md          # premissas + ADRs + limitações
    └── adr/
```

**[PREMISSA]** Monorepo único. O PDF pede "um repositório GitHub"; monorepo simplifica o
`docker compose up --build` a partir da raiz.

---

## 3. Stack e versões

| Camada | Escolha | Justificativa |
|---|---|---|
| Backend | Java 21 (LTS) + Spring Boot 3.5.x | Stack obrigatória; Java 21 é o LTS atual suportado |
| Persistência | Spring Data JPA (Hibernate) + **Flyway** | Migrations versionadas e auditáveis; `ddl-auto: validate` |
| Consultas dinâmicas | JPA Specifications | Filtros combináveis sem SQL string concatenada |
| Docs de API | springdoc-openapi (Swagger UI) | Contrato navegável para avaliador e para agentes de IA |
| Banco | PostgreSQL 16-alpine | Stack obrigatória |
| Frontend | Angular 22 standalone, signals, zoneless | Stack obrigatória; é a versão estável no momento do desenvolvimento |
| UI | Angular Material + CDK | Componentes acessíveis e responsivos prontos; menos CSS artesanal |
| HTTP | `HttpClient` + `httpResource`/interceptors funcionais | Padrão moderno do framework |
| Testes back | JUnit 5, Mockito, `@WebMvcTest`, **Testcontainers** | Integração contra Postgres real, não H2 |
| Testes front | Vitest (padrão do Angular 22) | Serviços e componentes críticos |
| E2E | Playwright | Roda contra o stack dockerizado; gera trace/vídeo — insumo da Entrega 5 |
| Empacotamento | Docker multi-stage + Compose | Requisito obrigatório |

---

## 4. Modelo de domínio

Campos além dos listados no PDF estão marcados **[PREMISSA]**.

### 4.1 `vehicles`

| Campo | Tipo | Regra |
|---|---|---|
| `id` | `uuid` PK | **[PREMISSA]** UUID v7 gerado pela aplicação (evita enumeração de IDs) |
| `brand` | `varchar(60)` | obrigatório, 2–60 |
| `model` | `varchar(80)` | obrigatório, 1–80 |
| `model_year` | `int` | obrigatório, entre 1900 e ano atual + 1 |
| `price` | `numeric(12,2)` | obrigatório, ≥ 0 |
| `color` | `varchar(40)` | obrigatório |
| `mileage` | `int` | obrigatório, ≥ 0 |
| `status` | `varchar(20)` | enum `AVAILABLE` / `RESERVED` / `SOLD` |
| `created_at` / `updated_at` | `timestamptz` | **[PREMISSA]** auditoria via `@CreatedDate`/`@LastModifiedDate` |

Índices: `(status)`, `(brand, model)`, `(price)`.

### 4.2 `customers`

| Campo | Tipo | Regra |
|---|---|---|
| `id` | `uuid` PK | |
| `name` | `varchar(120)` | obrigatório, 3–120 |
| `email` | `varchar(160)` | obrigatório, formato válido, **[PREMISSA]** único (índice único) |
| `phone` | `varchar(20)` | obrigatório, **[PREMISSA]** validado como telefone BR (10–11 dígitos), armazenado só com dígitos e formatado na UI |
| `main_interest` | `varchar(20)` | enum `SUV` / `HATCH` / `SEDAN` / `UTILITY` / `USED_CAR` / `NEW_CAR` |
| `created_at` / `updated_at` | `timestamptz` | |

### 4.3 `opportunities`

| Campo | Tipo | Regra |
|---|---|---|
| `id` | `uuid` PK | |
| `customer_id` | `uuid` FK → customers | obrigatório, `ON DELETE RESTRICT` |
| `vehicle_id` | `uuid` FK → vehicles | obrigatório, `ON DELETE RESTRICT` |
| `status` | `varchar(20)` | enum `NEW_LEAD` / `IN_NEGOTIATION` / `PROPOSAL_SENT` / `SOLD` / `LOST` |
| `proposed_value` | `numeric(12,2)` | obrigatório, ≥ 0 |
| `notes` | `text` | opcional, máx. 2000 |
| `created_at` / `updated_at` | `timestamptz` | |

Índices: `(status)`, `(customer_id)`, `(vehicle_id)`.

### 4.4 Regras de negócio derivadas — todas **[PREMISSA]**

O PDF não especifica o comportamento entre entidades. Proposta (documentada em
`06-premissas-e-decisoes.md` e validada por teste automatizado):

Numeração única com `06-premissas-e-decisoes.md`: cada regra é a premissa `P-xx` de lá.

| ID | Regra | Teste |
|---|---|---|
| P-02 | Um veículo pode ter **várias** oportunidades abertas simultâneas | `allowsCompetingOpportunities` |
| P-03 | Veículo `SOLD` não aceita nova oportunidade → `409` | `rejectsOpportunityForSoldVehicle`, `rejectsMovingToSoldVehicle` |
| P-04 | Ao vender: o veículo passa a `SOLD` e as demais oportunidades **abertas** dele passam a `LOST`, na mesma transação | `winningClosesCompetitors`, `doesNotResurrectLostOpportunities` |
| P-05 | `IN_NEGOTIATION` ou `PROPOSAL_SENT` reserva o veículo; `NEW_LEAD` sozinho não | `negotiationReservesVehicle`, `newLeadDoesNotReserve` |
| P-06 | Sem nenhuma negociação ativa, o veículo volta a `AVAILABLE` | `losingLastActiveOpportunityFreesVehicle`, `keepsReservedWhileAnotherNegotiationLives` |
| P-07 | Excluir cliente ou veículo com oportunidades vinculadas → `409` | `blocksDeletionWhenLinkedToOpportunity` (veículo e cliente) |
| P-08 | Exclusão é hard delete quando não há vínculo | `deletesUnlinkedCustomer` |
| P-11 | Transições de status são livres, exceto P-03 | coberto por `OpportunityRulesIT` |

**Implementação:** o status do veículo é *derivado* das suas oportunidades a cada alteração, em vez
de atualizado ponto a ponto. Isso torna a regra idempotente e impede que veículo e oportunidade
divirjam. Ver `OpportunityService#syncVehicleStatus`.

---

## 5. Contrato da API (`/api/v1`)

Padrão: JSON em **`camelCase`** na entrada e na saída — igual ao Java, sem camada de tradução e
sem discrepância entre o código e o contrato publicado no Swagger. Paginação por `page`, `size` e
`sort`.

### Veículos
```
GET    /api/v1/vehicles?q=&brand=&status=&yearMin=&yearMax=&priceMin=&priceMax=&page=0&size=20&sort=createdAt,desc
POST   /api/v1/vehicles
GET    /api/v1/vehicles/{id}
PUT    /api/v1/vehicles/{id}
DELETE /api/v1/vehicles/{id}
```
`q` faz busca case-insensitive em `brand` + `model`.

### Clientes
```
GET    /api/v1/customers?q=&mainInterest=&page=&size=&sort=
POST   /api/v1/customers
GET    /api/v1/customers/{id}
PUT    /api/v1/customers/{id}
DELETE /api/v1/customers/{id}
```
`q` busca em `name` + `email` + `phone`.

### Oportunidades
```
GET    /api/v1/opportunities?status=&customerId=&vehicleId=&valueMin=&valueMax=&page=&size=&sort=
POST   /api/v1/opportunities
GET    /api/v1/opportunities/{id}
PUT    /api/v1/opportunities/{id}
PATCH  /api/v1/opportunities/{id}/status        # atalho para o board/lista
DELETE /api/v1/opportunities/{id}
```
A resposta embute resumos (`customer: {id, name}`, `vehicle: {id, brand, model, modelYear}`)
para a listagem não exigir N+1 chamadas do frontend.

### Dashboard
```
GET /api/v1/dashboard/summary
```
Actuator e Swagger também ficam sob `/api` (`/api/actuator/health`, `/api/swagger-ui.html`,
`/api/v3/api-docs`), para que o nginx faça proxy de `/api/` 1 para 1, sem reescrever caminho.
```json
{
  "totalVehicles": 42, "totalCustomers": 30, "totalOpportunities": 57,
  "vehiclesByStatus":      { "AVAILABLE": 30, "RESERVED": 7, "SOLD": 5 },
  "opportunitiesByStatus": { "NEW_LEAD": 12, "IN_NEGOTIATION": 18, "PROPOSAL_SENT": 9, "SOLD": 11, "LOST": 7 },
  "totalProposedValueOpen": 1875000.00
}
```
Uma única chamada agregada — evita 5 requisições na tela inicial.

### Erros — RFC 9457 `ProblemDetail`
```json
{
  "type": "https://crm.impar/errors/validation",
  "title": "Dados inválidos",
  "status": 400,
  "detail": "Um ou mais campos estão inválidos",
  "instance": "/api/v1/vehicles",
  "errors": [{ "field": "modelYear", "message": "deve ser menor ou igual a 2027" }]
}
```
Mapeamento: `400` validação · `404` não encontrado · `409` conflito de regra/unicidade ·
`401/403` auth · `500` genérico **sem stack trace**.

---

## 6. Telas (Angular)

Layout: `mat-sidenav` colapsável (drawer `over` em mobile, `side` em desktop), toolbar com
título da rota, breakpoints via `BreakpointObserver`.

| Rota | Tela | Conteúdo |
|---|---|---|
| `/` → `/dashboard` | **Dashboard** | 3 cards de KPI (veículos, clientes, oportunidades) + gráfico de barras "oportunidades por status" + donut "veículos por status" + valor total em negociação |
| `/vehicles` | **Veículos** | `mat-table` paginada e ordenável; filtros: busca livre, marca, status, faixa de ano e preço; botão "Novo veículo"; ações por linha: ver / editar / excluir (com `confirm-dialog`) |
| `/vehicles/new`, `/vehicles/:id/edit` | **Form veículo** | Reactive form tipado, validação inline, máscara de moeda (BRL) e de quilometragem, botão salvar desabilitado enquanto inválido/enviando |
| `/customers` | **Clientes** | Tabela + busca livre + filtro por interesse principal + ações |
| `/customers/new`, `/customers/:id/edit` | **Form cliente** | Validação de e-mail e telefone, feedback de e-mail duplicado vindo do `409` |
| `/opportunities` | **Oportunidades** | Tabela + filtros por status, cliente e veículo; alteração rápida de status inline; **[PREMISSA]** alternância opcional para visão Kanban por status em telas largas |
| `/opportunities/new`, `/opportunities/:id/edit` | **Form oportunidade** | Autocomplete de cliente e de veículo (busca server-side), select de status, valor proposto, observações |
| — | **Detalhes** | `MatDialog` (desktop) / bottom-sheet (mobile) para veículo, cliente e oportunidade. O detalhe do cliente lista suas oportunidades; o do veículo lista as oportunidades associadas |

Transversais: `loading`/`empty`/`error state` em toda listagem; `MatSnackBar` para sucesso e
erro; interceptor de erro traduzindo `ProblemDetail` para mensagem em pt-BR; labels de enum
traduzidas em um único mapa (`AVAILABLE → Disponível`, `NEW_LEAD → Novo lead`, …).

**[PREMISSA]** UI em **pt-BR**, código e API em **inglês** (padrão de mercado, e mantém a
tradução isolada na camada de apresentação). Moeda `BRL`, locale `pt-BR`.

---

## 7. Docker, configuração e dados

### `docker-compose.yml` — 3 serviços

```yaml
services:
  db:        # postgres:16-alpine, volume nomeado, healthcheck pg_isready
  backend:   # build ./backend, depends_on db(service_healthy), healthcheck /actuator/health
  frontend:  # build ./frontend, nginx, depends_on backend, publica :4200
```

- Somente o **frontend** publica porta por padrão (`4200:80`); backend e db ficam na rede
  interna. **[PREMISSA]** o compose expõe `8080` e `5432` comentados, para depuração.
- Nginx faz `proxy_pass` de `/api` para o backend → **sem CORS** e origem única.
- `restart: unless-stopped`; usuário não-root nas imagens de runtime.

### `.env.example`
```
POSTGRES_DB=crm
POSTGRES_USER=crm_app
POSTGRES_PASSWORD=change-me-locally
SPRING_PROFILES_ACTIVE=docker
SPRING_DATASOURCE_URL=jdbc:postgresql://db:5432/crm
APP_SEED_ENABLED=true
FRONTEND_PORT=4200
# JWT_SECRET=... (se autenticação for incluída — ver DÚVIDA 1)
```
`.env` no `.gitignore`. Nenhum secret real versionado.

### Migrations e seed
- **Flyway**, `db/migration/V1__schema.sql` (tabelas, enums como `varchar` + `CHECK`, índices, FKs).
- A carga de demonstração é um seeder Java, e não um `V2__seed.sql`: precisa respeitar a variável
  `APP_SEED_ENABLED`, e o Flyway rodaria incondicionalmente.
- **[PREMISSA]** Seed idempotente com ~20 veículos, ~15 clientes e ~25 oportunidades, controlado
  por `APP_SEED_ENABLED`, para que o avaliador veja o dashboard populado no primeiro boot.
- `spring.jpa.hibernate.ddl-auto=validate` — o schema é do Flyway, nunca do Hibernate.

### Execução
```bash
cp .env.example .env
docker compose up --build      # único comando; app em http://localhost:4200
```
Sem passos manuais adicionais — Flyway roda no start do backend.

---

## 8. Segurança mínima (R6)

| Item | Implementação |
|---|---|
| Validação de entrada | Bean Validation em todos os DTOs + `@Validated` nos controllers; nunca expor entidade JPA na API |
| Tratamento de erros | `@RestControllerAdvice` global → `ProblemDetail`; **stack trace nunca vai para o cliente**; log estruturado server-side com correlation id |
| Injeção de SQL | JPA/Specifications parametrizados; zero concatenação de SQL |
| Segredos | Só via env var; `.env` fora do git; `.env.example` sem valores reais; senha do Postgres não hardcoded |
| Superfície exposta | Só o frontend publica porta; Actuator restrito a `health` (e `info`) |
| Headers HTTP | Nginx: `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY`, `Referrer-Policy`, CSP básica, `server_tokens off` |
| Containers | Imagens `-alpine`/`-jre` slim, usuário não-root, `.dockerignore` para não copiar `.env`/`node_modules`/`target` |
| Dados sensíveis | Nenhum dado pessoal em log; e-mail/telefone não aparecem em mensagens de erro |
| Dependências | `mvn dependency-check` ou `npm audit` documentado como etapa opcional |
| **Autenticação** | Ver **DÚVIDA 1** — proposta: Spring Security + JWT stateless, tela de login, guard de rota, usuário demo via seed |

---

## 9. Estratégia de testes

| Nível | Escopo | Ferramenta |
|---|---|---|
| Unitário (back) | Regras P-02…P-11 nos services, validadores, mappers | JUnit 5 + Mockito |
| Web slice | Contratos dos controllers, códigos HTTP, payloads de erro | `@WebMvcTest` + MockMvc |
| Integração | Repositórios, Specifications, migrations Flyway, transação da P-04 | **Testcontainers** (Postgres real) |
| Unitário (front) | Services HTTP, mapeamento de erro, validadores de formulário | Karma/Vitest |
| E2E | Os 8 fluxos das telas mínimas, contra o stack em Docker | Playwright (trace + screenshot) |
| Manual/exploratório | Responsividade (360px, 768px, 1440px), estados vazios | Checklist em `04-qa-agentificavel.md` |

Meta **[PREMISSA]**: cobertura ≥ 70% de linhas nos pacotes de domínio/serviço do backend.
Cada requisito do PDF vira um caso de aceite rastreável (`R1-CA-01`, …) no doc de QA.

---

## 10. Mapeamento das 5 entregas obrigatórias

| # | Entrega | Arquivo | O que precisa conter |
|---|---|---|---|
| 1 | Código no GitHub | repositório | Monorepo, histórico de commits legível, README na raiz |
| 2 | Manual de execução | `docs/02-manual-de-execucao.md` | Pré-requisitos, `.env`, comando único, portas, URLs (app, Swagger), credenciais demo, migrations/seed, troubleshooting, como derrubar/limpar volumes |
| 3 | Doc. semântica agentificável | `docs/03-documentacao-semantica.md` + `AGENTS.md` | Glossário do domínio, mapa de entidades e invariantes, regras P-02…P-11, contrato da API, convenções de código e de commit, estrutura de pastas, como adicionar uma nova entidade end-to-end, ADRs, premissas, backlog de evolução |
| 4 | Doc. QA agentificável | `docs/04-qa-agentificavel.md` | Pirâmide de testes, comandos exatos para rodar cada suíte (dentro e fora do Docker), critérios de aceite por requisito, matriz requisito×teste, definição de pronto, como o agente reporta falha |
| 5 | Registro das execuções com IA | `docs/05-execucoes-de-testes-ia.md` | Log real por rodada: data, ferramenta/modelo, prompt/objetivo, comando executado, output (trecho), falhas encontradas, correção aplicada, commit da correção, resultado após correção |

A Entrega 5 exige **registro contínuo** — não é escrita no fim. Todo ciclo de teste durante o
desenvolvimento deve gerar uma linha nesse documento.

---

## 11. Fases de execução

| Fase | Status | Entregável | Verificação |
|---|---|---|---|
| **F0** | ✅ **concluída** | Scaffolding: `docker-compose.yml`, esqueleto backend + frontend, `.env.example`, Flyway V1 | `docker compose up --build` sobe os 3 serviços saudáveis |
| **F1** | ✅ **concluída** | Backend: base compartilhada (ProblemDetail, paginação, auditoria, validação) + CRUD e filtros de **veículos** | `VehicleApiIT` 9/9, `VehicleControllerWebTest` 7/7 |
| **F2** | ✅ **concluída** | Backend: CRUD e filtros de **clientes** | `CustomerApiIT` 7/7 |
| **F3** | ✅ **concluída** | Backend: **oportunidades** + regras P-02 a P-07 | `OpportunityRulesIT` 13/13 |
| **F4** | ✅ **concluída** | Backend: `/api/v1/dashboard/summary` | `DashboardApiIT` 2/2 |
| **F5** | ✅ **concluída** | Frontend: shell (sidenav responsiva, rotas lazy, interceptor de erro, locale pt-BR) + telas de **veículos** (lista, formulário, detalhe) | 27 testes unitários + verificação em navegador real |
| **F6** | ✅ **concluída** | Frontend: **clientes**, **oportunidades** (com troca rápida de estágio) e dashboard com indicadores e gráficos | 8 telas capturadas em desktop e mobile, console limpo |
| **F7** | ✅ **concluída** | Segurança: Spring Security + JWT, tela de login, guard de rota, interceptor de token. `SecurityConfig` agora exige `authenticated()` | `AuthApiIT` 8/8 + 14 checagens do fluxo em navegador |
| **F8** | ✅ **concluída** | Seeder Java idempotente (`APP_SEED_ENABLED`): 18 veículos, 12 clientes, 15 oportunidades, com status derivado | Ambiente recriado do zero: 11 disponíveis / 6 reservados / 1 vendido |
| **F9** | ✅ **concluída** | Entregas 2, 3 e 4 escritas; `AGENTS.md`; `scripts/e2e.sh` versionado; README final | `docker compose down -v` → `up --build` funciona do zero; 50 + 34 + 31 verificações verdes |

> A Entrega 5 (`docs/05-execucoes-de-testes-ia.md`) é escrita continuamente, uma seção por rodada de
> verificação, e não em F9.

Ao final de cada fase: rodar as suítes, registrar em `05-execucoes-de-testes-ia.md`, commitar.

---

## 12. Restrições do ambiente local (constatadas)

| Ferramenta | Status nesta máquina |
|---|---|
| Docker 29.4.1 + Compose v5.1.3 | ✅ disponível e daemon ativo |
| Java / Maven | ❌ ausentes no WSL |
| Node / Angular CLI nativos | ❌ ausentes (só o `npm` do Windows via PATH) |
| `git` | ✅ 2.43.0 (o diretório ainda **não** é um repositório) |
| `gh` (GitHub CLI) | ❌ ausente |

**Consequência:** todo build, scaffolding e execução de teste será feito **dentro de
containers** (`docker compose run`, `docker run maven:… mvn`, `docker run node:22 npx ng`). Isso
é coerente com o requisito do PDF — "sem depender da instalação manual da stack" — e garante que
o avaliador reproduza exatamente o mesmo resultado. O `git init` e a publicação no GitHub
precisarão ser feitos manualmente ou após instalar o `gh`.

---

## 13. Dúvidas e ambiguidades

Status: **D1–D4 e D10 decididos com o autor do projeto em 2026-08-23.** D5–D8 seguem com a
proposta padrão. Nenhuma pendência em aberto.

| # | Ambiguidade | Impacto | Decisão |
|---|---|---|---|
| **D1** | O PDF exige "segurança mínima" mas **não lista tela de login** entre as telas mínimas, nem cita usuários/perfis. Implementar autenticação? | Alto — muda backend (Spring Security), frontend (login, guard, interceptor) e o seed | ✅ **DECIDIDO: sim.** Spring Security + JWT stateless, tela de login, guard de rota, usuário demo via seed. Tratado como extra explicitamente documentado, sem substituir nenhuma tela mínima |
| **D2** | "Vendido" é status **de veículo** e **de oportunidade**. Devem ser sincronizados automaticamente? | Médio — define P-04/P-05/P-06 | ✅ **DECIDIDO: sincronizar** (P-04, P-05, P-06) |
| **D3** | Um veículo pode ter várias oportunidades abertas ao mesmo tempo? | Médio | ✅ **DECIDIDO: sim** (P-02), bloqueando apenas veículo já vendido (P-03) |
| **D4** | Excluir cliente/veículo com oportunidades: bloquear, cascatear ou soft delete? | Médio | ✅ **DECIDIDO: bloquear com `409`** (P-07); hard delete quando sem vínculo (P-08) |
| **D5** | Existe conceito de **vendedor/responsável** pela oportunidade? | Médio — só faz sentido se houver auth multiusuário | Não modelar. Mesmo com D1 aprovado, o login é de acesso, não de ownership. Melhoria futura |
| **D6** | As listas de status e de "interesse principal" são **exaustivas** ou exemplos? O texto diz "como…", o que sugere exemplo | Baixo/Médio — define se o enum é fechado ou tabela de domínio | Enums **fechados** exatamente com os valores citados; extensão como melhoria futura |
| **D7** | Idioma da interface e do código | Baixo | UI em pt-BR, código/API em inglês |
| **D8** | Biblioteca de UI | Baixo | Angular Material |
| **D9** | Repositório GitHub: criar público sob qual conta/nome? | Bloqueia apenas a Entrega 1 | ✅ **RESOLVIDO.** Remoto configurado: `github.com/rodrigoaraujo2005/crm` |
| **D10** | Há prazo de entrega ou limite de esforço? O PDF não menciona | Alto para priorização | ✅ **DECIDIDO: entrega completa F0→F9**, incluindo testes (unit, integração com Testcontainers, E2E Playwright) e as 5 documentações |
