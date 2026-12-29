package com.buildrun.jbank.exception;

import com.buildrun.jbank.JbankApplication;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

public class TransferException extends JBankException {
    private final String detail;

    public TransferException(String detail) {
        super(detail);
        this.detail = detail;
    }

    @Override
    public ProblemDetail toProblemDetail() {
        var pd = ProblemDetail.forStatus(HttpStatus.UNPROCESSABLE_CONTENT);
        pd.setType(ProblemTypes.INSUFFICIENT_BALANCE);
        pd.setTitle("Transfer not allowed.");
        pd.setDetail(detail);
        return pd;
    }
}
