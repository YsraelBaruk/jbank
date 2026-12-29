package com.buildrun.jbank.service;

import com.buildrun.jbank.controller.dto.*;
import com.buildrun.jbank.entities.Deposit;
import com.buildrun.jbank.entities.Wallet;
import com.buildrun.jbank.exception.DeleteWalletException;
import com.buildrun.jbank.exception.StatementException;
import com.buildrun.jbank.exception.WalletDataAlreadyExistsException;
import com.buildrun.jbank.exception.WalletNotFoundException;
import com.buildrun.jbank.repository.DepositRepository;
import com.buildrun.jbank.repository.WalletRepository;
import com.buildrun.jbank.repository.dto.StatementView;
import jakarta.transaction.Transactional;
import org.hibernate.query.SortDirection;
import org.jspecify.annotations.NonNull;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Service
public class WalletService {
    private final WalletRepository walletRepository;
    private final DepositRepository depositRepository;

    public WalletService(WalletRepository walletRepository, DepositRepository depositRepository) {
        this.walletRepository = walletRepository;
        this.depositRepository = depositRepository;
    }

    public Wallet createWallet(CreateWalletDto dto) {
        var walletDb = walletRepository.findByCpfOrEmail(dto.cpf(), dto.email());
        if (walletDb.isPresent()) {
            throw new WalletDataAlreadyExistsException("cpf or email already exists");
        }
        var wallet = new Wallet();
        wallet.setBalance(BigDecimal.ZERO);
        wallet.setName(dto.name());
        wallet.setCpf(dto.cpf());
        wallet.setEmail(dto.email());
        try {
            return walletRepository.save(wallet);
        } catch (DataIntegrityViolationException e) {
            throw new WalletDataAlreadyExistsException("cpf or email already exists");
        }
    }

    public void deleteWallet(UUID walletId) {
        var wallet = walletRepository.findById(walletId)
                .orElseThrow(() -> new WalletNotFoundException("there is no wallet with this id"));
        if (wallet.getBalance().compareTo(BigDecimal.ZERO) != 0) {
            throw new DeleteWalletException(
                    "the balance is not zero. The current amount is more than 0");
        }
        walletRepository.deleteById(walletId);
    }

    @Transactional
    public void depositMoney(UUID walletId, DepositMoneyDto dto, String ipAddress) {
        var wallet =  walletRepository.findById(walletId)
                .orElseThrow(() -> new WalletNotFoundException("there is no wallet with this id"));
        var deposit = new Deposit();
        deposit.setWallet(wallet);
        deposit.setDepositValue(dto.value());
        deposit.setLocalDateTime(LocalDateTime.now());
        deposit.setIpAddress(ipAddress);
        depositRepository.save(deposit);
        wallet.setBalance(wallet.getBalance().add(dto.value()));
        walletRepository.save(wallet);
    }

    public StatementDto getStatements(UUID walletId, Integer page, Integer pageSize) {
        var wallet = walletRepository.findById(walletId)
                .orElseThrow(() -> new WalletNotFoundException("there is no wallet with this id"));
        var pageRequest = PageRequest.of(
                Math.max(page, 0),
                Math.min(Math.max(pageSize, 1), 100),
                Sort.Direction.DESC,
                "statement_date_time");
        var statements = walletRepository.findStatements(walletId.toString(), pageRequest)
                .map(view -> mapToDto(walletId, view));
        return new StatementDto(
                new WalletDto(wallet.getWalletId(), wallet.getCpf(), wallet.getName(), wallet.getEmail(), wallet.getBalance()),
                statements.getContent(),
                new PaginationDto(statements.getNumber(), statements.getSize(), statements.getTotalElements(), statements.getTotalPages())
        );
    }

    private StatementItemDto mapToDto(UUID walletId, StatementView view) {
        if (view.getType().equalsIgnoreCase("deposit")) {
            return mapToDeposit(view);
        }
        if (view.getType().equalsIgnoreCase("transfer")
            && view.getWalletSender().equalsIgnoreCase(walletId.toString())) {
            return mapWhenTransferSent(walletId, view);
        }
        if (view.getType().equalsIgnoreCase("transfer")
                && view.getWalletReceiver().equalsIgnoreCase(walletId.toString())) {
            return mapWhenTransferReceived(walletId, view);
        }
        throw new StatementException("invalid type "+ view.getType());
    }

    private StatementItemDto mapWhenTransferReceived(UUID walletId, StatementView view) {
        return new StatementItemDto(
                view.getStatementId(),
                view.getType(),
                "money received from " + view.getWalletSender(),
                view.getStatementValue(),
                view.getStatementDateTime(),
                StatementOperation.CREDIT
        );
    }

    private StatementItemDto mapWhenTransferSent(UUID walletId, StatementView view) {
        return new StatementItemDto(
                view.getStatementId(),
                view.getType(),
                "money sent to " + view.getWalletReceiver(),
                view.getStatementValue(),
                view.getStatementDateTime(),
                StatementOperation.DEBIT
        );
    }

    private StatementItemDto mapToDeposit(StatementView view) {
        return new StatementItemDto(
                view.getStatementId(),
                view.getType(),
                "money deposit",
                view.getStatementValue(),
                view.getStatementDateTime(),
                StatementOperation.CREDIT
        );
    }
}
