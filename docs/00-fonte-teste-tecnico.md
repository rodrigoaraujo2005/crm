# Fonte — Teste Técnico Ímpar (Java + Angular)

> Transcrição fiel do PDF `Teste_Tecnico_Impar-Java_Angular.pdf` (13 páginas).
> Este arquivo é a **fonte de verdade** dos requisitos. Nada aqui foi inferido ou acrescentado.
> A página 8 do PDF contém apenas o logotipo da Ímpar (sem texto).

---

## Sobre o documento

Este documento apresenta o desafio técnico do nosso processo seletivo para a posição de
desenvolvimento de software web: um CRM para venda de carros, construído em uma stack
definida (Angular, Java (Spring Boot) e PostgreSQL), totalmente dockerizado e preparado
para um fluxo moderno de desenvolvimento com apoio de IA.

## Boas-vindas

Como parte do processo seletivo para a posição de desenvolvimento de software web, o teste
técnico está num formato alinhado ao cenário atual de desenvolvimento com apoio de IA.

> "Neste desafio, o uso de ferramentas de IA é permitido e incentivado. O objetivo não é
> avaliar se você consegue desenvolver sem IA, mas sim **como você utiliza IA para acelerar a
> entrega, estruturar melhor o desenvolvimento, documentar requisitos, validar qualidade e
> manter controle técnico sobre o que está sendo produzido**."

## Desafio

Desenvolver um **sistema web de CRM para venda de carros**.

### Stack obrigatória

- **Frontend:** Angular
- **Backend:** Java (Spring Boot)
- **Banco de dados:** PostgreSQL
- **Empacotamento e execução:** toda a aplicação dockerizada (frontend, backend e banco de
  dados orquestrados via Docker e Docker Compose)

Dentro dessa stack há **liberdade** para escolher bibliotecas, padrões de arquitetura,
ferramentas de apoio e estrutura de projeto.

> "Caso algum ponto de negócio ou técnico não esteja completamente especificado, você poderá
> assumir premissas para viabilizar o desenvolvimento. Essas premissas deverão estar
> documentadas na entrega."

---

## Requisitos mínimos do sistema

### Cadastro de veículos
- Marca
- Modelo
- Ano
- Preço
- Cor
- Quilometragem
- Status do veículo, como disponível, reservado ou vendido

### Cadastro de clientes
- Nome
- E-mail
- Telefone
- Interesse principal, como SUV, hatch, sedan, utilitário, carro usado ou carro zero

### Gestão de oportunidades de venda
- Associação entre cliente e veículo
- Status da oportunidade, como novo lead, em negociação, proposta enviada, vendido ou perdido
- Valor proposto
- Observações da negociação

### Consulta e filtros
- Consulta de veículos
- Consulta de clientes
- Consulta de oportunidades
- Filtros básicos para busca e análise das informações cadastradas

### Persistência de dados
- O sistema deve persistir as informações cadastradas em PostgreSQL
- A estratégia de acesso a dados (ORM, migrations, mapeamento) fica a critério do candidato,
  desde que a decisão técnica esteja clara na entrega

### Segurança mínima
- O projeto deve demonstrar atenção a boas práticas básicas de segurança
- Esperamos cuidado com validação de dados, tratamento de erros, exposição de informações
  sensíveis, uso de variáveis de ambiente e organização geral da aplicação

---

## Telas mínimas esperadas

### Tela inicial / Dashboard
- Visão geral do CRM
- Indicadores básicos, como total de veículos, total de clientes e total de oportunidades
- Alguma visão resumida sobre oportunidades por status ou veículos por status

### Tela de veículos
- Listagem de veículos cadastrados
- Filtros ou busca básica
- Ação para cadastrar novo veículo
- Ação para visualizar, editar ou excluir um veículo

### Tela de cadastro / edição de veículo
- Formulário para criar ou editar um veículo
- Validação mínima dos campos obrigatórios

### Tela de clientes
- Listagem de clientes cadastrados
- Filtros ou busca básica
- Ação para cadastrar novo cliente
- Ação para visualizar, editar ou excluir um cliente

### Tela de cadastro / edição de cliente
- Formulário para criar ou editar um cliente
- Validação mínima dos campos obrigatórios

### Tela de oportunidades
- Listagem ou visualização das oportunidades de venda
- Filtros por status, cliente ou veículo
- Ação para criar nova oportunidade
- Ação para visualizar, editar ou excluir uma oportunidade

### Tela de cadastro / edição de oportunidade
- Formulário para criar ou editar uma oportunidade
- Associação entre cliente e veículo
- Definição de status da negociação
- Registro de valor proposto e observações

### Tela de detalhes
- O sistema deve permitir visualizar os detalhes de um veículo, cliente ou oportunidade
- Essa visualização pode ser feita em uma tela específica, modal, drawer ou outra abordagem
  definida pelo candidato

> "Não é necessário um design sofisticado, mas esperamos uma interface clara, navegável,
> organizada, minimamente consistente e **responsiva**, com adaptação adequada para diferentes
> tamanhos de tela, incluindo desktop e dispositivos móveis."

---

## Requisitos técnicos de empacotamento e execução

O projeto deverá ser entregue dockerizado. A aplicação deve poder ser executada localmente por
meio de containers, **sem depender da instalação manual da stack** na máquina do avaliador,
além do Docker e Docker Compose.

A entrega deverá conter, no mínimo:

### Dockerfile
- Arquivo responsável por construir a imagem da aplicação ou dos serviços necessários.

### Docker Compose
- `docker-compose.yml` ou equivalente para orquestrar a execução local.
- Frontend (Angular), backend (Java/Spring Boot) e banco (PostgreSQL) devem estar
  representados na orquestração, junto de outros serviços necessários.

### Configuração por variáveis de ambiente
- Configurações sensíveis ou dependentes de ambiente via variáveis de ambiente.
- O projeto deve conter um arquivo de exemplo, como `.env.example`, **sem expor secrets reais**.

### Execução padronizada
- O manual deve informar claramente o comando necessário para subir o ambiente local.
- Expectativa: fluxo simples como `docker compose up --build`, ou equivalente documentado.

### Banco de dados, migrations e seed
- A estratégia de criação da estrutura do PostgreSQL, migrations e carga inicial de dados deve
  estar documentada.
- Comandos adicionais após subir os containers, se houver, devem estar claros no manual.

---

## Entregas obrigatórias

1. **Código-fonte no GitHub** — repositório público ou compartilhado.
2. **Manual de execução do projeto** — como instalar, configurar e rodar localmente em ambiente
   dockerizado.
3. **Documentação semântica para desenvolvimento agentificável** — documento criado para
   orientar um agente de IA no entendimento do sistema, dos requisitos, das premissas, das
   regras de negócio e da evolução do projeto.
4. **Documentação de Quality Assurance para execução agentificável** — documento criado para
   orientar um agente de IA no entendimento da estratégia de qualidade, validação da entrega e
   criação ou execução dos testes.
5. **Documentação das execuções de testes feitas com apoio de IA** — registro das execuções
   reais dos testes: como foram executados, quais ferramentas/agentes de IA foram usados, quais
   outputs foram gerados, quais resultados foram obtidos, quais falhas foram identificadas e
   quais correções foram feitas a partir dessas validações.

## Uso de IA

Ferramentas como ChatGPT, Claude, GitHub Copilot, Cursor, Windsurf, Gemini ou qualquer outra são
permitidas.

> "O uso de IA deverá ser tratado como **parte do processo de engenharia**. Por isso, será
> importante demonstrar clareza sobre como a IA foi utilizada, quais decisões foram tomadas por
> você, quais premissas foram assumidas e como a entrega foi validada."

## Critérios de avaliação

- Qualidade funcional do sistema web entregue
- Organização e clareza do código
- Boas práticas de desenvolvimento
- Qualidade da interface e da experiência de uso
- Atendimento às telas mínimas esperadas
- Capacidade de estruturar uma entrega web funcional
- Adequação à stack definida e entrega dockerizada com facilidade de execução local
- Clareza das premissas assumidas
- Qualidade do manual de execução
- Qualidade da documentação criada para desenvolvimento com agentes de IA
- Qualidade da documentação de QA para agentes de IA
- Qualidade dos registros das execuções de testes
- Maturidade no uso de IA durante o desenvolvimento e validação
- Segurança mínima da aplicação
- Capacidade de explicar decisões técnicas e limitações da entrega

## Entrega final

Enviar:
- Link do repositório no GitHub
- Manual de execução
- Documentação semântica para desenvolvimento agentificável
- Documentação de Quality Assurance para execução agentificável
- Documentação das execuções de testes feitas com apoio de IA
- Observações finais, caso existam, sobre premissas, decisões técnicas, limitações ou melhorias
  futuras
