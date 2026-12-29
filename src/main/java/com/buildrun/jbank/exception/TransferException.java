package com.buildrun.jbank.exception;

import com.buildrun.jbank.JbankApplication;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

import java.net.URI;

public class TransferException extends JBankException {
    private final String detail;
    private final URI type;

    public TransferException(String detail) {
        this(detail, ProblemTypes.INSUFFICIENT_BALANCE);
    }

    public TransferException(String detail, URI type) {
        super(detail);
        this.detail = detail;
        this.type = type;
    }

    @Override
    public ProblemDetail toProblemDetail() {
        var pd = ProblemDetail.forStatus(HttpStatus.UNPROCESSABLE_CONTENT);
        pd.setType(type);
        pd.setTitle("Transfer not allowed.");
        pd.setDetail(detail);
        return pd;
    }
}
