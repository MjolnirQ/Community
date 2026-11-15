package ru.nsu.community.application.port.in;

public class CommunityCreationException extends RuntimeException {
    public enum Reason {
        OWNER_LIMIT,
        NAME_TAKEN
    }

    private final Reason reason;

    public CommunityCreationException(Reason reason) {
        super(reason.name());
        this.reason = reason;
    }

    public Reason reason() {
        return reason;
    }
}
