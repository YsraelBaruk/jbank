package com.buildrun.jbank.exception;

import org.springframework.http.ProblemDetail;

public class WalletDataAlreadyExistsException extends JBankException{
    private final String detail;

    public WalletDataAlreadyExistsException(String detail) {
        super(detail);
        this.detail = detail;
    }

    @Override
    public ProblemDetail toProblemDetail() {
        var pd = ProblemDetail.forStatus(422);
        pd.setType(ProblemTypes.WALLET_DATA_ALREADY_EXISTS);
        pd.setTitle("Wallet Data already exists");
        pd.setDetail(detail);
        return pd;
    }
}
