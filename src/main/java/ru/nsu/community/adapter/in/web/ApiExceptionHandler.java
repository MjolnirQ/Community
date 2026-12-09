package ru.nsu.community.adapter.in.web;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.transaction.TransactionException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import ru.nsu.community.adapter.out.Image.InvalidPostImageException;
import ru.nsu.community.adapter.in.InvalidCursorException;
import ru.nsu.community.adapter.in.web.dto.ApiErrorResponse;
import ru.nsu.community.adapter.out.s3.ImageStorageException;
import ru.nsu.community.application.port.in.*;
import ru.nsu.community.adapter.out.user.UserNotFoundException;


@Slf4j
@RestControllerAdvice
public class ApiExceptionHandler {
    @ExceptionHandler(CommunityQueryTooShortException.class)
    public ResponseEntity<ApiErrorResponse> handleCommunityQueryTooShort(HttpServletRequest request) {
        return error(request, HttpStatus.BAD_REQUEST, "QUERY_TOO_SHORT",
                "Community search query must contain at least 2 characters");
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiErrorResponse> handleUploadSizeExceeded(HttpServletRequest request) {
        return error(request, HttpStatus.CONTENT_TOO_LARGE, "PAYLOAD_TOO_LARGE",
                "Multipart file or request exceeds the size limit");
    }

    @ExceptionHandler(InvalidPostImageException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidPostImage(
            InvalidPostImageException exception, HttpServletRequest request
    ) {
        return error(request, HttpStatus.BAD_REQUEST, "INVALID_POST_IMAGE", exception.getMessage());
    }

    @ExceptionHandler(CommunityOperationException.class)
    public ResponseEntity<ApiErrorResponse> handleCommunityOperation(HttpServletRequest request) {
        return error(request, HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_SERVER_ERROR",
                "An internal server error occurred");
    }

    @ExceptionHandler(ImageStorageException.class)
    public ResponseEntity<ApiErrorResponse> handleImageStorage(
            ImageStorageException exception, HttpServletRequest request
    ) {
        log.error("Image storage operation failed; request_id={}", RequestIdFilter.getRequestId(request), exception);
        return error(request, HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_SERVER_ERROR",
                "Failed to store post image");
    }

    @ExceptionHandler({UserCommunitiesAccessDeniedException.class, UserNotFoundException.class})
    public ResponseEntity<ApiErrorResponse> handleUserCommunitiesNotFound(HttpServletRequest request) {
        return error(request, HttpStatus.NOT_FOUND, "NOT_FOUND", "User communities are not available");
    }

    @ExceptionHandler(PostCreationException.class)
    public ResponseEntity<ApiErrorResponse> handlePostCreation(
            PostCreationException exception, HttpServletRequest request
    ) {
        return switch (exception.reason()) {
            case POSTING_FORBIDDEN -> error(request, HttpStatus.FORBIDDEN, "FORBIDDEN",
                    "Membership and permission to publish are required");
            case TEXT_TOO_LONG -> error(request, HttpStatus.BAD_REQUEST, "POST_TEXT_TOO_LONG",
                    "Post text must not exceed 10000 characters");
            case EMPTY_CONTENT -> error(request, HttpStatus.BAD_REQUEST, "POST_CONTENT_REQUIRED",
                    "A post requires nonblank text or an image");
            case INVALID_CATALOG_OBJECT_ID -> error(request, HttpStatus.BAD_REQUEST, "INVALID_CATALOG_OBJECT_ID",
                    "Catalog object ID must be a positive integer");
            case CATALOG_OBJECT_UNAVAILABLE -> error(request, HttpStatus.BAD_REQUEST, "CATALOG_OBJECT_UNAVAILABLE",
                    "Catalog object does not exist or is not published");
            case IDEMPOTENCY_CONFLICT -> error(request, HttpStatus.CONFLICT, "IDEMPOTENCY_CONFLICT",
                    "Idempotency key was already used with a different request");
        };
    }

    @ExceptionHandler(CommentCreationLimitExceededException.class)
    public ResponseEntity<ApiErrorResponse> handleCommentCreationLimit(HttpServletRequest request) {
        return error(request, HttpStatus.TOO_MANY_REQUESTS, "COMMENT_CREATION_LIMIT_EXCEEDED",
                "A user can create at most one comment every 10 seconds");
    }

    @ExceptionHandler(PostCreationLimitExceededException.class)
    public ResponseEntity<ApiErrorResponse> handlePostCreationLimit(HttpServletRequest request) {
        return error(request, HttpStatus.TOO_MANY_REQUESTS, "POST_CREATION_LIMIT_EXCEEDED",
                "A user can create at most 10 posts per hour");
    }

    @ExceptionHandler(RestClientException.class)
    public ResponseEntity<ApiErrorResponse> handleDependencyUnavailable(HttpServletRequest request) {
        return error(request, HttpStatus.SERVICE_UNAVAILABLE, "SERVICE_UNAVAILABLE",
                "A required service is unavailable");
    }

    @ExceptionHandler(CommentNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleCommentNotFound(HttpServletRequest request) {
        return error(request, HttpStatus.NOT_FOUND, "COMMENT_NOT_FOUND", "Comment not found");
    }

    @ExceptionHandler(CommentDeletionForbiddenException.class)
    public ResponseEntity<ApiErrorResponse> handleCommentDeletionForbidden(HttpServletRequest request) {
        return error(request, HttpStatus.FORBIDDEN, "FORBIDDEN",
                "Only the comment author or community owner can delete the comment");
    }

    @ExceptionHandler(PostDeletionForbiddenException.class)
    public ResponseEntity<ApiErrorResponse> handlePostDeletionForbidden(HttpServletRequest request) {
        return error(request, HttpStatus.FORBIDDEN, "FORBIDDEN",
                "Only the post author or community owner can delete the post");
    }

    @ExceptionHandler(CommunityOwnershipRequiredException.class)
    public ResponseEntity<ApiErrorResponse> handleOwnershipRequired(HttpServletRequest request) {
        return error(request, HttpStatus.FORBIDDEN, "FORBIDDEN", "Only the community owner can perform this action");
    }

    @ExceptionHandler(CommunityNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleCommunityNotFound(HttpServletRequest request) {
        return error(request, HttpStatus.NOT_FOUND, "COMMUNITY_NOT_FOUND", "Community not found");
    }

    @ExceptionHandler(PostNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handlePostNotFound(HttpServletRequest request) {
        return error(request, HttpStatus.NOT_FOUND, "POST_NOT_FOUND", "Post not found");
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

    @ExceptionHandler(MissingRequestHeaderException.class)
    public ResponseEntity<ApiErrorResponse> handleMissingRequestHeader(HttpServletRequest request) {
        return error(request, HttpStatus.BAD_REQUEST, "INVALID_REQUEST_HEADER",
                "A required request header is missing");
    }

    @ExceptionHandler({DataAccessException.class, TransactionException.class})
    public ResponseEntity<ApiErrorResponse> handleDatabaseFailure(
            Exception exception, HttpServletRequest request
    ) {
        log.error("Database operation failed; request_id={}", RequestIdFilter.getRequestId(request), exception);
        return error(request, HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_SERVER_ERROR",
                "An internal server error occurred");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleUnexpectedException(
            Exception exception, HttpServletRequest request
    ) {
        if (exception instanceof ErrorResponse errorResponse) {
            HttpStatus status = HttpStatus.valueOf(errorResponse.getStatusCode().value());
            if (!status.is5xxServerError()) {
                return ResponseEntity.status(status)
                        .headers(errorResponse.getHeaders())
                        .body(ApiErrorResponse.of(status.name(), "Request could not be processed",
                                RequestIdFilter.getRequestId(request)));
            }
        }

        log.error("Request failed; request_id={}", RequestIdFilter.getRequestId(request), exception);
        return error(request, HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_SERVER_ERROR",
                "An internal server error occurred");
    }

    private ResponseEntity<ApiErrorResponse> error(
            HttpServletRequest request, HttpStatus status, String code, String message
    ) {
        return ResponseEntity.status(status)
                .body(ApiErrorResponse.of(code, message, RequestIdFilter.getRequestId(request)));
    }
}
