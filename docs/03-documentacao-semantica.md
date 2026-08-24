# Documentação Semântica para Desenvolvimento Agentificável

**Entrega 3.** Escrita para que um agente de IA — ou uma pessoa recém-chegada — consiga entender o
sistema, as regras e as convenções, e evoluir o código sem quebrar o que existe.

O ponto de entrada curto é [`AGENTS.md`](../AGENTS.md), na raiz. Este documento é a referência
completa.

---

## 1. O que o sistema é

Um CRM para uma concessionária de carros. Três coisas existem no domínio e uma liga as outras duas:

```
  Cliente  ──┐
             ├──►  Oportunidade  (a negociação: quem, qual carro, por quanto, em que estágio)
  Veículo  ──┘
```

O sistema serve para responder: **quais carros temos, quem está interessado, e em que pé está cada
negociação.**

O produto de fato é o funil de oportunidades. Veículo e cliente são cadastros de apoio — existem
para que a oportunidade tenha as duas pontas.

---

## 2. Glossário

Termos do negócio, em português, e como aparecem no código, em inglês.

| Negócio | Código | O que é |
|---|---|---|
| Veículo | `Vehicle` | Um carro do estoque. Unidade física, não modelo: dois Corolla iguais são dois veículos |
| Situação do veículo | `VehicleStatus` | `AVAILABLE` (disponível), `RESERVED` (reservado), `SOLD` (vendido) |
| Cliente | `Customer` | Pessoa interessada em comprar |
| Interesse principal | `MainInterest` | O que o cliente procura: `SUV`, `HATCH`, `SEDAN`, `UTILITY`, `USED_CAR`, `NEW_CAR` |
| Oportunidade | `Opportunity` | Uma negociação entre **um** cliente e **um** veículo |
| Estágio | `OpportunityStatus` | `NEW_LEAD`, `IN_NEGOTIATION`, `PROPOSAL_SENT`, `SOLD`, `LOST` |
| Valor proposto | `proposedValue` | Quanto se está negociando — pode diferir do preço de tabela |
| Funil em aberto | `openPipelineValue` | Soma dos valores propostos nas oportunidades ainda vivas |
| Negociação aberta | `OpportunityStatus.OPEN` | `NEW_LEAD`, `IN_NEGOTIATION` ou `PROPOSAL_SENT` |
| Negociação que reserva | `OpportunityStatus.RESERVING` | `IN_NEGOTIATION` ou `PROPOSAL_SENT` |

**Cuidado com "vendido":** é estágio de oportunidade **e** situação de veículo. São campos
diferentes, ligados pela regra P-04.

---

## 3. Entidades e invariantes

Definidas em `V1__schema.sql` e nas entidades JPA. Toda entidade herda de `BaseEntity`:
id `UUID` v7 gerado pela aplicação, `createdAt` e `updatedAt` preenchidos por auditoria.

### `Vehicle`
| Campo | Regra |
|---|---|
| `brand` | obrigatório, 2–60 |
| `model` | obrigatório, até 80 |
| `modelYear` | obrigatório, entre 1900 e **ano atual + 1** (limite dinâmico: ver `@ModelYear`) |
| `price` | obrigatório, ≥ 0 |
| `color` | obrigatório, até 40 |
| `mileage` | obrigatório, ≥ 0 |
| `status` | obrigatório; **derivado** das oportunidades quando existem (§4) |

### `Customer`
| Campo | Regra |
|---|---|
| `name` | obrigatório, 3–120 |
| `email` | obrigatório, formato válido, **único ignorando maiúsculas** |
| `phone` | obrigatório, **armazenado só com dígitos** (10 ou 11). A API aceita máscara e normaliza |
| `mainInterest` | obrigatório |

### `Opportunity`
| Campo | Regra |
|---|---|
| `customer` | obrigatório, FK `ON DELETE RESTRICT` |
| `vehicle` | obrigatório, FK `ON DELETE RESTRICT` |
| `status` | obrigatório |
| `proposedValue` | obrigatório, ≥ 0 |
| `notes` | opcional, até 2000 caracteres; string em branco é gravada como `NULL` |

### `User`
E-mail único, `passwordHash` BCrypt, `name`. Sem papéis — todo usuário autenticado tem o mesmo
acesso (limitação L-01).

---

## 4. Regras de negócio

**Nenhuma destas regras está no enunciado.** Todas são premissas assumidas e documentadas em
[`06-premissas-e-decisoes.md`](./06-premissas-e-decisoes.md), e cada uma tem teste em
`OpportunityRulesIT`.

| ID | Regra |
|---|---|
| **P-02** | Um veículo pode ter **várias** oportunidades abertas ao mesmo tempo |
| **P-03** | Não se cria oportunidade para veículo `SOLD` → `409`. Na edição, vale ao apontar para **outro** veículo vendido |
| **P-04** | Ao mover uma oportunidade para `SOLD`, as demais **abertas** daquele veículo viram `LOST`, na mesma transação |
| **P-05** | `IN_NEGOTIATION` ou `PROPOSAL_SENT` reservam o veículo. `NEW_LEAD` sozinho **não** reserva |
| **P-06** | Sem nenhuma negociação reservando, o veículo volta a `AVAILABLE` |
| **P-07** | Excluir cliente ou veículo com oportunidades vinculadas → `409` |
| **P-08** | Sem vínculo, a exclusão é definitiva (hard delete) |
| **P-11** | Transições de estágio são livres, exceto P-03: um vendedor precisa poder corrigir um registro errado |

### O ponto mais importante de toda a base

O status do veículo é **derivado**, não atualizado passo a passo. Depois de qualquer alteração nas
oportunidades de um veículo, `OpportunityService#syncVehicleStatus` recalcula do zero:

```
alguma oportunidade SOLD?                      → veículo SOLD
senão, alguma IN_NEGOTIATION ou PROPOSAL_SENT? → veículo RESERVED
senão                                          → veículo AVAILABLE
```

**Por que assim:** a operação fica idempotente (reexecutar não corrompe) e é impossível veículo e
oportunidade divergirem. A alternativa — ajustar o veículo em cada transição — exige acertar cada
caminho, e um esquecido deixa o dado inconsistente para sempre.

**Efeito conhecido:** um status de veículo definido manualmente é sobrescrito na próxima alteração
de uma oportunidade daquele veículo. Veículos sem oportunidade nenhuma preservam o valor manual.

**Se você for mexer nas regras, mexa em `syncVehicleStatus` — não espalhe `setStatus` pelo código.**

---

## 5. Contrato da API

Base `/api/v1`. JSON em `camelCase` na entrada e na saída. Tudo exige
`Authorization: Bearer <token>`, exceto o login e os endpoints públicos.

Contrato navegável e sempre atualizado: **http://localhost:4200/api/swagger-ui.html**

### Endpoints

```
POST   /api/v1/auth/login                      público
GET    /api/v1/auth/me

GET    /api/v1/vehicles?q&brand&status&yearMin&yearMax&priceMin&priceMax&page&size&sort
POST   /api/v1/vehicles
GET    /api/v1/vehicles/{id}
PUT    /api/v1/vehicles/{id}
DELETE /api/v1/vehicles/{id}

GET    /api/v1/customers?q&mainInterest&page&size&sort
POST   /api/v1/customers
GET    /api/v1/customers/{id}
PUT    /api/v1/customers/{id}
DELETE /api/v1/customers/{id}

GET    /api/v1/opportunities?q&status&customerId&vehicleId&valueMin&valueMax&page&size&sort
POST   /api/v1/opportunities
GET    /api/v1/opportunities/{id}
PUT    /api/v1/opportunities/{id}
PATCH  /api/v1/opportunities/{id}/status
DELETE /api/v1/opportunities/{id}

GET    /api/v1/dashboard/summary

GET    /api/actuator/health                    público
GET    /api/v3/api-docs                        público
```

Todos os filtros são opcionais e combináveis. `q` é busca livre: marca e modelo em veículos; nome,
e-mail e telefone em clientes; nome do cliente, marca/modelo do veículo e observações em
oportunidades.

### Paginação

Toda coleção devolve o mesmo envelope:

```json
{
  "content": [ ... ],
  "page": 0, "size": 20, "totalElements": 137, "totalPages": 7,
  "first": true, "last": false
}
```

`sort` segue o formato do Spring Data: `campo,asc` ou `campo,desc`. Campo inexistente → `400`.

### Erros — RFC 9457

```json
{
  "type": "https://crm.impar/errors/validation",
  "title": "Dados inválidos",
  "status": 400,
  "detail": "Um ou mais campos estão inválidos.",
  "instance": "/api/v1/vehicles",
  "errors": [{ "field": "modelYear", "message": "deve estar entre 1900 e o ano seguinte ao atual" }]
}
```

| Código | Quando | `type` |
|---|---|---|
| `400` | Validação, JSON malformado, parâmetro inválido, ordenação inexistente | `validation`, `malformed-request` |
| `401` | Sem token, token inválido/expirado, credencial errada | `unauthorized` |
| `403` | Autenticado sem permissão (reservado; hoje não ocorre) | `forbidden` |
| `404` | Recurso ou rota inexistente | `not-found` |
| `405` / `415` | Método ou content-type errado | `method-not-allowed`, `unsupported-media-type` |
| `409` | Regra de negócio ou unicidade (P-03, P-07, P-09) | `conflict` |
| `500` | Falha inesperada — genérico, com `traceId`, **sem stack trace** | `internal-error` |

`errors` só aparece em erros de validação. `traceId` só em `500`.

---

## 6. Estrutura do código

```
backend/src/main/java/br/com/impar/crm/
├── CrmApplication.java
├── config/          OpenApiConfig, SecurityConfig, JpaAuditingConfig
├── shared/
│   ├── domain/      BaseEntity, OpportunityLinkChecker (porta)
│   ├── exception/   ResourceNotFoundException, BusinessConflictException
│   ├── validation/  @ModelYear
│   └── web/         ApiExceptionHandler, PageResponse
├── auth/            User, JwtService, JwtAuthenticationFilter, AuthService, AuthController
├── vehicle/         Entity, Repository, Specifications, Service, Controller, dto/
├── customer/        idem
├── opportunity/     idem + OpportunityLinkCheckerAdapter (implementa a porta)
├── dashboard/       DashboardService, DashboardController, DashboardSummary
└── seed/            DataSeeder

frontend/src/app/
├── app.ts|html|scss     shell: toolbar, sidenav responsiva, menu do usuário
├── app.routes.ts        rotas lazy, protegidas por authGuard
├── app.config.ts        providers: locale pt-BR, interceptors, paginador traduzido
├── core/
│   ├── models/          espelham o contrato da API
│   ├── api/             um serviço HTTP por recurso
│   ├── auth/            AuthService, authInterceptor, authGuard
│   ├── http/            ApiError, errorInterceptor
│   ├── labels.ts        tradução dos enums (ponto único)
│   └── paged-list-store.ts
├── shared/              ConfirmDialog, StatusChip, estados de lista
└── features/            dashboard, vehicles, customers, opportunities, auth
```

### Cada camada tem um papel

| Camada | Faz | Não faz |
|---|---|---|
| `Controller` | Traduz HTTP ↔ DTO, valida o formato | Regra de negócio |
| `Service` | Regra de negócio, transação | Conhecer HTTP |
| `Repository` | Acesso a dados | Regra de negócio |
| `Specifications` | Traduz filtros em predicados | Decidir o que filtrar |
| `dto/` | Contrato de entrada e saída | Ser entidade |

**Entidade JPA nunca aparece na API.** Sempre há um DTO no meio — controla o que é exposto e evita
que uma mudança de modelo vaze para o contrato.

### Dependência invertida entre pacotes

`vehicle` e `customer` precisam saber se há oportunidades vinculadas (P-07), mas `opportunity`
depende dos dois. A interface `OpportunityLinkChecker` mora em `shared/domain`, e a implementação
em `opportunity/` — sem ciclo. **Se precisar de algo parecido, use o mesmo padrão.**

---

## 7. Convenções

### Código
- **Inglês** no código e na API; **português** na interface e nos comentários
- Tradução de enum apenas em `core/labels.ts` (frontend). Nada de rótulo solto em template
- DTOs são `record`. O construtor compacto normaliza (trim, lowercase, dígitos) **antes** da validação
- Comentário explica **por quê**, não o quê. Se descreve o que a linha faz, apague
- Backend: `@Transactional(readOnly = true)` em leitura, `@Transactional` em escrita
- Frontend: componentes standalone, signals para estado, `inject()` em vez de construtor

### Nomes de teste
- `*Test` → unitário ou fatia (rápido, sem banco)
- `*IT` → integração, sobe a aplicação e um PostgreSQL real
- `@DisplayName` em português, descrevendo o comportamento, e citando a premissa quando houver
  (`"P-04: ao vender, o veículo vira SOLD e as concorrentes abertas viram LOST"`)

### Commits
Título curto no imperativo; corpo explicando **por que**, não o que o diff já mostra. Bugs
encontrados durante verificação vão para `05-execucoes-de-testes-ia.md`.

---

## 8. Como fazer as mudanças mais comuns

### Adicionar um campo a uma entidade existente

1. Nova migration `V2__add_campo.sql` (**nunca** edite a `V1`: ela já rodou nos ambientes)
2. Campo na entidade JPA
3. Campo no DTO de request (com validação) e no de response
4. Ajuste o construtor da entidade e o service
5. Frontend: campo no modelo, no formulário e, se fizer sentido, na tabela e nos filtros
6. Teste: um caso em `*ApiIT` cobrindo criação e leitura do campo

### Adicionar um filtro

1. Campo novo no `*Filter` (opcional, com validação)
2. Predicado em `*Specifications`
3. Frontend: controle no `filterForm` e campo no template
4. Teste: um caso em `filters*` do `*ApiIT`

### Adicionar uma entidade nova, ponta a ponta

1. Migration com a tabela
2. `Entity` estendendo `BaseEntity`, `Repository`, `Specifications`
3. DTOs `Request` / `Response` / `Filter`
4. `Service` com `@Transactional` e `Controller` com `@Tag` e `@Operation`
5. Frontend: modelo, serviço de API, rotas lazy, lista + formulário + detalhe
6. Item na navegação em `app.ts`
7. Testes: `*ApiIT` para CRUD e filtros, `*Test` para regra pura

### Mudar uma regra de negócio

1. Atualize a premissa em `06-premissas-e-decisoes.md` — a decisão vem antes do código
2. Ajuste `OpportunityService` (regras de status vivem só ali)
3. Ajuste ou acrescente o teste em `OpportunityRulesIT`, com o ID da premissa no `@DisplayName`
4. Reflita a mudança na §4 deste documento

---

## 9. Armadilhas já encontradas

Cada uma custou tempo. Todas estão detalhadas em
[`05-execucoes-de-testes-ia.md`](./05-execucoes-de-testes-ia.md).

| Armadilha | Como evitar |
|---|---|
| `add_header` dentro de um `location` do nginx **descarta** os herdados do `server` | Cabeçalhos ficam em `security-headers.conf`, incluído em cada `location` |
| `proxy_pass` com barra final remove o prefixo casado | Sem barra. Actuator e Swagger publicam sob `/api` para o proxy mapear 1 para 1 |
| Surefire ignora classes `*IT` por padrão | `<includes>` explícito no `pom.xml`. Se um teste "não roda", confira isso primeiro |
| `@EnableJpaAuditing` na classe da aplicação quebra `@WebMvcTest` | Fica em `JpaAuditingConfig` |
| `@Transactional` em método auto-invocado não passa pelo proxy | Foi o bug do seeder. Persista explicitamente (`saveAll`) ou mova para outro bean |
| A CSP bloqueia o handler inline do CSS crítico do Angular | `inlineCritical: false` na build de produção |
| Testcontainers × Docker 25+ (`client version 1.32 is too old`) | System property `api.version`, alimentada por `scripts/mvn.sh` |
| `*matCellDef="let x"` entrega `any`; indexar `Record<Enum, …>` com `any` não compila | Acessores por função em `core/labels.ts` |

---

## 10. Onde as coisas estão

| Preciso de… | Está em |
|---|---|
| O enunciado original | [`00-fonte-teste-tecnico.md`](./00-fonte-teste-tecnico.md) |
| Plano, modelo de dados, fases | [`01-plano-de-desenvolvimento.md`](./01-plano-de-desenvolvimento.md) |
| Como rodar | [`02-manual-de-execucao.md`](./02-manual-de-execucao.md) |
| Como testar | [`04-qa-agentificavel.md`](./04-qa-agentificavel.md) |
| O que já quebrou e por quê | [`05-execucoes-de-testes-ia.md`](./05-execucoes-de-testes-ia.md) |
| Premissas, ADRs, limitações | [`06-premissas-e-decisoes.md`](./06-premissas-e-decisoes.md) |
| Contrato vivo da API | http://localhost:4200/api/swagger-ui.html |

---

## 11. Backlog de evolução

Em ordem de valor, com as limitações correspondentes:

1. **Papéis e permissões** (L-01) — hoje todo usuário autenticado faz tudo
2. **Refresh token** (L-02) — a sessão expira e exige novo login
3. **Vendedor responsável pela oportunidade** (L-03) — permite "minhas oportunidades" e comissão
4. **Histórico de mudanças de estágio** (L-05) — timeline na tela de detalhes, e tempo médio por etapa
5. **Fotos dos veículos** (L-06)
6. **Enums como tabelas administráveis** (L-04)
7. **Paginação por cursor** (L-07) — só faz diferença em volume alto
