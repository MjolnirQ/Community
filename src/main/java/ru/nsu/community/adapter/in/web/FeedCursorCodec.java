package ru.nsu.community.adapter.in.web;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import ru.nsu.community.adapter.in.InvalidCursorException;
import ru.nsu.community.application.port.in.FeedCursor;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.util.Base64;

@RequiredArgsConstructor
@Component
public class FeedCursorCodec implements CursorCodec<FeedCursor> {
    private final ObjectMapper objectMapper;

    @Override
    public String encode(FeedCursor cursor) {
        if (cursor == null) {
            return null;
        }

        try {
            byte[] json = objectMapper.writeValueAsBytes(cursor);
            return Base64.getUrlEncoder().withoutPadding().encodeToString(json);
        } catch (JacksonException e) {
            throw new IllegalStateException("Could not encode feed cursor", e);
        }
    }

    @Override
    public FeedCursor decode(String cursor) {
        if (cursor == null) {
            return null;
        }

        try {
            byte[] json = Base64.getUrlDecoder().decode(cursor);
            FeedCursor position = objectMapper.readValue(json, FeedCursor.class);

            if (position == null
                    || position.afterCreatedAt() == null
                    || position.snapshotTime() == null
                    || position.afterId() == null) {
                throw new InvalidCursorException();
            }

            return position;
        } catch (IllegalArgumentException | JacksonException e) {
            throw new InvalidCursorException(e.getMessage());
        }
    }
}
