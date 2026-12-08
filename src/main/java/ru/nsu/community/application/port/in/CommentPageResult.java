package ru.nsu.community.application.port.in;

import ru.nsu.community.domain.model.Comment;
import java.util.List;

public record CommentPageResult(List<Comment> items, CommentCursor nextCursor) {}
