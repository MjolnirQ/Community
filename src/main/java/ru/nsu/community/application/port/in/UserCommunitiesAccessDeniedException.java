package ru.nsu.community.application.port.in;

public class UserCommunitiesAccessDeniedException extends RuntimeException {
    public UserCommunitiesAccessDeniedException(String message) {
        super(message);
    }
}
