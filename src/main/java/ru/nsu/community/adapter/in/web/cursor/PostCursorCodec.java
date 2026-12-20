package ru.nsu.community.adapter.in.web.cursor;

import org.springframework.stereotype.Component;
import ru.nsu.community.adapter.in.InvalidCursorException;
import ru.nsu.community.application.port.in.PostCursor;
import tools.jackson.databind.ObjectMapper;

@Component
public class PostCursorCodec extends CursorCodec<PostCursor> {
    public PostCursorCodec(ObjectMapper objectMapper) {
        super(PostCursor.class, objectMapper);
    }

    @Override
    public void validate(PostCursor cursor) {
        if (cursor.afterId() == null
                || cursor.afterCreatedAt() == null
                || cursor.snapshotTime() == null
        ) {
            throw new InvalidCursorException("Invalid post cursor");
        }
    }
}
