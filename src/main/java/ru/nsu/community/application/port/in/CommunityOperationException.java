package ru.nsu.community.application.port.in;

public class CommunityOperationException extends RuntimeException {
    public CommunityOperationException(String message, Throwable cause) {
        super(message, cause);
    }
}
