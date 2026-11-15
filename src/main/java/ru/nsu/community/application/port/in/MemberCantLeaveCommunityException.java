package ru.nsu.community.application.port.in;

public class MemberCantLeaveCommunityException extends RuntimeException {
    public MemberCantLeaveCommunityException(String message) {
        super(message);
    }
}
