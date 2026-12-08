package ru.nsu.community.application.port.in;

public class PostDeletionForbiddenException extends RuntimeException {
    public PostDeletionForbiddenException(String message) {
        super(message);
    }
}
