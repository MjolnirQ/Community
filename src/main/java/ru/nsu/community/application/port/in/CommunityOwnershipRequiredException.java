package ru.nsu.community.application.port.in;

public class CommunityOwnershipRequiredException extends RuntimeException {
    public CommunityOwnershipRequiredException(String message) {
        super(message);
    }
}
