package ru.nsu.community.adapter.in.web;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import ru.nsu.community.adapter.in.InvalidCursorException;
import ru.nsu.community.application.port.in.CommunityCursor;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import java.util.Base64;

@Component
@RequiredArgsConstructor
public class CommunityCursorCodec implements CursorCodec<CommunityCursor>{
    private final ObjectMapper objectMapper;

    public String encode(CommunityCursor cursor) {
        if (cursor == null) {
            return null;
        }

        try {
            byte[] json = objectMapper.writeValueAsBytes(cursor);
            return Base64.getUrlEncoder().withoutPadding().encodeToString(json);
        } catch (JacksonException e) {
            throw new IllegalStateException("Could not encode community cursor", e);
        }
    }

    public CommunityCursor decode(String cursor) {
        if (cursor == null) {
            return null;
        }

        try {
            byte[] json = Base64.getUrlDecoder().decode(cursor);
            CommunityCursor position = objectMapper.readValue(json, CommunityCursor.class);

            if (position == null || position.matchRank() == null
                    || position.matchRank() < 0 || position.matchRank() > 2
                    || position.nameKey() == null || position.id() == null) {
                throw new InvalidCursorException();
            }

            return position;
        } catch (IllegalArgumentException | JacksonException e) {
            throw new InvalidCursorException(e.getMessage());
        }
    }
}
