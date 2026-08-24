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
| [R8](#r8) | 2026-08-23 | F5–F6 | Compilação e testes do frontend | 27/27 verdes |
| [R9](#r9) | 2026-08-23 | F5–F6 | Navegador real (Playwright em container) | 3 bugs visuais → corrigidos |
| [R10](#r10) | 2026-08-23 | F7–F8 | Segurança e carga inicial, do zero | 2 falhas → corrigidas |
| [R11](#r11) | 2026-08-23 | F9 | Verificação final da entrega | tudo verde |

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

<a id="r8"></a>
## R8 — Frontend: compilação e testes unitários (F5–F6)

**Comandos:** `ng build`, `ng build --configuration development`, `ng test --no-watch`, todos em
container `node:22-alpine`.

### Falha 8.1 — indexação de enum quebra sob `strict`
```
TS7053: Element implicitly has an 'any' type because expression of type 'any'
can't be used to index type 'Record<VehicleStatus, string>'
```
**Causa:** `*matCellDef="let vehicle"` entrega a linha como `any`, e indexar um `Record<Enum, …>`
com `any` é erro no modo estrito.
**Correção:** acessores por função (`vehicleStatusLabel(status)`) em `core/labels.ts`. O tipo do
parâmetro resolve a chamada e os mapas continuam estritamente tipados — melhor que afrouxar o
tipo do mapa para `Record<string, …>`.

### Resultado dos testes
```
labels.spec.ts ............ 6/6    máscara de telefone, cobertura dos enums
api-error.spec.ts ......... 6/6    tradução do ProblemDetail, status 0, corpo inesperado
paged-list-store.spec.ts .. 7/7    filtro reseta página, ordenação, estado de erro
form-errors.spec.ts ....... 6/6    erros do servidor no campo, prioridade das mensagens
app.spec.ts ............... 2/2    shell
Test Files 5 passed · Tests 27 passed
```

Aviso de orçamento de bundle (636 kB iniciais, 139 kB comprimidos) resolvido elevando o limite
para 700 kB, com justificativa: o shell carrega Angular Material, e as telas são todas lazy.

---

<a id="r9"></a>
## R9 — Navegador real: o que só aparece renderizando

**Objetivo:** repetir para o frontend a lição de R6 — compilar e passar nos testes não é a mesma
coisa que funcionar. Playwright rodando em container
(`mcr.microsoft.com/playwright:v1.56.0-noble`, `--network host`) contra o stack dockerizado,
capturando as telas em 1440×950 e em 390×844, e coletando erros de console e requisições falhas.

Base populada com 18 veículos, 12 clientes e 15 oportunidades. **As regras do backend agiram
sozinhas durante a carga:** 6 veículos passaram a `RESERVED` e 1 a `SOLD`, sem nenhuma chamada
explícita alterando veículo — confirmação de P-04 e P-05 fora do ambiente de teste.

### Bug 9.1 — os ícones não carregavam (CSP × CSS crítico)
```
Refused to execute inline event handler because it violates the following
Content Security Policy directive: "default-src 'self'"    (×8)
```
**Diagnóstico:** o `beasties`, que o Angular usa para embutir o CSS crítico, emite
`<link rel="stylesheet" media="print" onload="this.media='all'">`. A CSP do nginx bloqueia
handlers inline, então o `onload` nunca roda, o `media` fica em `print` e **a folha de estilo
completa nunca é aplicada**. Na captura, os ícones apareciam como texto cru: `dir`, `da`, `gr`,
`ha`, `sear`.
**Por que passou por tudo:** o build é bem-sucedido, os testes unitários não usam CSS, e o `curl`
do R2 só olhava o HTML — nada disso renderiza a página.
**Correção:** `inlineCritical: false` na configuração de produção. A folha volta a ser um `<link>`
comum, a CSP continua fechada e não há handler inline. Custo: um FOUC mínimo, aceitável perto de
afrouxar a política de segurança.

### Bug 9.2 — paginador em inglês no meio de uma interface em português
**Detecção:** `Items per page:` e `1 – 10 of 18` na captura da lista.
**Causa:** o `MatPaginatorIntl` do Angular Material só traz textos em inglês.
**Correção:** `core/paginator-intl.ts` com os rótulos em pt-BR, registrado em `app.config.ts`.

### Bug 9.3 — mensagens de erro sobrepondo o campo seguinte
**Detecção:** na captura do formulário submetido vazio, os "Campo obrigatório." invadiam a linha
de baixo.
**Causa:** o grid do formulário não tinha espaçamento entre linhas, e o `subscriptSizing` padrão
(`fixed`) reserva apenas uma linha — um hint de duas linhas transborda.
**Correção:** `subscriptSizing: 'dynamic'` como padrão global, espaçamento de linha no grid e
`align-items: start` — sem o último, um select vazio esticava até a altura do campo mais alto da
linha.

### Verificação final
| Verificação | Resultado |
|---|---|
| 8 telas mínimas renderizando com dados reais | ✅ |
| Erros de console | ✅ nenhum |
| Requisições com falha | ✅ nenhuma |
| Validação do formulário | ✅ 6 campos marcados ao enviar vazio |
| Detalhe em diálogo, com as oportunidades do veículo | ✅ |
| Mobile 390×844: gaveta sobreposta, cards empilhados | ✅ |
| Rolagem horizontal indevida no mobile | ✅ nenhuma |
| Paginador, moeda e datas em pt-BR | ✅ |

Capturas em [`screenshots/`](./screenshots/).

---

<a id="r10"></a>
## R10 — Segurança e carga inicial (F7–F8)

**Comando:** `./scripts/mvn.sh test`, depois `docker compose down -v && docker compose up --build`
para exercitar a experiência real do avaliador: base vazia, tudo do zero.

### Falha 10.1 — a fatia web parou de carregar o contexto
```
Parameter 0 of constructor in br.com.impar.crm.auth.JwtAuthenticationFilter
required a bean of type 'br.com.impar.crm.auth.JwtService' that could not be found
```
**Causa:** `@WebMvcTest` inclui beans do tipo `Filter`, e o filtro JWT depende de `JwtService` e
`UserRepository`, que ficam fora da fatia.
**Correção:** os dois declarados como `@MockitoBean` no teste. Como os filtros estão desligados
(`addFilters = false`), basta que os beans existam.

Os testes de negócio também passaram a exigir sessão; receberam `@WithMockUser` no nível da classe,
com comentário apontando que quem cobre o 401 é o `AuthApiIT`.

### Bug 10.2 — o seed gravava o status errado dos veículos
**Detecção:** com a base recriada do zero, `GET /dashboard/summary` devolveu
`AVAILABLE: 18, RESERVED: 0, SOLD: 0`. O esperado, dadas as 15 oportunidades do seed, era
`11 / 6 / 1`.
**Causa:** `@Transactional` no método `populate`, chamado de dentro do lambda do
`ApplicationRunner` — auto-invocação não passa pelo proxy do Spring. Sem transação ativa, as
entidades devolvidas por `findAll()` estavam desanexadas, e o `setStatus` nelas nunca chegou ao
banco. O `flush()` seguinte não tinha o que gravar.
**Por que não apareceu antes:** a carga anterior tinha sido feita por `curl` contra a API, que
passa pelo serviço e pela transação de verdade. Só ao trocar por um seeder interno o problema
surgiu — e só ao subir do zero ele ficou visível.
**Correção:** persistência explícita com `saveAll` em vez de depender de dirty checking, e a
anotação enganosa removida com um comentário explicando por que ela não funcionaria ali.
**Verificação:** ambiente recriado do zero → `AVAILABLE: 11, RESERVED: 6, SOLD: 1`.

### Verificação da segurança na aplicação real
| Verificação | Esperado | Obtido |
|---|---|---|
| `GET /api/v1/vehicles` sem token | 401 | ✅ 401, corpo `ProblemDetail` |
| `POST /api/v1/vehicles` sem token | 401 | ✅ 401 |
| `GET /api/v1/dashboard/summary` sem token | 401 | ✅ 401 |
| Login com senha errada | 401 | ✅ 401 |
| Login com e-mail inexistente | 401, resposta idêntica à anterior | ✅ idêntica |
| Login correto | token JWT | ✅ |
| `GET /api/v1/vehicles` com token | 200 | ✅ |
| `/api/actuator/health`, `/api/v3/api-docs` | públicos | ✅ 200 |

E 14 checagens do fluxo no navegador: redirecionamento com destino preservado, erro de credencial,
retorno ao destino após entrar, sessão sobrevivendo ao reload, `guestGuard`, menu do usuário,
logout limpando o token, e token forjado encerrando a sessão com aviso de expiração.

Uma checagem falhou na primeira execução — "lista carregada com token (0 linhas)". **Não era bug da
aplicação:** o roteiro esperava pelo seletor `table`, que já existe durante o carregamento, com
zero linhas. Corrigido para esperar por `tbody tr`.

---

<a id="r11"></a>
## R11 — Verificação final da entrega (F9)

O roteiro de verificação passou a ser um script versionado, `scripts/e2e.sh`, em vez de trechos
avulsos: 31 checagens cobrindo autenticação, as 8 telas mínimas, validação de formulário, interface
em pt-BR, responsividade e logout. Falha se houver erro de console ou requisição com falha.

### Ajuste 11.1 — ruído de console mascarando sinal
**Detecção:** a primeira execução acusou 4 erros de console e retornou código 1, mesmo com as 31
checagens verdes.
**Análise:** eram os 401 que o próprio roteiro provoca (senha errada, token forjado) — o navegador
registra no console todo HTTP ≥ 400. Silenciar tudo seria pior: foi exatamente um erro de console
que revelou o bug de CSP em R9.
**Correção:** um marcador delimita os trechos em que erros HTTP são esperados; fora deles, qualquer
erro de console derruba a verificação.

### Bug 11.2 — teste de segurança intermitente que às vezes aceitava um token adulterado

**Detecção:** ao repetir a suíte na verificação final, `AuthApiIT.rejectsTamperedToken` falhou em
uma execução de cada três ou quatro. As demais rodadas passavam, e o teste isolado passava sempre.

**Causa:** o teste adulterava o token trocando o **último** caractere. Numa assinatura HS512
codificada em base64url, o caractere final carrega apenas 2 bits significativos — os outros 4 são
descartados na decodificação. Trocá-lo produz, em cerca de 25% dos casos, exatamente os mesmos
bytes de assinatura: o token continuava **legitimamente válido**, e a aplicação estava certa em
aceitá-lo.

**Por que importa mais que um teste chato:** um teste de segurança intermitente é pior que teste
nenhum. Quem visse a falha ocasional tenderia a reexecutar até passar, e o hábito de reexecutar
esconderia uma regressão real na verificação de assinatura.

**Correção:** a adulteração passou a alterar o primeiro caractere do **payload**, que tem os 6 bits
significativos — a mudança é sempre real e a assinatura nunca fecha. Aproveitando, o teste ganhou
mais dois casos determinísticos: assinatura truncada e assinatura vazia (a tentativa de `alg: none`
na marra). Três execuções seguidas, 8/8 em todas.

### Resultado
```
▸ Autenticação ............... 8/8
▸ Telas mínimas (R7) ......... 8/8
▸ Validação de formulário .... 1/1   (6 campos marcados)
▸ Interface em pt-BR ......... 4/4
▸ Responsividade ............. 3/3
▸ Logout e sessão expirada ... 5/5

Erros de console: nenhum
Requisições com falha: nenhuma
TUDO OK
```

| Suíte | Resultado |
|---|---|
| Backend (`./scripts/mvn.sh test`) | 50/50 |
| Frontend (`ng test --no-watch`) | 34/34 |
| Navegador (`./scripts/e2e.sh`) | 31/31 |
| Ambiente do zero (`down -v` → `up --build`) | 3 serviços saudáveis, seed correto |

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
4. **Endurecer a segurança pode quebrar a aplicação em silêncio.** A CSP do R1.4 foi a causa direta
   do R9.1: a política correta desativou o carregamento das fontes sem gerar erro de build nem de
   teste. Toda restrição de segurança precisa ser verificada com a página renderizada.
5. **Recriar o ambiente do zero encontra o que o ambiente vivo esconde.** O bug do seed (R10.2) era
   invisível numa base já populada; só apareceu com `docker compose down -v`. É também o caminho
   exato do avaliador, e por isso virou o primeiro passo do roteiro de verificação.
6. **Framework por baixo dos panos exige suspeita.** Três defeitos vieram de comportamento
   implícito: `add_header` que não é herdado, `proxy_pass` que reescreve o caminho por causa de uma
   barra, e `@Transactional` que não vale em auto-invocação. Nenhum deles gera aviso — todos foram
   descobertos comparando o resultado observado com o esperado.

---

## Como reproduzir

```bash
# backend — suíte completa (unitários + integração com Postgres real em container)
./scripts/mvn.sh test

# frontend — testes unitários (Vitest), sem Node instalado na máquina
docker run --rm -u $(id -u):$(id -g) -e HOME=/tmp \
  -v "$PWD/frontend:/w" -w /w node:22-alpine npx ng test --no-watch

# uma classe específica
./scripts/mvn.sh test -Dtest=OpportunityRulesIT -DfailIfNoSpecifiedTests=false

# relatório de cobertura em backend/target/site/jacoco/index.html
./scripts/mvn.sh verify
```

Nenhum desses comandos exige Java ou Maven na máquina. Os detalhes da estratégia estão em
[`04-qa-agentificavel.md`](./04-qa-agentificavel.md).
