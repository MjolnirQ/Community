package ru.nsu.community.application.port.in;

public class PostCreationLimitExceededException extends RuntimeException {
    public PostCreationLimitExceededException() {
        super("A user can create at most 10 posts per hour");
    }
}
