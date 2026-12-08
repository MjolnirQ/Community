package ru.nsu.community.application.port.in;

public class CommentDeletionForbiddenException extends RuntimeException {
    public CommentDeletionForbiddenException(String message) {
        super(message);
    }
}
