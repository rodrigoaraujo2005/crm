# Quality Assurance para Execução Agentificável

**Entrega 4.** Como validar este projeto: o que testar, com quais comandos, e como decidir se a
entrega está boa. Escrita para que um agente de IA consiga executar a verificação inteira sem
precisar inferir nada.

---

## 1. A lição que orienta esta estratégia

Durante o desenvolvimento, **os bugs que teriam chegado ao avaliador não foram encontrados pelos
testes automatizados**. Foram encontrados exercitando a aplicação de verdade:

- O proxy do nginx removia o prefixo `/api` e **toda** chamada de negócio dava `500`. O MockMvc
  chama o controller direto, sem nginx — não havia como pegar.
- A CSP bloqueava o carregamento da folha de estilo e os ícones apareciam como texto cru. O build
  passava e os testes unitários não usam CSS.
- O seeder deixava todos os veículos como disponíveis, por causa de `@Transactional` auto-invocado.
  Só apareceu ao subir o ambiente do zero.

Daí a regra que governa todo este documento:

> **Suíte verde não é entrega verificada.** Toda validação termina com a aplicação rodando em
> Docker, exercitada como um usuário a exercitaria.

---

## 2. Pirâmide de testes

| Nível | O que cobre | Ferramenta | Onde | Tempo |
|---|---|---|---|---|
| Unitário (back) | Validadores e lógica pura | JUnit 5 | `*Test.java` | ms |
| Fatia web | Contrato HTTP: códigos, formato de erro | `@WebMvcTest` + MockMvc | `*WebTest.java` | ~2 s |
| Integração (back) | Regras, repositórios, Specifications, migrations, segurança | Testcontainers + PostgreSQL real | `*IT.java` | ~30 s |
| Unitário (front) | Serviços, store de listagem, erros de formulário, sessão | Vitest | `*.spec.ts` | ~5 s |
| Verificação em navegador | As 8 telas, responsividade, fluxo de autenticação | Playwright em container | `e2e/` | ~40 s |
| Exploratório | Checklist manual (§7) | pessoa | — | — |

**Por que PostgreSQL real e não H2:** o schema usa `CHECK` constraints, índices funcionais
`LOWER(...)` e migrations Flyway específicas do PostgreSQL. Num banco em memória, tudo isso passa
sem ser verificado — que é justamente o oposto do objetivo (ADR-09).

---

## 3. Comandos

Nenhum exige Java, Maven ou Node instalados. Só Docker.

### Backend — suíte completa
```bash
./scripts/mvn.sh test
```
Esperado: `Tests run: 50, Failures: 0, Errors: 0` · `BUILD SUCCESS`

### Backend — uma classe
```bash
./scripts/mvn.sh test -Dtest=OpportunityRulesIT -DfailIfNoSpecifiedTests=false
```

### Backend — cobertura
```bash
./scripts/mvn.sh verify
# relatório em backend/target/site/jacoco/index.html
```

### Frontend — unitários
```bash
docker run --rm -u "$(id -u):$(id -g)" -e HOME=/tmp \
  -v "$PWD/frontend:/w" -w /w node:22-alpine npx ng test --no-watch
```
Esperado: `Test Files 6 passed · Tests 34 passed`

### Frontend — build de produção
```bash
docker run --rm -u "$(id -u):$(id -g)" -e HOME=/tmp \
  -v "$PWD/frontend:/w" -w /w node:22-alpine npx ng build
```
Esperado: `Application bundle generation complete`, **sem WARNING de budget**.

### Verificação em navegador (a que pega o que o resto não pega)
```bash
./scripts/e2e.sh
```
Sobe nada por conta própria — exige o ambiente no ar (`docker compose up -d`). Roda Playwright em
container, percorre as telas, checa o fluxo de autenticação e **falha se houver erro de console ou
requisição com falha**. As capturas ficam em `e2e/output/`.

### Tudo de uma vez
```bash
docker compose up -d --build
./scripts/mvn.sh test
docker run --rm -u "$(id -u):$(id -g)" -e HOME=/tmp -v "$PWD/frontend:/w" -w /w node:22-alpine npx ng test --no-watch
./scripts/e2e.sh
```

---

## 4. Matriz requisito × teste

Cada requisito do enunciado, e onde ele é verificado. Um requisito sem linha aqui é um requisito
sem cobertura.

| Requisito | Critério de aceite | Verificado em |
|---|---|---|
| **R1** Cadastro de veículos | Criar com os 7 campos; obrigatórios validados; ano até o ano seguinte | `VehicleApiIT.createsVehicle`, `rejectsInvalidPayload`, `ModelYearValidatorTest` |
| **R2** Cadastro de clientes | Criar com os 4 campos; e-mail válido e único; telefone com máscara normalizado | `CustomerApiIT.normalizesPhoneAndEmail`, `rejectsInvalidContact`, `rejectsDuplicateEmail` |
| **R3** Oportunidades | Associação cliente+veículo, estágio, valor, observações | `OpportunityRulesIT.*`, `listsWithEmbeddedSummariesAndFilters` |
| **R4** Consulta e filtros | Filtros opcionais e combináveis nas três entidades, com paginação e ordenação | `VehicleApiIT.filtersVehicles`, `paginatesAndSorts`, `CustomerApiIT.searchesAcrossFields`, `OpportunityRulesIT.listsWithEmbeddedSummariesAndFilters` |
| **R5** Persistência em PostgreSQL | Schema via Flyway; Hibernate apenas valida | Todo `*IT` roda contra PostgreSQL real; `flyway_schema_history` conferido no manual §4 |
| **R6** Segurança mínima | Validação, erros sem vazamento, 401 sem token, segredos por env | `AuthApiIT.*`, `VehicleControllerWebTest.hidesInternalFailures`, `rejectsUnknownStatus` |
| **R7** 8 telas mínimas | Todas renderizam com dados e permitem as ações previstas | `e2e/` (capturas em `e2e/output/`) + checklist §7 |
| **R8** Docker e execução | `docker compose up --build` sobe tudo saudável, sem passo manual | §5 (do zero) |
| **P-02…P-08, P-11** Regras derivadas | Ver §4 de `03-documentacao-semantica.md` | `OpportunityRulesIT` (13 casos), `*ApiIT.blocksDeletionWhenLinkedToOpportunity` |

### Cobertura de segurança em detalhe

| Ameaça | Mitigação | Teste |
|---|---|---|
| Acesso sem autenticação | Toda a API de negócio exige token | `AuthApiIT.rejectsUnauthenticatedAccess` (leitura **e** escrita) |
| Enumeração de contas | Resposta idêntica para e-mail inexistente e senha errada | `AuthApiIT.loginFailuresAreIndistinguishable` (compara os corpos) |
| Token forjado | Assinatura HS256 verificada | `AuthApiIT.rejectsTamperedToken` |
| Token de conta removida | Filtro confere que o usuário ainda existe | `AuthApiIT.rejectsTokenOfDeletedUser` |
| Segredo fraco | Aplicação recusa subir | `JwtService.validateAndBuildKey` (manual §6 do manual de execução) |
| Vazamento em erro | `500` genérico com `traceId`, sem stack trace | `VehicleControllerWebTest.hidesInternalFailures` |
| Vazamento de hash de senha | `LoginResponse` não tem o campo | `AuthApiIT.loginSucceeds` |
| Injeção de SQL | JPA Specifications parametrizadas | Ausência de concatenação (revisão de código) |
| Clickjacking / MIME sniffing / XSS | Cabeçalhos no nginx | `curl -I` no §5 |

---

## 5. Roteiro de verificação da entrega

O que rodar antes de considerar a entrega pronta. **Na ordem.**

### Passo 1 — Ambiente do zero
```bash
docker compose down -v
cp .env.example .env
sed -i "s|^POSTGRES_PASSWORD=.*|POSTGRES_PASSWORD=$(openssl rand -hex 16)|" .env
sed -i "s|^JWT_SECRET=.*|JWT_SECRET=$(openssl rand -base64 48 | tr -d '\n')|" .env
sed -i "s|^DEMO_USER_PASSWORD=.*|DEMO_USER_PASSWORD=$(openssl rand -hex 12)|" .env
docker compose up -d --build
docker compose ps
```
✅ Os três serviços em `healthy`, sem nenhum comando adicional.

### Passo 2 — Migrations e seed
```bash
docker compose logs backend | grep -i "seed\|flyway"
```
✅ Migration `V1` aplicada; seed reportando 18 veículos, 12 clientes, 15 oportunidades.

### Passo 3 — Suítes automatizadas
```bash
./scripts/mvn.sh test
docker run --rm -u "$(id -u):$(id -g)" -e HOME=/tmp -v "$PWD/frontend:/w" -w /w node:22-alpine npx ng test --no-watch
```
✅ 50/50 no backend, 34/34 no frontend.

### Passo 4 — Segurança na aplicação real
```bash
curl -s -o /dev/null -w "GET  /vehicles sem token -> %{http_code}\n" http://localhost:4200/api/v1/vehicles
curl -s -o /dev/null -w "POST /vehicles sem token -> %{http_code}\n" -X POST http://localhost:4200/api/v1/vehicles -H 'Content-Type: application/json' -d '{}'
curl -sI http://localhost:4200/ | grep -iE "content-security|x-frame|x-content-type|referrer"
docker compose ps --format '{{.Service}} -> {{.Ports}}'
```
✅ `401` nos dois; os quatro cabeçalhos presentes; **apenas o frontend publica porta**.

### Passo 5 — Navegador
```bash
./scripts/e2e.sh
```
✅ Todas as checagens `ok`, nenhum erro de console, nenhuma requisição com falha.

### Passo 6 — Regras de negócio ponta a ponta
Manual, na interface, 2 minutos:
1. Abra um veículo `AVAILABLE` e crie uma oportunidade em **Em negociação** para ele
2. Volte a Veículos → ele deve estar **Reservado** (P-05)
3. Crie uma segunda oportunidade para o mesmo veículo (P-02) e marque a primeira como **Vendido**
4. A segunda deve virar **Perdido** e o veículo **Vendido** (P-04)
5. Tente criar uma terceira oportunidade para esse veículo → mensagem de conflito (P-03)
6. Tente excluir o veículo → mensagem de conflito (P-07)

---

## 6. Definição de pronto

Uma alteração só está pronta quando:

- [ ] `./scripts/mvn.sh test` verde
- [ ] `ng test --no-watch` verde
- [ ] `ng build` sem WARNING de budget
- [ ] `docker compose up --build` sobe os três serviços saudáveis
- [ ] `./scripts/e2e.sh` sem erro de console e sem requisição falha
- [ ] A regra alterada tem teste citando o ID da premissa no `@DisplayName`
- [ ] Premissa nova ou modificada registrada em `06-premissas-e-decisoes.md`
- [ ] Bug encontrado durante a verificação registrado em `05-execucoes-de-testes-ia.md`
- [ ] Nenhum segredo novo fora de variável de ambiente

---

## 7. Checklist exploratório

O que a automação não cobre bem.

### Responsividade
Testar em **360 px**, **768 px** e **1440 px**:
- [ ] Sem rolagem horizontal na página (a tabela rola dentro do próprio card)
- [ ] Gaveta sobreposta no celular e fixa no desktop
- [ ] Gaveta fecha sozinha ao navegar no celular
- [ ] Formulários em coluna única no celular, com botões em largura total

### Estados de tela
- [ ] Lista vazia sem filtro → "cadastre o primeiro"
- [ ] Lista vazia **com** filtro → "nenhum resultado" + botão de limpar (mensagens diferentes)
- [ ] Erro de carregamento → mensagem + "tentar novamente"
- [ ] Carregando → barra de progresso, sem pulo de layout

### Formulários
- [ ] Enviar vazio marca todos os obrigatórios
- [ ] Erro do servidor marca o campo certo (teste com e-mail duplicado)
- [ ] Botão de salvar desabilita durante o envio, sem duplicar o registro

### Interface
- [ ] Nenhum texto em inglês visível (atenção ao paginador e a datas)
- [ ] Valores em `R$ 1.234,56` e datas em `dd/MM/aaaa`
- [ ] Nenhum identificador técnico com underline visível (`NEW_LEAD`, `USED_CAR`)
- [ ] Ícones renderizados como ícones, não como texto

### Acessibilidade (verificação leve)
- [ ] Navegação por teclado alcança todas as ações
- [ ] Foco visível
- [ ] Botões de ícone têm `aria-label`

---

## 8. Instruções para um agente executar a validação

Se você é um agente de IA validando este projeto, siga isto.

**1. Prepare e suba**
```bash
cd <raiz-do-repo>
[ -f .env ] || cp .env.example .env
grep -q "change-me" .env && echo "ATENÇÃO: gere os segredos (ver manual §2)"
docker compose up -d --build
```
Aguarde até `docker compose ps` mostrar os três como `healthy`. Se algum ficar `unhealthy`, leia
`docker compose logs <serviço>` **antes** de tentar qualquer outra coisa.

**2. Execute as suítes na ordem da §3.** Rode uma de cada vez e leia a saída — não encadeie tudo
com `&&` e conclua pelo código de saída final.

**3. Ao encontrar uma falha, antes de corrigir:**
- Localize a **causa raiz**, não o sintoma. A falha pode estar no teste, e não no código — já
  aconteceu neste projeto (rodada R5 do registro de execuções)
- Confira se a armadilha já é conhecida: §9 de `03-documentacao-semantica.md`
- Se a correção mudar comportamento de negócio, atualize a premissa em
  `06-premissas-e-decisoes.md` **antes** de mexer no código

**4. Depois de corrigir:**
- Acrescente ou ajuste o teste que teria pegado o problema
- Registre a rodada em `05-execucoes-de-testes-ia.md`: comando, saída, causa, correção
- Rode a suíte inteira de novo, não só o teste que falhou

**5. Nunca:**
- Marque um teste como ignorado para fazer a suíte passar
- Afrouxe uma asserção sem entender por que ela falhou
- Relaxe uma restrição de segurança (CSP, exigência de token, validação) para "destravar" algo —
  em R9 a CSP correta quebrou o carregamento das fontes, e a solução certa foi mudar o **build**,
  não a política
- Conclua que está funcionando sem ter aberto a aplicação no navegador

**6. Ao relatar o resultado**, informe: comando executado, saída obtida (números reais, não
"passou"), o que falhou, causa raiz, correção aplicada e resultado após a correção.

---

## 9. Limites conhecidos desta estratégia

Declarados para que ninguém confunda ausência de teste com ausência de risco.

| Não coberto | Por quê | Risco |
|---|---|---|
| Carga e concorrência | Fora do escopo do teste técnico | Duas vendas simultâneas do mesmo veículo não foram exercitadas sob concorrência real; a transação protege a consistência, mas não há teste de corrida |
| Compatibilidade entre navegadores | Verificado só em Chromium | Baixo — nada de API exótica |
| Acessibilidade automatizada (axe) | Não integrado | Há checklist manual, mais superficial |
| Testes de mutação | Fora do escopo | Cobertura mede linhas executadas, não qualidade da asserção |
| Migrations de rollback | Só existe `V1` | Ainda não há histórico para reverter |
