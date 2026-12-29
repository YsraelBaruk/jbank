package com.buildrun.jbank.service;

import com.buildrun.jbank.controller.dto.TransferMoneyDto;
import com.buildrun.jbank.entities.Transfer;
import com.buildrun.jbank.entities.Wallet;
import com.buildrun.jbank.exception.ProblemTypes;
import com.buildrun.jbank.exception.TransferException;
import com.buildrun.jbank.exception.WalletNotFoundException;
import com.buildrun.jbank.repository.TransferRepository;
import com.buildrun.jbank.repository.WalletRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class TransferService {
    private final TransferRepository transferRepository;
    private final WalletRepository walletRepository;

    public TransferService(TransferRepository transferRepository,
                           WalletRepository walletRepository) {
        this.transferRepository = transferRepository;
        this.walletRepository = walletRepository;
    }

    @Transactional
    public void transferMoney(TransferMoneyDto dto) {
        var receiver = walletRepository.findById(dto.receiver())
                .orElseThrow(() -> new WalletNotFoundException("receiver does not exist"));
        var sender = walletRepository.findById(dto.sender())
                .orElseThrow(() -> new WalletNotFoundException("sender does not exist"));
        if (dto.sender().equals(dto.receiver())) {
            throw new TransferException(
                    "sender and receiver must be different", ProblemTypes.INVALID_TRANSFER);
        }
        if (sender.getBalance().compareTo(dto.value()) < 0) {
            throw new TransferException(
                    "insufficient balance. your current balance is less than the amount you are sending");
        }
        persistTransfer(dto, receiver, sender);
        updateWallets(dto, sender, receiver);
    }

    private void updateWallets(TransferMoneyDto dto, Wallet sender, Wallet receiver) {
        sender.setBalance(sender.getBalance().subtract(dto.value()));
        receiver.setBalance(receiver.getBalance().add(dto.value()));
        walletRepository.save(sender);
        walletRepository.save(receiver);
    }

    private void persistTransfer(TransferMoneyDto dto, Wallet receiver, Wallet sender) {
        var transfer = new Transfer();
        transfer.setReceiver(receiver);
        transfer.setSender(sender);
        transfer.setTransferValue(dto.value());
        transfer.setTransferDateTime(LocalDateTime.now());
        transferRepository.save(transfer);
    }
}
