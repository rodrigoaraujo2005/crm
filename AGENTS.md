# Guia para agentes de IA

Ponto de entrada curto para quem — pessoa ou agente — vai trabalhar neste repositório.
A referência completa é [`docs/03-documentacao-semantica.md`](docs/03-documentacao-semantica.md).

---

## O que é

CRM de venda de carros: **veículos**, **clientes** e **oportunidades** (a negociação que liga os
dois). Angular 22 + Spring Boot 3.5 + PostgreSQL 16, tudo em Docker.

## Antes de escrever qualquer código

1. **`docs/00-fonte-teste-tecnico.md`** é a fonte de verdade dos requisitos — transcrição fiel do
   enunciado. Nada que esteja lá pode ser removido; nada que não esteja lá é requisito.
2. **`docs/06-premissas-e-decisoes.md`** tem as premissas (`P-xx`), decisões (`ADR-xx`) e limitações
   (`L-xx`). Se sua mudança contraria uma premissa, **atualize a premissa primeiro**.
3. **`docs/03-documentacao-semantica.md` §9** lista armadilhas que já custaram tempo aqui. Vale
   ler antes de depurar algo estranho.

## Como rodar

```bash
cp .env.example .env      # gere os segredos: manual §2
docker compose up --build # http://localhost:4200
```

**Java, Maven e Node não precisam estar instalados.** Tudo roda em container:

```bash
./scripts/mvn.sh test     # backend: 50 testes (unitários, fatia web, integração com Postgres real)
./scripts/e2e.sh          # navegador real: 31 checagens (exige o ambiente no ar)

docker run --rm -u "$(id -u):$(id -g)" -e HOME=/tmp \
  -v "$PWD/frontend:/w" -w /w node:22-alpine npx ng test --no-watch   # frontend: 34 testes
```

## A regra mais importante do domínio

**O status do veículo é derivado das suas oportunidades, não atualizado passo a passo.**

```
alguma oportunidade SOLD?                      → veículo SOLD
senão, alguma IN_NEGOTIATION ou PROPOSAL_SENT? → veículo RESERVED
senão                                          → veículo AVAILABLE
```

Isso vive em `OpportunityService#syncVehicleStatus` e roda depois de qualquer alteração nas
oportunidades de um veículo. **Não espalhe `setStatus` pelo código** — se a regra mudar, mude ali.

Demais regras (P-02 a P-11) em `docs/03-documentacao-semantica.md` §4, cada uma com teste em
`OpportunityRulesIT`.

## Convenções que importam

- **Inglês** no código e na API, **português** na interface e nos comentários
- Entidade JPA **nunca** aparece na API — sempre há DTO no meio
- DTOs são `record`; o construtor compacto normaliza antes da validação
- Tradução de enum só em `frontend/src/app/core/labels.ts`
- Testes: `*Test` é rápido e sem banco; `*IT` sobe a aplicação e um PostgreSQL real
- `@DisplayName` em português, citando a premissa quando houver
- Comentário explica **por quê**. Se descreve o que a linha faz, apague

## Ao terminar uma mudança

- [ ] `./scripts/mvn.sh test` verde
- [ ] `ng test --no-watch` verde
- [ ] `docker compose up --build` sobe os três serviços saudáveis
- [ ] `./scripts/e2e.sh` sem erro de console
- [ ] Teste novo citando o ID da premissa, se mexeu em regra
- [ ] Premissa atualizada em `docs/06-premissas-e-decisoes.md`, se mudou comportamento
- [ ] Rodada registrada em `docs/05-execucoes-de-testes-ia.md`, se encontrou bug ao verificar

## Nunca

- Ignorar (`@Disabled`, `.skip`) um teste para fazer a suíte passar
- Afrouxar uma asserção sem entender por que ela falhou
- Relaxar segurança (CSP, exigência de token, validação) para "destravar" algo — em R9 a CSP
  correta quebrou o carregamento das fontes, e a solução foi mudar o **build**, não a política
- Concluir que funciona sem ter aberto a aplicação no navegador
- Colocar segredo fora de variável de ambiente

## Mapa rápido

| Preciso de… | Onde |
|---|---|
| Requisitos originais | `docs/00-fonte-teste-tecnico.md` |
| Plano e fases | `docs/01-plano-de-desenvolvimento.md` |
| Rodar e resolver problemas | `docs/02-manual-de-execucao.md` |
| Domínio, API, convenções | `docs/03-documentacao-semantica.md` |
| Como testar e validar | `docs/04-qa-agentificavel.md` |
| O que já quebrou e por quê | `docs/05-execucoes-de-testes-ia.md` |
| Premissas, ADRs, limitações | `docs/06-premissas-e-decisoes.md` |
| Contrato vivo da API | http://localhost:4200/api/swagger-ui.html |
