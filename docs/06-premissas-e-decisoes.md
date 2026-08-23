# Premissas, Decisões Técnicas e Limitações

O enunciado autoriza explicitamente assumir premissas onde o negócio ou a técnica não estiverem
completamente especificados, exigindo que sejam documentadas. Este documento é esse registro.

- **Premissa (P-xx)** — algo que o enunciado não define e foi decidido para viabilizar o
  desenvolvimento.
- **Decisão técnica (ADR-xx)** — escolha de engenharia entre alternativas viáveis.
- **Limitação (L-xx)** — algo consciente que ficou fora do escopo.

---

## 1. Premissas de negócio

| ID | Premissa | Origem | Justificativa |
|---|---|---|---|
| **P-01** | Existe **autenticação** por e-mail e senha (JWT), com um usuário demo criado pelo seed | Não há tela de login nas telas mínimas, mas há o requisito "segurança mínima" | Uma API de CRM totalmente aberta contradiz o critério de avaliação "segurança mínima". O login é um acréscimo, não substitui nenhuma tela mínima |
| **P-02** | Um veículo pode ter **várias oportunidades abertas simultâneas** | Não especificado | É o comportamento real de um CRM: vários leads disputam o mesmo carro |
| **P-03** | Não é permitido criar oportunidade para veículo com status `SOLD` → `409 Conflict` | Não especificado | Evita dado inconsistente; complementa P-02 |
| **P-04** | Ao mover uma oportunidade para `SOLD`, o veículo passa a `SOLD` e as demais oportunidades **abertas** daquele veículo passam a `LOST`, na mesma transação | "Vendido" aparece como status de veículo **e** de oportunidade, sem dizer se são ligados | Sem essa sincronia os dois status divergem e o dashboard mente |
| **P-05** | Ao mover uma oportunidade para `IN_NEGOTIATION` ou `PROPOSAL_SENT`, um veículo `AVAILABLE` passa a `RESERVED` | O enunciado cita "reservado" como status de veículo mas não diz o que o produz | Dá sentido ao status `RESERVED`, que de outro modo nunca seria atingido |
| **P-06** | Se a última oportunidade ativa de um veículo `RESERVED` virar `LOST`, o veículo volta a `AVAILABLE` | Contrapartida de P-05 | Evita veículo preso em `RESERVED` para sempre |
| **P-07** | Excluir cliente ou veículo com oportunidades vinculadas é **bloqueado** (`409`) | Não especificado | Preserva integridade referencial e o histórico comercial. A alternativa (cascade) apagaria negociações silenciosamente |
| **P-08** | Exclusão é **hard delete** quando não há vínculo | Não especificado | O enunciado pede "excluir", não pede histórico nem auditoria de exclusão |
| **P-09** | **E-mail de cliente é único** (case-insensitive) | Não especificado | Evita cadastro duplicado, problema clássico de CRM. Retorna `409` com mensagem clara |
| **P-10** | Enums de status e de "interesse principal" são **fechados**, com exatamente os valores citados no enunciado | O texto usa "como…", o que poderia sugerir lista exemplificativa | Escopo fechado é testável e suficiente. Transformar em tabela de domínio configurável fica como melhoria futura (L-04) |
| **P-11** | Transições de status da oportunidade são **livres** (sem máquina de estados rígida), exceto P-03 | Não especificado | Vendedor precisa poder corrigir um status registrado por engano |
| **P-12** | Não existe conceito de **vendedor responsável** pela oportunidade | Não modelado no enunciado | O login (P-01) é controle de acesso, não de propriedade do registro. Ownership fica em L-03 |
| **P-13** | Telefone é brasileiro (10–11 dígitos), armazenado só com dígitos e formatado na interface | Não especificado | Consistência de busca e de exibição |
| **P-14** | Valores monetários em **BRL**, interface em **pt-BR** | Não especificado | Contexto do teste |
| **P-15** | O seed carrega uma base de demonstração (veículos, clientes e oportunidades) por padrão | O enunciado pede que a estratégia de seed esteja documentada, sem definir conteúdo | O avaliador precisa ver o dashboard e os filtros funcionando no primeiro boot, sem cadastrar nada à mão. Desligável via `APP_SEED_ENABLED=false` |

## 2. Decisões técnicas

| ID | Decisão | Alternativas consideradas | Motivo |
|---|---|---|---|
| **ADR-01** | **Monorepo** com `backend/` e `frontend/` | Dois repositórios | O enunciado pede um repositório e um `docker compose up --build` na raiz |
| **ADR-02** | **Flyway** para o schema, com `hibernate.ddl-auto=validate` | `ddl-auto=update`, scripts manuais | Schema versionado, revisável e reproduzível; o Hibernate nunca altera o banco em silêncio |
| **ADR-03** | Enums como `VARCHAR` + `CHECK`, não como `ENUM` do Postgres | Tipo `ENUM` nativo | `ALTER TYPE ... ADD VALUE` não roda dentro de transação, o que complica migrations futuras |
| **ADR-04** | IDs em **UUID** gerados pela aplicação | `BIGSERIAL` | Evita enumeração sequencial de recursos pela API (`/vehicles/1`, `/vehicles/2`, …) |
| **ADR-05** | **JPA Specifications** para os filtros dinâmicos | Query methods, JPQL por combinação, QueryDSL | Combina filtros opcionais sem explosão de métodos e sem concatenar SQL |
| **ADR-06** | Erros no formato **RFC 9457 `ProblemDetail`** | Formato próprio | Padrão suportado nativamente pelo Spring 6; contrato de erro previsível para o frontend e para agentes de IA |
| **ADR-07** | **nginx faz proxy de `/api`** para o backend | CORS liberado no backend | Origem única elimina CORS e reduz superfície de ataque; só o frontend publica porta |
| **ADR-08** | **Angular Material** como biblioteca de UI | PrimeNG, Bootstrap, CSS próprio | Componentes acessíveis e responsivos prontos; o enunciado não pede design sofisticado, e sim clareza e consistência |
| **ADR-09** | Testes de integração com **Testcontainers** (Postgres real) | Banco H2 em memória | H2 não valida as `CHECK` constraints, os índices funcionais `LOWER()` nem as migrations Flyway do Postgres |
| **ADR-10** | **JWT stateless** (HS256), sem sessão no servidor | Sessão com cookie + CSRF | Coerente com SPA + API; sem estado no backend, mais simples de containerizar |
| **ADR-11** | Um único endpoint agregado `GET /dashboard/summary` | Cinco chamadas de contagem no frontend | Uma requisição em vez de cinco na tela inicial; agregação onde os dados estão |
| **ADR-12** | Containers de runtime **sem root**, imagens slim (`-alpine`, `-jre`) | Imagens padrão como root | Redução de superfície e de privilégio, dentro de "boas práticas básicas de segurança" |

## 3. Limitações conhecidas

| ID | Limitação | Por quê | Como evoluiria |
|---|---|---|---|
| **L-01** | Sem perfis/papéis (todo usuário autenticado tem acesso total) | Fora do escopo do enunciado | Adicionar `roles` em `users` e `@PreAuthorize` nos controllers |
| **L-02** | Sem refresh token — a sessão expira e exige novo login | Escopo | Endpoint `/auth/refresh` com token rotativo |
| **L-03** | Oportunidade não tem vendedor responsável (P-12) | Escopo | FK `owner_id` → `users` + filtro "minhas oportunidades" |
| **L-04** | Enums fechados em código (P-10) | Escopo | Tabelas de domínio administráveis pela interface |
| **L-05** | Sem histórico/auditoria de alterações de status | Escopo | Tabela `opportunity_status_history` + timeline na tela de detalhes |
| **L-06** | Sem upload de fotos dos veículos | Não pedido | Storage de objetos + campo de galeria |
| **L-07** | Sem paginação server-side em cenários de altíssimo volume (sem cursor) | Volume esperado é pequeno | Paginação por cursor (keyset) |
| **L-08** | Ambiente de desenvolvimento sem Java/Node nativos nesta máquina | Constatado: só Docker está disponível no WSL | Todo build e teste roda em container — o que, aliás, é exatamente o que o avaliador fará |

## 4. Pendências

| ID | Pendência | Bloqueia |
|---|---|---|
| **D9** | Conta e nome do repositório GitHub para publicação (o `gh` CLI não está instalado nesta máquina) | Apenas a Entrega 1 |
