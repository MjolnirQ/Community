package ru.nsu.community.adapter.in.web.cursor;

import org.springframework.stereotype.Component;
import ru.nsu.community.adapter.in.InvalidCursorException;
import ru.nsu.community.application.port.in.CommentCursor;
import tools.jackson.databind.ObjectMapper;

@Component
public class CommentCursorCodec extends CursorCodec<CommentCursor> {
    public CommentCursorCodec(ObjectMapper objectMapper) {
        super(CommentCursor.class, objectMapper);
    }

    @Override
    public void validate(CommentCursor cursor) {
        if (cursor == null
                || cursor.afterCreatedAt() == null
                || cursor.afterId() == null
        ) {
            throw new InvalidCursorException("Invalid comment cursor");
        }
    }
}
