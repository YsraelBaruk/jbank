package com.buildrun.jbank.repository;

import com.buildrun.jbank.entities.Wallet;
import com.buildrun.jbank.repository.dto.StatementView;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

public interface WalletRepository extends JpaRepository<Wallet, UUID> {
    //tb_deposit.local_date_time as statement_date_time
    String SQL_STATEMENT = """
            SELECT
                BIN_TO_UUID(tb_transfers.transfer_id) as statement_id,
                "transfer" as type,
                tb_transfers.transfer_value as statement_value,
                BIN_TO_UUID(tb_transfers.wallet_receiver_id) as wallet_receiver,
                BIN_TO_UUID(tb_transfers.wallet_sender_id) as wallet_sender,
                tb_transfers.transfer_date_time as statement_date_time
            FROM tb_transfers
            WHERE tb_transfers.wallet_receiver_id = UUID_TO_BIN(?1) OR tb_transfers.wallet_sender_id = UUID_TO_BIN(?1)
            UNION ALL
                SELECT
                    BIN_TO_UUID(tb_deposits.deposit_id) as statement_id,
                    "deposit" as type,
                    tb_deposits.deposit_value as statement_value,
                    BIN_TO_UUID(tb_deposits.wallet_id) as wallet_receiver,
                    "" as wallet_sender,
                    tb_deposits.local_date_time as statement_date_time
                FROM tb_deposits
                WHERE tb_deposits.wallet_id = UUID_TO_BIN(?1)
            """;

    String SQL_COUNT_STATEMENT = """
            SELECT COUNT(*) FROM
            (
            """+ SQL_STATEMENT +"""
            ) AS total
            """;

    Optional<Wallet> findByCpfOrEmail(String cpf,
                                      String email);

    @Query(value = SQL_STATEMENT,
           countQuery = SQL_COUNT_STATEMENT,
           nativeQuery = true)
    Page<StatementView> findStatements(String walletId,
                                       PageRequest pageRequest);
}
