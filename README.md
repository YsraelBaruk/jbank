# JBank API

![Java](https://img.shields.io/badge/Java_25-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot_4.2.1-6DB33F?style=for-the-badge&logo=springboot&logoColor=white)
![Spring Data JPA](https://img.shields.io/badge/Spring_Data_JPA-6DB33F?style=for-the-badge&logo=spring&logoColor=white)
![MySQL](https://img.shields.io/badge/MySQL-4479A1?style=for-the-badge&logo=mysql&logoColor=white)
![Maven](https://img.shields.io/badge/Maven-C71A36?style=for-the-badge&logo=apachemaven&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-2496ED?style=for-the-badge&logo=docker&logoColor=white)

API REST para gerenciamento de carteiras digitais: permite cadastrar e excluir carteiras, realizar depósitos e transferências entre carteiras e consultar o extrato paginado de cada uma com depósitos e transferências unificados.

Documentação interativa da API: abra [`docs.html`](docs.html) no navegador.

## Sobre o projeto

O JBank API é uma aplicação back-end desenvolvida em Spring Boot que simula operações essenciais de uma conta digital. Os recursos são expostos por endpoints REST e persistidos em um banco de dados relacional MySQL.

O projeto foi estruturado em camadas (controller, service, repository e entities), com validação de entrada via Bean Validation, tratamento global de exceções no formato **Problem Details (RFC 9457)** com tipos de erro em URN, filtro para captura do IP do cliente, auditoria das requisições e controle de concorrência nas carteiras com `@Version`.

## Funcionalidades

- [x] Cadastro de carteira com validação de CPF, e-mail e nome
- [x] Exclusão de carteira (somente com saldo zero)
- [x] Depósito por carteira com valor mínimo de R$ 10,00
- [x] Transferência entre carteiras com validação de saldo
- [x] Registro de IP nas operações de depósito
- [x] Consulta de extrato paginado com transferências e depósitos
- [x] Tratamento global de erros no formato Problem Details (RFC 9457)
- [x] Auditoria de requisições (método, URL, status e IP)

## Tecnologias utilizadas

- **Java 25:** linguagem principal da aplicação.
- **Spring Boot 4.2.1:** framework para desenvolvimento da API REST.
- **Spring Web MVC:** exposição dos endpoints HTTP.
- **Spring Data JPA / Hibernate:** camada de persistência e acesso aos dados.
- **Bean Validation (Hibernate Validator):** validação dos DTOs de entrada.
- **Jackson 3:** serialização/desserialização de JSON.
- **MySQL:** banco de dados relacional.
- **Maven:** gerenciamento de dependências e build (Maven Wrapper incluído).
- **Docker / Docker Compose:** provisionamento local do banco de dados.

## Modelagem das entidades

### Wallet

Representa uma carteira digital cadastrada no sistema.

| Campo | Tipo | Obrigatório | Descrição |
|-------|------|-------------|-----------|
| walletId | UUID | Sim | Identificador único da carteira |
| name | String | Sim | Nome do titular |
| cpf | String | Sim | CPF do titular (único) |
| email | String | Sim | E-mail do titular (único) |
| balance | BigDecimal | Sim | Saldo atual da carteira (inicia em 0) |
| version | Long | Sim | Versão para controle de concorrência otimista |

### Deposit

Representa um depósito realizado em uma carteira.

| Campo | Tipo | Obrigatório | Descrição |
|-------|------|-------------|-----------|
| depositId | UUID | Sim | Identificador único do depósito |
| wallet | Wallet | Sim | Carteira que recebeu o depósito |
| depositValue | BigDecimal | Sim | Valor depositado (mínimo 10.00) |
| localDateTime | LocalDateTime | Sim | Data e hora do depósito |
| ipAddress | String | Não | IP do cliente que realizou o depósito |

### Transfer

Representa uma transferência entre duas carteiras.

| Campo | Tipo | Obrigatório | Descrição |
|-------|------|-------------|-----------|
| transferId | UUID | Sim | Identificador único da transferência |
| sender | Wallet | Sim | Carteira de origem |
| receiver | Wallet | Sim | Carteira de destino |
| transferValue | BigDecimal | Sim | Valor transferido (mínimo 0.01) |
| transferDateTime | LocalDateTime | Sim | Data e hora da transferência |

### Relacionamentos

- `Wallet` possui relação One-to-Many com `Deposit`.
- `Wallet` possui relação One-to-Many com `Transfer` como origem (`sender`).
- `Wallet` possui relação One-to-Many com `Transfer` como destino (`receiver`).
- Cada `Deposit` pertence a uma única `Wallet`.
- Cada `Transfer` pertence a uma `Wallet` de origem e uma `Wallet` de destino.

### Diagrama de entidades

```mermaid
erDiagram
    WALLET ||--o{ DEPOSIT : recebe
    WALLET ||--o{ TRANSFER : envia
    WALLET ||--o{ TRANSFER : recebe

    WALLET {
        uuid wallet_id PK
        string name
        string cpf
        string email
        decimal balance
        long version
    }

    DEPOSIT {
        uuid deposit_id PK
        uuid wallet_id FK
        decimal deposit_value
        datetime local_date_time
        string ip_address
    }

    TRANSFER {
        uuid transfer_id PK
        uuid wallet_sender_id FK
        uuid wallet_receiver_id FK
        decimal transfer_value
        datetime transfer_date_time
    }
```

Tabelas no banco: `tb_wallets`, `tb_deposit` e `tb_transfers`.

Bancos criados antes da renomeação de `tb_wallers` para `tb_wallets` precisam aplicar a migration [`docker/migrations/01_rename_tb_wallers_to_tb_wallets.sql`](docker/migrations/01_rename_tb_wallers_to_tb_wallets.sql) **antes de subir a nova versão da aplicação** (senão o Hibernate cria uma tabela `tb_wallets` vazia e as FKs de `tb_deposit`/`tb_transfers` continuam apontando para `tb_wallers`):

```bash
docker compose -f docker/docker-compose.yml exec -T mysql \
  mysql -ujbank -psecret jbankdb < docker/migrations/01_rename_tb_wallers_to_tb_wallets.sql
```

## Endpoints

### Wallets

| Método | Endpoint | Descrição | Sucesso |
|--------|----------|-----------|---------|
| POST | `/wallets` | Cadastrar carteira | 201 Created |
| DELETE | `/wallets/{walletId}` | Excluir carteira | 204 No Content |
| POST | `/wallets/{walletId}/deposits` | Depositar em uma carteira | 200 OK |
| GET | `/wallets/{walletId}/statements` | Consultar extrato paginado | 200 OK |

### Transfers

| Método | Endpoint | Descrição | Sucesso |
|--------|----------|-----------|---------|
| POST | `/transfers` | Transferir entre carteiras | 200 OK |

### Cadastrar carteira

`POST /wallets`

**Request Body:**

```json
{
  "name": "Maria Silva",
  "cpf": "52998224725",
  "email": "maria@example.com"
}
```

**Response — 201 Created:** sem corpo, com header `Location: /wallets/{walletId}`.

### Excluir carteira

`DELETE /wallets/{walletId}`

**Response — 204 No Content:** carteira excluída.

**Response — 422 Unprocessable Content:** carteira possui saldo diferente de zero.

### Depositar

`POST /wallets/{walletId}/deposits`

**Request Body:**

```json
{
  "value": 100.00
}
```

**Response — 200 OK:** sem corpo.

### Transferir

`POST /transfers`

**Request Body:**

```json
{
  "sender": "ada03500-5d02-4e79-8f97-7c0125491d61",
  "value": 50.00,
  "receiver": "cc90d27e-c5eb-4efe-89ca-11cf242b124f"
}
```

**Response — 200 OK:** sem corpo.

### Consultar extrato

`GET /wallets/{walletId}/statements?page=0&pageSize=10`

Query params:

| Parâmetro | Padrão | Descrição |
|-----------|--------|-----------|
| page | 0 | Número da página (base 0); valores negativos são ajustados para 0 |
| pageSize | 10 | Quantidade de itens por página; valores acima de 100 são ajustados silenciosamente para 100 e abaixo de 1 para 1 |

**Response — 200 OK:**

```json
{
  "wallet": {
    "walletId": "ada03500-5d02-4e79-8f97-7c0125491d61",
    "cpf": "52998224725",
    "name": "Maria Silva",
    "email": "maria@example.com",
    "balance": 100.00
  },
  "statement": [
    {
      "statementId": "6f1c2f1e-8a0b-4d4e-9f0a-2b7c9d1e3f45",
      "type": "deposit",
      "literal": "money deposit",
      "value": 100.00,
      "dateTime": "2026-01-01T10:00:00",
      "operation": "CREDIT"
    },
    {
      "statementId": "8b2d3c4e-5f60-4a71-8b92-0c1d2e3f4a5b",
      "type": "transfer",
      "literal": "money received from cc90d27e-c5eb-4efe-89ca-11cf242b124f",
      "value": 50.00,
      "dateTime": "2026-01-01T11:00:00",
      "operation": "CREDIT"
    },
    {
      "statementId": "9c3e4d5f-6071-4b82-9ca3-1d2e3f4a5b6c",
      "type": "transfer",
      "literal": "money sent to ada03500-5d02-4e79-8f97-7c0125491d61",
      "value": 30.00,
      "dateTime": "2026-01-01T12:00:00",
      "operation": "DEBIT"
    }
  ],
  "pagination": {
    "page": 0,
    "pageSize": 10,
    "totalElements": 1,
    "totalPages": 1
  }
}
```

### Códigos HTTP

| Código | Significado |
|--------|-------------|
| 200 | Requisição realizada com sucesso |
| 201 | Recurso criado |
| 204 | Operação concluída sem conteúdo |
| 400 | Requisição inválida (validação, JSON malformado ou UUID inválido) |
| 404 | Carteira não encontrada (depósito, extrato, exclusão ou `sender`/`receiver` inexistentes) |
| 422 | Regra de negócio violada (saldo insuficiente, transferência para a própria carteira, carteira com saldo ao excluir, dados duplicados) |
| 500 | Erro interno do servidor |

### Formato de erro

Os erros seguem o padrão **Problem Details (RFC 9457)**. O campo `type` usa URNs próprias da aplicação:

| `type` | Status | Quando ocorre |
|--------|--------|---------------|
| `urn:jbank:problem:invalid-request-parameters` | 400 | Campos inválidos no body (`@Valid`) |
| `urn:jbank:problem:malformed-request-body` | 400 | JSON inválido ou tipo incompatível (ex.: UUID malformado) |
| `urn:jbank:problem:invalid-path-parameter` | 400 | Path variable inválida (ex.: `walletId` não é UUID) |
| `urn:jbank:problem:wallet-not-found` | 404 | Carteira inexistente |
| `urn:jbank:problem:wallet-data-already-exists` | 422 | CPF ou e-mail já cadastrado |
| `urn:jbank:problem:wallet-cannot-be-deleted` | 422 | Tentativa de excluir carteira com saldo |
| `urn:jbank:problem:insufficient-balance` | 422 | Saldo insuficiente na transferência |
| `urn:jbank:problem:invalid-transfer` | 422 | Transferência da carteira para ela mesma |
| `urn:jbank:problem:invalid-statement` | 500 | Tipo de operação inesperado no extrato |
| `urn:jbank:problem:internal-server-error` | 500 | Erro interno genérico |

Exemplo:

```json
{
  "type": "urn:jbank:problem:wallet-not-found",
  "title": "Wallet not found",
  "status": 404,
  "detail": "there is no wallet with this id"
}
```

Erros de validação incluem a propriedade `invalid-params`:

```json
{
  "type": "urn:jbank:problem:invalid-request-parameters",
  "title": "Invalid request parameters",
  "status": 400,
  "detail": "There is invalid fields on the request",
  "invalid-params": [
    {
      "field": "value",
      "reason": "must be greater than or equal to 10.00"
    }
  ]
}
```

## Pré-requisitos

Antes de iniciar, certifique-se de possuir:

- Java 25
- Git
- Docker e Docker Compose (para subir o MySQL) **ou** um MySQL local

## Como executar o projeto

### 1. Clonar o repositório

```bash
git clone https://github.com/seu-usuario/jbank.git
```

### 2. Acessar o diretório

```bash
cd jbank
```

### 3. Subir banco de dados e aplicação

```bash
docker compose -f docker/docker-compose.yml up -d --build
```

O Compose sobe o MySQL na porta `3306` (banco `jbankdb`, usuário `jbank`) e a aplicação na porta `8080`, com build da imagem `jbank-api` feita a partir do `Dockerfile` na raiz do projeto. A aplicação só inicia depois que o MySQL fica saudável.

Se preferir rodar localmente, suba apenas o MySQL com `docker compose -f docker/docker-compose.yml up -d mysql` e ajuste as credenciais em `src/main/resources/application.properties`:

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/jbankdb
spring.datasource.username=jbank
spring.datasource.password=SUA_SENHA
```

O Hibernate está configurado com `ddl-auto=update`, criando/atualizando as tabelas automaticamente na inicialização.

### 4. Executar a aplicação localmente (opcional)

Se optou por rodar a aplicação fora do Docker:

```bash
./mvnw spring-boot:run
```

A aplicação estará disponível em:

```text
http://localhost:8080
```

## Banco de dados e código

| `SELECT * FROM tb_deposits` | `SELECT * FROM tb_transfers` |
|---|---|
| ![Depósitos](media/screenshot-01.png) | ![Transferências](media/screenshot-02.png) |

| `SELECT * FROM tb_wallets` | `WalletService.java` |
|---|---|
| ![Carteiras](media/screenshot-03.png) | ![WalletService](media/screenshot-04.png) |

## Apresentação

<div style="padding:56.25% 0 0 0;position:relative;"><iframe src="https://player.vimeo.com/video/1258456932?autopause=0&amp;player_id=0&amp;app_id=58479&amp;autoplay=1&amp;muted=1&amp;loop=1" frameborder="0" allow="autoplay; fullscreen; picture-in-picture; clipboard-write; encrypted-media; web-share" referrerpolicy="strict-origin-when-cross-origin" style="position:absolute;top:0;left:0;width:100%;height:100%;" title="004-jbank"></iframe></div><script src="https://player.vimeo.com/api/player.js"></script>

Vídeo demonstrando as requisições da API (criar carteira, depositar, transferir e consultar extrato) no Vimeo: [004-jbank](https://player.vimeo.com/video/1258456932).

## Como testar as requisições

### Documentação interativa (Bruno)

Abra o arquivo [`docs.html`](docs.html) no navegador para visualizar a coleção de requisições da API (criar carteira, depositar, transferir, consultar extrato e excluir carteira) com exemplos prontos.

### Utilizando Postman

1. Abra o Postman e crie uma nova requisição.
2. Selecione o método `POST` e informe a URL `http://localhost:8080/wallets`.
3. Acesse `Body` → `raw` → `JSON` e envie:

```json
{
  "name": "Maria Silva",
  "cpf": "52998224725",
  "email": "maria@example.com"
}
```

4. Clique em `Send`. O resultado esperado é `201 Created`, com o header `Location` contendo o `walletId` da carteira criada.

5. Use o `walletId` retornado nas demais requisições (depósito, extrato e exclusão).

### Utilizando cURL

**Criar carteira:**

```bash
curl -i -X POST http://localhost:8080/wallets \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Maria Silva",
    "cpf": "52998224725",
    "email": "maria@example.com"
  }'
```

**Depositar:**

```bash
curl -X POST http://localhost:8080/wallets/WALLET_ID/deposits \
  -H "Content-Type: application/json" \
  -d '{"value": 100.00}'
```

**Transferir:**

```bash
curl -X POST http://localhost:8080/transfers \
  -H "Content-Type: application/json" \
  -d '{
    "sender": "WALLET_ORIGEM_ID",
    "value": 50.00,
    "receiver": "WALLET_DESTINO_ID"
  }'
```

**Consultar extrato:**

```bash
curl "http://localhost:8080/wallets/WALLET_ID/statements?page=0&pageSize=10"
```

**Excluir carteira:**

```bash
curl -X DELETE http://localhost:8080/wallets/WALLET_ID
```

## Estrutura do projeto

```text
src/
├── main/
│   ├── java/
│   │   └── com/buildrun/jbank/
│   │       ├── controller/
│   │       │   └── dto/
│   │       ├── entities/
│   │       ├── exception/
│   │       │   └── dto/
│   │       ├── filter/
│   │       ├── interceptors/
│   │       ├── repository/
│   │       │   └── dto/
│   │       ├── service/
│   │       └── JbankApplication.java
│   └── resources/
│       └── application.properties
└── test/
    └── java/com/buildrun/jbank/JbankApplicationTests.java

docker/
└── docker-compose.yml

pom.xml
README.md
docs.html
```

| Camada | Responsabilidade |
|--------|------------------|
| Controller | Recebimento das requisições HTTP e devolução das respostas |
| Service | Regras de negócio (depósito, transferência, extratos) |
| Repository | Acesso aos dados, incluindo a query nativa do extrato |
| Entities | Representação das tabelas e relacionamentos JPA |
| DTO | Transferência de dados de entrada e saída da API |
| Exception | Exceções de domínio e tratamento global de erros (Problem Details) |
| Filter / Interceptors | Captura do IP do cliente e auditoria das requisições |

## Decisões arquiteturais

### Arquitetura em camadas

Foi adotada uma arquitetura em camadas para separar responsabilidades entre controller, service, repository e entities, facilitando manutenção, testes e evolução do sistema.

### MySQL e query nativa para o extrato

O MySQL foi escolhido por já estar provisionado via Docker Compose no projeto. O extrato é montado com uma query nativa que faz `UNION ALL` entre `tb_transfers` e `tb_deposit`, ordenado por data de forma paginada.

## Roadmap

- Documentação interativa com Swagger/OpenAPI
- Testes automatizados de integração dos endpoints
- Autenticação e autorização de usuários

> Desenvolvido como projeto de estudo e portfólio.
