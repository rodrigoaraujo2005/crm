# Registro das Execuções de Testes com Apoio de IA

**Entrega 5.** Registro contínuo das execuções reais de validação: o que foi rodado, com qual
ferramenta, o que saiu, o que quebrou e o que foi corrigido. Escrito durante o desenvolvimento, não
reconstruído no final.

**Ferramenta de IA usada:** Claude Code (modelo Claude Opus 5), atuando como par de programação —
escreveu código e testes, executou os comandos, leu as saídas e propôs as correções. Cada decisão
de aceitar ou rejeitar uma correção foi humana, e as premissas assumidas estão em
[`06-premissas-e-decisoes.md`](./06-premissas-e-decisoes.md).

**Ambiente:** WSL2, Docker 29.4.1 + Compose v5.1.3. **Sem Java, Maven ou Node instalados** — todo
build e teste roda em container, o mesmo caminho que o avaliador percorre.

---

## Índice das rodadas

| # | Data | Fase | Alvo | Resultado |
|---|---|---|---|---|
| [R1](#r1) | 2026-08-23 | F0 | Subida do ambiente dockerizado | 4 falhas → corrigidas |
| [R2](#r2) | 2026-08-23 | F0 | Verificação HTTP ponta a ponta | 1 falha → corrigida |
| [R3](#r3) | 2026-08-23 | F1–F4 | Compilação do backend | 2 falhas → corrigidas |
| [R4](#r4) | 2026-08-23 | F1–F4 | Suíte automatizada | 3 falhas de infraestrutura → corrigidas |
| [R5](#r5) | 2026-08-23 | F1–F4 | Suíte automatizada | 1 falha de teste → corrigida |
| [R6](#r6) | 2026-08-23 | F1–F4 | API real via navegador/curl | 2 bugs de produção → corrigidos |
| [R7](#r7) | 2026-08-23 | F1–F4 | Regressão + verificação final | 42/42 verdes |

---

<a id="r1"></a>
## R1 — Subida do ambiente dockerizado (F0)

**Objetivo:** validar o requisito central do enunciado — `docker compose up --build` sobe tudo sem
instalar a stack na máquina.

**Comando:** `docker compose up -d --build`

**Resultado:** `db` e `backend` saudáveis; `frontend` em *restart loop*.

### Falha 1.1 — nginx não-root não consegue escrever o pidfile
```
[emerg] 1#1: open() "/run/nginx.pid" failed (13: Permission denied)
```
**Causa:** a imagem roda como usuário `nginx` (decisão de segurança, ADR-12), mas o `nginx.conf`
padrão aponta o pidfile para `/run`, que não é gravável por ele. O `sed` inicial tentava substituir
`/var/run/nginx.pid`, caminho que a imagem não usa mais.
**Correção:** `sed -i 's#^pid .*#pid /tmp/nginx.pid;#'`, casando a diretiva inteira em vez de um
caminho literal. *(`frontend/Dockerfile`)*

### Falha 1.2 — `nginx -t` quebra o build da imagem
**Causa:** a validação de configuração resolve o host do `proxy_pass`, e `backend` só existe na rede
do Compose em tempo de execução.
**Correção:** validação removida do build, com o motivo registrado em comentário.

### Falha 1.3 — healthcheck sempre falha
```
wget: can't connect to remote host: Connection refused
```
**Causa:** o nginx escuta apenas em IPv4, e `localhost` dentro do container resolve `::1` primeiro.
De fora, pelo host, a mesma URL respondia 200 — o que tornava a falha confusa.
**Correção:** healthchecks passaram a usar `127.0.0.1`. *(frontend e backend)*

### Falha 1.4 — cabeçalhos de segurança ausentes na resposta
**Detecção:** `curl -sI http://localhost:4200/` não trazia CSP, `X-Frame-Options` nem os demais.
**Causa:** armadilha do nginx — diretivas `add_header` declaradas dentro de um `location`
**descartam** todas as herdadas do `server`. Como `location /` define seu próprio `Cache-Control`,
todos os cabeçalhos de segurança do bloco `server` eram silenciosamente perdidos.
**Correção:** cabeçalhos extraídos para `frontend/security-headers.conf`, incluído explicitamente em
cada `location`.

---

<a id="r2"></a>
## R2 — Verificação HTTP ponta a ponta (F0)

**Comandos:** `curl` contra `/`, `/dashboard`, `/api/actuator/health`, `/api/v3/api-docs`, e
inspeção de cabeçalhos.

**Resultado:** todos 200; SPA fallback funcionando; proxy alcançando o backend.

### Falha 2.1 — Google Fonts bloqueado pela própria CSP
**Detecção:** o `index.html` gerado pelo `ng add @angular/material` referenciava
`fonts.googleapis.com` e `fonts.gstatic.com`, enquanto a CSP declara `font-src 'self'`.
**Impacto:** Roboto e Material Icons não carregariam — e a aplicação dependeria de internet.
**Correção:** fontes auto-hospedadas via `@fontsource/roboto` e `material-icons`, declaradas em
`angular.json`; links externos removidos do `index.html`.
**Verificação:** `curl` no `index.html` não retorna mais nenhuma referência ao Google, e
`GET /media/material-icons-*.woff` responde 200.

---

<a id="r3"></a>
## R3 — Compilação do backend (F1–F4)

**Comando:** `./scripts/mvn.sh compile`

### Falha 3.1 — método estático em tipo de anotação
```
ModelYear.java:[37,16] modifier static not allowed here
```
**Causa:** tipos de anotação, ao contrário de interfaces, não aceitam métodos estáticos.
**Correção:** `maxAllowed()` movido para `ModelYearValidator`, onde de fato é usado.

### Falha 3.2 — anotação sem valor padrão
**Causa:** consequência da anterior; o compilador passou a tratar `maxAllowed` como elemento da
anotação.
**Correção:** resolvida junto com 3.1.

---

<a id="r4"></a>
## R4 — Primeira execução da suíte (F1–F4)

**Comando:** `./scripts/mvn.sh test`

**Resultado:** `Tests run: 9, Errors: 5` — e, pior, **31 testes sequer rodaram**.

### Falha 4.1 — testes de integração ignorados em silêncio
**Causa:** o Surefire só reconhece `*Test`, `Test*`, `*Tests` e `*TestCase`; as classes `*IT`
ficariam a cargo do Failsafe, que não estava configurado. A suíte reportava sucesso parcial sem
executar nenhuma regra de negócio — o tipo de falha que passa despercebido.
**Correção:** `<includes>` explícito no Surefire com `**/*Test.java` e `**/*IT.java`.

### Falha 4.2 — `@WebMvcTest` não carrega o contexto
**Causa:** `@EnableJpaAuditing` estava na classe `CrmApplication`. A anotação registra um bean que
exige `EntityManagerFactory`, ausente numa fatia web.
**Correção:** movida para `config/JpaAuditingConfig`, que a fatia não carrega.

### Falha 4.3 — Testcontainers não encontra o Docker
```
Could not find a valid Docker environment
UnixSocketClientProviderStrategy: failed with exception BadRequestException
(Status 400: client version 1.32 is too old. Minimum supported API version is 1.40)
```
**Diagnóstico:** duas causas encadeadas. Primeiro o container Maven não tinha acesso ao daemon —
resolvido montando `/var/run/docker.sock` e adicionando o grupo dono do socket. Depois, mesmo com
acesso, o `docker-java` embarcado no Testcontainers negocia a API **1.32**, e o Docker Engine 29
recusa qualquer versão abaixo de **1.40**.
**Tentativa descartada:** subir `docker-java` para 3.5.1 — o padrão continuou 1.32, então a mudança
foi revertida para não deixar no `pom.xml` um upgrade sem motivo.
**Correção:** system property `api.version` no Surefire, com padrão `1.41` (aceito por Docker 20.10
em diante) e sobrescrita por `scripts/mvn.sh` com a versão real do daemon local.

---

<a id="r5"></a>
## R5 — Suíte com a infraestrutura resolvida

**Comando:** `./scripts/mvn.sh test`
**Resultado:** `Tests run: 40, Failures: 1` — as 13 regras de negócio passaram na primeira execução.

### Falha 5.1 — asserção do teste estava errada, não o código
```
Expected no value at JSON path "$.detail" but found:
'O corpo da requisição não pôde ser lido...'
```
**Análise:** o teste `rejectsUnknownStatus` afirmava que `detail` não deveria existir. Mas o
`ApiExceptionHandler` preenche `detail` de propósito, com uma mensagem genérica e segura — a
intenção real do teste era garantir que **nada interno vazasse**.
**Correção:** asserção reescrita para verificar o que importa: que o `detail` é exatamente a
mensagem genérica, que não contém o nome da classe do enum e que não há `stackTrace` nem `trace`.
Nenhuma mudança no código de produção.

---

<a id="r6"></a>
## R6 — Exercício da API real (o passo que a suíte não cobria)

**Objetivo:** com 40 testes verdes, exercitar a aplicação como um cliente de verdade — via nginx,
com `curl`, contra o stack dockerizado. Foi aqui que apareceram os dois únicos bugs que teriam
chegado ao avaliador.

**Comando:** sequência de `curl` criando veículo → cliente → oportunidade e percorrendo P-03 a P-07.

### Bug 6.1 — o proxy do nginx removia o prefixo `/api`
```json
{"title":"Erro interno","status":500,"instance":"/v1/vehicles"}
```
**Causa:** `proxy_pass http://backend:8080/` — a **barra final** faz o nginx substituir o prefixo
casado, então `/api/v1/vehicles` chegava ao backend como `/v1/vehicles`, que não casa com nenhum
controller. Passou despercebido em R2 porque o único endpoint testado, `/api/actuator/health`,
funcionava justamente **por causa** da remoção do prefixo.
**Por que os testes não pegaram:** o MockMvc chama o controller direto, sem nginx no caminho. É uma
falha de integração que só existe na composição.
**Correção:** `proxy_pass http://backend:8080;` sem barra, repassando o URI inteiro; Actuator
(`management.endpoints.web.base-path`) e Swagger movidos para baixo de `/api`, de modo que o bloco
mapeie 1 para 1.

### Bug 6.2 — rota inexistente devolvia 500 em vez de 404
```
NoResourceFoundException: No static resource v1/opportunities.
→ traduzido para 500 pelo handler genérico
```
**Causa:** `NoResourceFoundException` não tinha handler próprio e caía no `@ExceptionHandler
(Exception.class)`. Qualquer erro de digitação na URL viraria erro interno, poluindo o log de
produção com falhas que não são falhas.
**Correção:** handlers dedicados para `NoResourceFoundException` (404),
`HttpRequestMethodNotSupportedException` (405) e `HttpMediaTypeNotSupportedException` (415).
**Regressão:** dois testes novos em `VehicleControllerWebTest`.

---

<a id="r7"></a>
## R7 — Verificação final de F1–F4

**Comando:** `./scripts/mvn.sh test`
```
ModelYearValidatorTest ......... 4/4
OpportunityRulesIT ............ 13/13
VehicleApiIT ................... 9/9
VehicleControllerWebTest ....... 7/7
DashboardApiIT ................. 2/2
CustomerApiIT .................. 7/7
Tests run: 42, Failures: 0, Errors: 0 — BUILD SUCCESS
```

**Verificação manual na aplicação rodando** (`docker compose up --build`, via `curl` no nginx):

| Verificação | Esperado | Obtido |
|---|---|---|
| Criar veículo | 201 | ✅ |
| Criar cliente com telefone `(11) 98888-7777` | persiste `11988887777`, e-mail em minúsculas | ✅ |
| Oportunidade `IN_NEGOTIATION` (P-05) | veículo → `RESERVED` | ✅ |
| Vender a oportunidade (P-04) | veículo → `SOLD`, concorrente → `LOST` | ✅ |
| Nova oportunidade em veículo vendido (P-03) | 409 | ✅ 409 |
| Excluir veículo com vínculo (P-07) | 409 | ✅ 409 |
| Rota inexistente | 404 | ✅ 404 |
| `/api/v1/dashboard/summary` | todas as chaves do enum, inclusive zeradas | ✅ |
| `/api/v3/api-docs` | 8 endpoints documentados | ✅ |

Dados de verificação removidos ao final; a base voltou a `0/0/0`.

---

## Leitura das rodadas

Três padrões que valem para a continuação do projeto:

1. **A suíte verde não substituiu o exercício da aplicação real.** Os dois bugs que chegariam ao
   avaliador (R6) estavam na composição nginx + Spring, invisível para o MockMvc. Toda fase daqui
   em diante termina com verificação no stack dockerizado, não só com `mvn test`.
2. **Falha silenciosa é pior que falha ruidosa.** Em R4.1 a suíte reportava sucesso sem executar 31
   testes; em R1.4 os cabeçalhos de segurança sumiam sem erro algum. Ambos só apareceram porque a
   saída foi conferida em vez de presumida.
3. **Nem toda falha de teste é bug de código.** Em R5.1 o teste é que estava errado. Corrigir o
   código para satisfazer uma asserção equivocada teria enfraquecido a proteção real.

---

## Como reproduzir

```bash
# suíte completa (unitários + integração com Postgres real em container)
./scripts/mvn.sh test

# uma classe específica
./scripts/mvn.sh test -Dtest=OpportunityRulesIT -DfailIfNoSpecifiedTests=false

# relatório de cobertura em backend/target/site/jacoco/index.html
./scripts/mvn.sh verify
```

Nenhum desses comandos exige Java ou Maven na máquina. Os detalhes da estratégia estão em
[`04-qa-agentificavel.md`](./04-qa-agentificavel.md).
