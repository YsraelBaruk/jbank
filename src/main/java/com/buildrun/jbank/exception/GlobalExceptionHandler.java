package com.buildrun.jbank.exception;

import com.buildrun.jbank.exception.dto.InvalidParamDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnexpected(Exception e) {
        if (e instanceof ErrorResponse er) {
            return er.getBody();
        }
        logger.error("Unexpected error", e);
        var pd = ProblemDetail.forStatus(HttpStatus.INTERNAL_SERVER_ERROR);
        pd.setType(ProblemTypes.INTERNAL_SERVER_ERROR);
        pd.setTitle("JBank Internal Server Error");
        pd.setDetail("Contact JBank support");
        return pd;
    }

    @ExceptionHandler(JBankException.class)
    public ProblemDetail handle(JBankException e) {
        return e.toProblemDetail();
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleMethodArgumentNotValidException(MethodArgumentNotValidException e) {
        var invalidParams = e.getFieldErrors()
                .stream()
                .map(fe -> new InvalidParamDto(fe.getField(), fe.getDefaultMessage()))
                .toList();
        var pd = ProblemDetail.forStatus(400);
        pd.setType(ProblemTypes.INVALID_REQUEST_PARAMETERS);
        pd.setTitle("Invalid request parameters");
        pd.setDetail("There is invalid fields on the request");
        pd.setProperty("invalid-params", invalidParams);
        return pd;
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail handleHttpMessageNotReadable(HttpMessageNotReadableException e) {
        var invalidParams = new ArrayList<InvalidParamDto>();
        if (e.getCause() instanceof tools.jackson.databind.exc.InvalidFormatException ife) {
            var field = ife.getPath().stream()
                    .map(ref -> ref.getPropertyName())
                    .filter(Objects::nonNull)
                    .collect(Collectors.joining("."));
            invalidParams.add(new InvalidParamDto(field, "must be a valid " + ife.getTargetType().getSimpleName()));
        }
        var pd = ProblemDetail.forStatus(400);
        pd.setType(ProblemTypes.MALFORMED_REQUEST_BODY);
        pd.setTitle("Invalid request parameters");
        pd.setDetail("There is invalid fields on the request");
        pd.setProperty("invalid-params", invalidParams);
        return pd;
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ProblemDetail handleTypeMismatch(MethodArgumentTypeMismatchException e) {
        var pd = ProblemDetail.forStatus(400);
        pd.setType(ProblemTypes.INVALID_PATH_PARAMETER);
        pd.setTitle("Invalid request parameters");
        pd.setDetail("There is invalid fields on the request");
        pd.setProperty("invalid-params",
                List.of(new InvalidParamDto(e.getName(), "must be a valid " + e.getRequiredType().getSimpleName())));
        return pd;
    }
}
