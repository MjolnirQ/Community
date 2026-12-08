package ru.nsu.community.application.port.in;

public class CommentCreationLimitExceededException extends RuntimeException {
    public CommentCreationLimitExceededException() {
        super("A user can create at most one comment every 10 seconds");
    }
}
