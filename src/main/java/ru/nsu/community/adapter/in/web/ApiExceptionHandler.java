package ru.nsu.community.adapter.in.web;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.client.RestClientException;
import ru.nsu.community.adapter.in.InvalidCursorException;
import ru.nsu.community.adapter.in.web.dto.ApiErrorResponse;
import ru.nsu.community.application.port.in.CommunityCreationException;
import ru.nsu.community.application.port.in.CommunityNotFoundException;
import ru.nsu.community.application.port.in.CommunityOwnershipRequiredException;
import ru.nsu.community.application.port.in.MemberCantLeaveCommunityException;
import ru.nsu.community.application.port.in.MembershipNotFoundException;


@RestControllerAdvice
public class ApiExceptionHandler {
    @ExceptionHandler(RestClientException.class)
    public ResponseEntity<ApiErrorResponse> handleDependencyUnavailable(HttpServletRequest request) {
        return error(request, HttpStatus.SERVICE_UNAVAILABLE, "SERVICE_UNAVAILABLE",
                "A required service is unavailable");
    }

    @ExceptionHandler(CommunityOwnershipRequiredException.class)
    public ResponseEntity<ApiErrorResponse> handleOwnershipRequired(HttpServletRequest request) {
        return error(request, HttpStatus.FORBIDDEN, "FORBIDDEN", "Only the community owner can perform this action");
    }

    @ExceptionHandler(CommunityNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleCommunityNotFound(HttpServletRequest request) {
        return error(request, HttpStatus.NOT_FOUND, "COMMUNITY_NOT_FOUND", "Community not found");
    }

    @ExceptionHandler(MembershipNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleMembershipNotFound(HttpServletRequest request) {
        return error(request, HttpStatus.NOT_FOUND, "MEMBERSHIP_NOT_FOUND", "Membership not found");
    }

    @ExceptionHandler(MemberCantLeaveCommunityException.class)
    public ResponseEntity<ApiErrorResponse> handleOwnerCannotLeave(HttpServletRequest request) {
        return error(request, HttpStatus.FORBIDDEN, "FORBIDDEN", "The owner cannot leave the community");
    }

    @ExceptionHandler(CommunityCreationException.class)
    public ResponseEntity<ApiErrorResponse> handleCommunityCreation(CommunityCreationException exception, HttpServletRequest request) {
        return switch (exception.reason()) {
            case OWNER_LIMIT -> error(request, HttpStatus.TOO_MANY_REQUESTS, "COMMUNITY_OWNER_LIMIT",
                    "An owner can have at most 10 communities");
            case NAME_TAKEN -> error(request, HttpStatus.CONFLICT, "COMMUNITY_NAME_TAKEN",
                    "Community name is already taken");
        };
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleValidation(HttpServletRequest request) {
        return error(request, HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Request validation failed");
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ApiErrorResponse> handleMethodValidation(
            HandlerMethodValidationException exception, HttpServletRequest request
    ) {
        if (exception.isForReturnValue()) {
            return error(request, HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_SERVER_ERROR", "Response validation failed");
        }
        return handleValidation(request);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiErrorResponse> handleParameterTypeMismatch(HttpServletRequest request) {
        return handleValidation(request);
    }

    @ExceptionHandler(InvalidCursorException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidCursor(HttpServletRequest request) {
        return error(request, HttpStatus.BAD_REQUEST, "INVALID_CURSOR", "Invalid pagination cursor");
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> handleUnreadableBody(HttpServletRequest request) {
        return error(request, HttpStatus.BAD_REQUEST, "INVALID_REQUEST_BODY", "Request body is missing or invalid");
    }

    private ResponseEntity<ApiErrorResponse> error(
            HttpServletRequest request, HttpStatus status, String code, String message
    ) {
        return ResponseEntity.status(status)
                .body(ApiErrorResponse.of(code, message, RequestIdFilter.getRequestId(request)));
    }
}
