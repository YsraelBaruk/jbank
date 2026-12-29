package com.buildrun.jbank.exception;

import org.jspecify.annotations.Nullable;

import java.net.URI;

public final class ProblemTypes {
    public static final URI INTERNAL_SERVER_ERROR = URI.create("urn:jbank:problem:internal-server-error");
    public static final URI WALLET_NOT_FOUND = URI.create("urn:jbank:problem:wallet-not-found");
    public static final URI WALLET_DATA_ALREADY_EXISTS = URI.create("urn:jbank:problem:wallet-data-already-exists");
    public static final URI WALLET_CANNOT_BE_DELETED = URI.create("urn:jbank:problem:wallet-cannot-be-deleted");
    public static final URI INSUFFICIENT_BALANCE = URI.create("urn:jbank:problem:insufficient-balance");
    public static final URI INVALID_TRANSFER = URI.create("urn:jbank:problem:invalid-transfer");
    public static final URI INVALID_REQUEST_PARAMETERS = URI.create("urn:jbank:problem:invalid-request-parameters");
    public static final URI MALFORMED_REQUEST_BODY = URI.create("urn:jbank:problem:malformed-request-body");
    public static final URI INVALID_PATH_PARAMETER = URI.create("urn:jbank:problem:invalid-path-parameter");
    public static final @Nullable URI INVALID_STATEMENT = URI.create("urn:jbank:problem:invalid-statement");

    private ProblemTypes() {
    }
}
