package ru.nsu.community.application.port.in;

public class PostCreationException extends RuntimeException {
    public enum Reason {
        POSTING_FORBIDDEN,
        TEXT_TOO_LONG,
        EMPTY_CONTENT,
        INVALID_CATALOG_OBJECT_ID,
        CATALOG_OBJECT_UNAVAILABLE,
        IDEMPOTENCY_CONFLICT
    }

    private final Reason reason;

    public PostCreationException(Reason reason) {
        super(reason.name());
        this.reason = reason;
    }

    public Reason reason() {
        return reason;
    }
}
