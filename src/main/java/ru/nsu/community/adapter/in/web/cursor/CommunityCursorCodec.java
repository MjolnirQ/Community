package ru.nsu.community.adapter.in.web.cursor;

import org.springframework.stereotype.Component;
import ru.nsu.community.adapter.in.InvalidCursorException;
import ru.nsu.community.application.port.in.CommunityCursor;
import tools.jackson.databind.ObjectMapper;

@Component
public class CommunityCursorCodec extends CursorCodec<CommunityCursor> {
    public CommunityCursorCodec(ObjectMapper objectMapper) {
        super(CommunityCursor.class, objectMapper);
    }

    @Override
    public void validate(CommunityCursor cursor) {
        if (cursor.afterId() == null
                || cursor.matchRank() == null
                || cursor.matchRank() < 0 || cursor.matchRank() > 2
                || cursor.nameKey() == null
        ) {
            throw new InvalidCursorException("Invalid community cursor");
        }
    }
}
