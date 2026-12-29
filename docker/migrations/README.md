# Migrations

## 01_rename_tb_wallers_to_tb_wallets.sql

Bancos criados antes da renomeação da tabela `tb_wallers` para `tb_wallets` precisam aplicar esta migration **antes de subir a nova versão da aplicação** — senão o Hibernate cria uma tabela `tb_wallets` vazia e as FKs de `tb_deposit`/`tb_transfers` continuam apontando para `tb_wallers`:

```bash
docker compose -f docker/docker-compose.yml exec -T mysql \
  mysql -ujbank -psecret jbankdb < docker/migrations/01_rename_tb_wallers_to_tb_wallets.sql
```
