package ru.nsu.community.adapter.in.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import ru.nsu.community.adapter.in.web.cursor.CommentCursorCodec;
import ru.nsu.community.adapter.in.web.dto.CommentCreateRequest;
import ru.nsu.community.adapter.in.web.dto.CommentPageResponse;
import ru.nsu.community.adapter.in.web.dto.CommentResponse;
import ru.nsu.community.application.port.in.CommentPageResult;
import ru.nsu.community.application.service.CommentService;
import ru.nsu.community.domain.model.Comment;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class CommentController {
    private final CommentService commentService;
    private final CommentCursorCodec cursorCodec;

    @GetMapping("/posts/{id}/comments")
    public CommentPageResponse getComments(
            @PathVariable("id") UUID postId,
            @RequestParam(name = "limit", defaultValue = "20") @Min(1) @Max(20) int limit,
            @RequestParam(name = "cursor", required = false) String cursor
    ) {
        CommentPageResult result = commentService.getComments(postId, limit, cursorCodec.decode(cursor));
        return CommentPageResponse.from(result.items(),cursorCodec.encode(result.nextCursor()));
    }

    @DeleteMapping("/comments/{id}")
    public ResponseEntity<Void> deleteComment(
            @PathVariable("id") UUID commentId,
            @AuthenticationPrincipal UUID userId
    ) {
        commentService.deleteComment(commentId, userId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/posts/{id}/comments")
    public ResponseEntity<CommentResponse> createComment(
            @PathVariable("id") UUID postId,
            @AuthenticationPrincipal UUID authorId,
            @RequestBody @Valid CommentCreateRequest request
    ) {
        Comment comment = commentService.createComment(postId, authorId, request.text());
        URI location = URI.create("/api/v1/comments/" + comment.id());
        return ResponseEntity.created(location).body(CommentResponse.from(comment));
    }
}
