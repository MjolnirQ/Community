package ru.nsu.community.adapter.out.Image;

public class InvalidPostImageException extends RuntimeException {
    public InvalidPostImageException(String message) {
        super(message);
    }

    public InvalidPostImageException(String message, Throwable cause) {
        super(message, cause);
    }
}
