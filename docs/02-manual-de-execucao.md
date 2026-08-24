# Manual de Execução

**Entrega 2.** Como instalar, configurar e rodar o CRM localmente em ambiente dockerizado.

---

## 1. Pré-requisitos

| Ferramenta | Versão mínima | Verificar com |
|---|---|---|
| Docker Engine | 20.10 | `docker --version` |
| Docker Compose | v2 (plugin `docker compose`) | `docker compose version` |

**É só isso.** Java, Maven, Node e Angular CLI **não precisam estar instalados** — tudo é compilado
e executado dentro de containers. O projeto foi desenvolvido numa máquina que não tem nenhuma
dessas ferramentas.

Recursos recomendados: 4 GB de RAM disponíveis para o Docker e ~2 GB de disco para as imagens.

---

## 2. Subir o ambiente

```bash
git clone <url-do-repositório> crm
cd crm

# 1. Crie o arquivo de ambiente a partir do modelo
cp .env.example .env

# 2. Gere os segredos locais (veja a seção 3 se preferir editar à mão)
sed -i "s|^POSTGRES_PASSWORD=.*|POSTGRES_PASSWORD=$(openssl rand -hex 16)|" .env
sed -i "s|^JWT_SECRET=.*|JWT_SECRET=$(openssl rand -base64 48 | tr -d '\n')|" .env
sed -i "s|^DEMO_USER_PASSWORD=.*|DEMO_USER_PASSWORD=$(openssl rand -hex 12)|" .env

# 3. Suba tudo
docker compose up --build
```

A primeira execução baixa as imagens e compila backend e frontend — leva de **3 a 6 minutos**
conforme a conexão. As seguintes sobem em segundos.

O ambiente está pronto quando os três serviços aparecem como `healthy`:

```bash
docker compose ps
#  NAME           STATUS
#  crm-backend    Up (healthy)
#  crm-db         Up (healthy)
#  crm-frontend   Up (healthy)
```

### Endereços

| O quê | URL |
|---|---|
| **Aplicação** | http://localhost:4200 |
| Documentação da API (Swagger UI) | http://localhost:4200/api/swagger-ui.html |
| Contrato OpenAPI (JSON) | http://localhost:4200/api/v3/api-docs |
| Health do backend | http://localhost:4200/api/actuator/health |

### Entrar na aplicação

O usuário de demonstração é criado automaticamente no primeiro boot, com as credenciais que estão
no seu `.env`:

```bash
grep -E "DEMO_USER" .env
```

Por padrão o e-mail é `admin@impar.local`; a senha é a que você gerou no passo 2.

> **Nenhuma senha real está versionada.** O `.env.example` traz apenas marcadores; o `.env` está no
> `.gitignore`.

---

## 3. Variáveis de ambiente

Todas ficam em `.env`, criado a partir de `.env.example`.

| Variável | Para que serve | Observação |
|---|---|---|
| `POSTGRES_DB` | Nome do banco | Padrão `crm` |
| `POSTGRES_USER` | Usuário do banco | Padrão `crm_app` |
| `POSTGRES_PASSWORD` | Senha do banco | **Obrigatória.** Gere com `openssl rand -hex 16` |
| `SPRING_DATASOURCE_URL` | URL JDBC | Aponta para o serviço `db` da rede do Compose |
| `SPRING_PROFILES_ACTIVE` | Perfil do Spring | `docker` |
| `JWT_SECRET` | Assinatura dos tokens (HS256) | **Obrigatória, mínimo 32 bytes.** Gere com `openssl rand -base64 48`. O backend **recusa subir** com segredo ausente ou curto |
| `JWT_EXPIRATION_MINUTES` | Validade do token | Padrão `120` |
| `DEMO_USER_EMAIL` | E-mail do usuário criado no boot | Padrão `admin@impar.local` |
| `DEMO_USER_PASSWORD` | Senha desse usuário | **Obrigatória para conseguir entrar** |
| `APP_SEED_ENABLED` | Liga a carga de demonstração | `true` (padrão) ou `false` |
| `FRONTEND_PORT` | Porta publicada no host | Padrão `4200` |
| `BACKEND_PORT`, `POSTGRES_PORT` | Portas de depuração | Só usadas se você descomentar os mapeamentos no `docker-compose.yml` |

**Por segurança, apenas o frontend publica porta.** Backend e banco ficam na rede interna do
Compose e não são acessíveis de fora da máquina. Para depurar, descomente os blocos `ports` dos
serviços `backend` e `db` em `docker-compose.yml`.

---

## 4. Banco de dados, migrations e seed

### Estrutura (migrations)

O schema é criado pelo **Flyway**, que roda automaticamente na subida do backend. Nenhum comando
manual é necessário.

- Scripts em `backend/src/main/resources/db/migration/`
- `V1__schema.sql` cria `users`, `vehicles`, `customers` e `opportunities`, com constraints,
  índices e chaves estrangeiras
- O Hibernate está em `ddl-auto: validate`: ele **confere** que o schema bate com as entidades, mas
  nunca cria nem altera nada. O dono do schema é o Flyway

Conferir o que foi aplicado:

```bash
docker compose exec db psql -U "$(grep ^POSTGRES_USER .env | cut -d= -f2)" -d crm \
  -c "SELECT version, description, success FROM flyway_schema_history;"
```

### Carga inicial (seed)

Com `APP_SEED_ENABLED=true` (padrão), o backend popula a base no primeiro boot:

- **18 veículos**, **12 clientes** e **15 oportunidades** distribuídas por todos os estágios do
  funil, para que o dashboard e os filtros tenham conteúdo desde o primeiro acesso
- O status dos veículos é derivado das oportunidades, como no uso normal: 11 disponíveis,
  6 reservados e 1 vendido

O seed é **idempotente**: só popula quando a base está vazia. Reiniciar os containers não duplica
nada, e o que você cadastrar sobrevive ao restart.

Para subir com a base limpa, use `APP_SEED_ENABLED=false` no `.env`. O usuário de login continua
sendo criado.

---

## 5. Comandos do dia a dia

```bash
docker compose up --build          # subir (primeira vez ou após mudar código)
docker compose up -d               # subir em segundo plano
docker compose ps                  # ver o estado e a saúde dos serviços
docker compose logs -f backend     # acompanhar os logs de um serviço
docker compose restart backend     # reiniciar um serviço
docker compose down                # parar tudo, preservando os dados
docker compose down -v             # parar e APAGAR o banco (volta ao estado inicial)
```

### Rodar os testes

Também sem instalar nada além do Docker:

```bash
# Backend: unitários + integração com PostgreSQL real (Testcontainers)
./scripts/mvn.sh test

# Frontend: unitários (Vitest)
docker run --rm -u "$(id -u):$(id -g)" -e HOME=/tmp \
  -v "$PWD/frontend:/w" -w /w node:22-alpine npx ng test --no-watch
```

Detalhes da estratégia de qualidade em [`04-qa-agentificavel.md`](./04-qa-agentificavel.md).

---

## 6. Troubleshooting

### `port is already allocated` na porta 4200

Outro processo ocupa a porta. Mude no `.env`:

```bash
echo "FRONTEND_PORT=4300" >> .env
docker compose up -d
```

### O backend não sobe e o log fala de `JWT_SECRET`

```
JWT_SECRET não configurado / JWT_SECRET curto demais: N bytes, mínimo 32
```

É proposital: a aplicação se recusa a rodar com um segredo fraco. Gere um válido:

```bash
sed -i "s|^JWT_SECRET=.*|JWT_SECRET=$(openssl rand -base64 48 | tr -d '\n')|" .env
docker compose up -d --force-recreate backend
```

### Não consigo fazer login

Confira as credenciais que estão de fato no seu `.env`:

```bash
grep -E "DEMO_USER" .env
```

Se você trocou `DEMO_USER_PASSWORD` **depois** do primeiro boot, o usuário já existe com a senha
antiga — o seeder não sobrescreve usuários existentes. Para recriar do zero:

```bash
docker compose down -v && docker compose up -d
```

### O frontend responde, mas as telas ficam vazias

Verifique se o backend está saudável e alcançável pelo proxy:

```bash
docker compose ps
curl -i http://localhost:4200/api/actuator/health
```

Um `401` nas chamadas de `/api/v1/...` é esperado quando não há sessão — faça login.

### Alterei o código e nada mudou

As imagens são construídas em multi-stage; é preciso reconstruir:

```bash
docker compose up -d --build
```

### Recomeçar do zero

```bash
docker compose down -v          # remove containers e o volume do banco
docker compose build --no-cache
docker compose up -d
```

### Verificar se tudo subiu corretamente

```bash
docker compose ps                                        # 3 serviços healthy
curl -s http://localhost:4200/api/actuator/health        # {"status":"UP"}
curl -s -o /dev/null -w "%{http_code}\n" \
  http://localhost:4200/api/v1/vehicles                  # 401 (sem token — correto)
```

---

## 7. O que roda onde

| Serviço | Imagem construída | Porta interna | Publicada |
|---|---|---|---|
| `frontend` | Node 22 (build) → nginx alpine | 8080 | `4200` |
| `backend` | Maven + Temurin 21 (build) → Temurin 21 JRE alpine | 8080 | — |
| `db` | `postgres:16-alpine` | 5432 | — |

O nginx serve a SPA e faz proxy de `/api` para o backend, de modo que tudo chega ao navegador pela
mesma origem — não há CORS e não há porta de API exposta. Os containers de runtime rodam com
usuário não-root.
