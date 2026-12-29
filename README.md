# JBank API

![Java](https://img.shields.io/badge/Java_25-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot_4.2.1-6DB33F?style=for-the-badge&logo=springboot&logoColor=white)
![Spring Data JPA](https://img.shields.io/badge/Spring_Data_JPA-6DB33F?style=for-the-badge&logo=spring&logoColor=white)
![MySQL](https://img.shields.io/badge/MySQL-4479A1?style=for-the-badge&logo=mysql&logoColor=white)
![Maven](https://img.shields.io/badge/Maven-C71A36?style=for-the-badge&logo=apachemaven&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-2496ED?style=for-the-badge&logo=docker&logoColor=white)

## Apresentação

API REST para gerenciamento de carteiras digitais: cadastro e exclusão de carteiras, depósitos, transferências entre carteiras e extrato paginado unificando depósitos e transferências. Back-end em Spring Boot com persistência em MySQL, desenvolvido com foco nas decisões técnicas que vão além de um CRUD convencional.

Documentação interativa da API (coleção Bruno com exemplos prontos): abra [`docs.html`](docs.html) no navegador.

### Vídeo demonstrativo

https://github.com/user-attachments/assets/2a380ea4-0ba7-42e8-8952-d89511cdaff4

### Imagens do projeto

| `SELECT * FROM tb_deposits` | `SELECT * FROM tb_transfers` |
|---|---|
| ![Depósitos](media/screenshot-01.png) | ![Transferências](media/screenshot-02.png) |

| `SELECT * FROM tb_wallets` | `WalletService.java` |
|---|---|
| ![Carteiras](media/screenshot-03.png) | ![WalletService](media/screenshot-04.png) |

## Sumário

- [Funcionalidades](#funcionalidades)
- [Tecnologias](#tecnologias)
- [Arquitetura e decisões técnicas](#arquitetura-e-decisões-técnicas)
- [Modelo de dados](#modelo-de-dados)
- [Endpoints](#endpoints)
- [Como executar](#como-executar)
- [Como testar](#como-testar)

## Funcionalidades

- [x] Cadastro de carteira com validação de CPF, e-mail e nome (únicos)
- [x] Exclusão de carteira (somente com saldo zero)
- [x] Depósito com valor mínimo de R$ 10,00 e registro do IP do cliente
- [x] Transferência entre carteiras com validação de saldo e da carteira de destino
- [x] Extrato paginado por data, unificando depósitos e transferências com CREDIT/DEBIT
- [x] Tratamento global de erros no formato Problem Details (RFC 9457)
- [x] Auditoria de requisições (método, URL, status e IP)

## Tecnologias

- **Java 25** e **Spring Boot 4.2.1** — API REST via Spring Web MVC
- **Spring Data JPA / Hibernate** — persistência e acesso aos dados
- **MySQL** — banco de dados relacional, provisionado via **Docker Compose**
- **Maven** — build e dependências (wrapper incluído)
- **Bean Validation** e **Jackson 3** — validação dos DTOs e serialização JSON

## Arquitetura e decisões técnicas

O projeto é organizado em camadas (controller, service, repository, entities), com DTOs isolando a entrada/saída da API e exceções de domínio tratadas globalmente.

Além da estrutura em camadas, três decisões sustentam o comportamento da aplicação:

- **Controle de concorrência otimista** — a entidade `Wallet` usa `@Version`: transferências simultâneas sobre a mesma carteira falham com `ObjectOptimisticLockingFailureException` em vez de corromper o saldo, sem bloquear o banco.
- **Erros padronizados em Problem Details (RFC 9457)** — um handler global traduz exceções de domínio e validação em respostas consistentes, com `type` em URN próprio (ex.: `urn:jbank:problem:insufficient-balance` → `422`) e `invalid-params` detalhando campos inválidos:

  ```json
  {
    "type": "urn:jbank:problem:insufficient-balance",
    "title": "Insufficient balance",
    "status": 422,
    "detail": "there is no enough balance to complete the transfer"
  }
  ```

- **Extrato com query SQL nativa** — o extrato faz `UNION ALL` entre `tb_deposit` e `tb_transfers` em uma única consulta paginada e ordenada por data, em vez de carregar as coleções da JPA e mesclar em memória.

## Modelo de dados

```mermaid
erDiagram
    WALLET ||--o{ DEPOSIT : recebe
    WALLET ||--o{ TRANSFER : envia
    WALLET ||--o{ TRANSFER : recebe

    WALLET {
        uuid wallet_id PK
        string name
        string cpf UK
        string email UK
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

## Endpoints

| Método | Endpoint | Descrição | Sucesso |
|--------|----------|-----------|---------|
| POST | `/wallets` | Cadastrar carteira | 201 Created |
| DELETE | `/wallets/{walletId}` | Excluir carteira (saldo zero) | 204 No Content |
| POST | `/wallets/{walletId}/deposits` | Depositar | 200 OK |
| POST | `/transfers` | Transferir entre carteiras | 200 OK |
| GET | `/wallets/{walletId}/statements?page=0&pageSize=10` | Extrato paginado | 200 OK |

Exemplos de payload e de resposta do extrato estão em [`docs.html`](docs.html).

## Como executar

Pré-requisitos: Java 25, Git e Docker (ou um MySQL local).

```bash
# 1. Clonar e entrar no diretório
git clone https://github.com/seu-usuario/jbank.git
cd jbank

# 2. Subir banco e aplicação (build da imagem a partir do Dockerfile)
docker compose -f docker/docker-compose.yml up -d --build
```

A aplicação fica disponível em `http://localhost:8080`. O Compose sobe o MySQL na porta `3306` (banco `jbankdb`) e a aplicação só inicia depois que o banco fica saudável.

Para rodar fora do Docker: `docker compose -f docker/docker-compose.yml up -d mysql` e `./mvnw spring-boot:run`, ajustando as credenciais em `src/main/resources/application.properties`. O Hibernate está com `ddl-auto=update`, criando as tabelas na inicialização.

> Bancos criados antes da renomeação de `tb_wallers` para `tb_wallets`: veja [`docker/migrations/`](docker/migrations/).

## Como testar

Use a coleção Bruno em [`docs.html`](docs.html), o Postman ou cURL:

```bash
# Criar carteira (201 Created, walletId no header Location)
curl -i -X POST http://localhost:8080/wallets \
  -H "Content-Type: application/json" \
  -d '{"name": "Maria Silva", "cpf": "52998224725", "email": "maria@example.com"}'

# Depositar
curl -X POST http://localhost:8080/wallets/WALLET_ID/deposits \
  -H "Content-Type: application/json" -d '{"value": 100.00}'

# Transferir entre carteiras
curl -X POST http://localhost:8080/transfers \
  -H "Content-Type: application/json" \
  -d '{"sender": "WALLET_ORIGEM_ID", "value": 50.00, "receiver": "WALLET_DESTINO_ID"}'

# Consultar extrato paginado
curl "http://localhost:8080/wallets/WALLET_ID/statements?page=0&pageSize=10"
```
