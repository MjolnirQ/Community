package ru.nsu.community.adapter.in.web;

import lombok.RequiredArgsConstructor;
import ru.nsu.community.adapter.in.InvalidCursorException;
import ru.nsu.community.application.port.in.CommentCursor;
import ru.nsu.community.application.port.in.CommunityCursor;
import ru.nsu.community.application.port.in.Cursor;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.util.Base64;

public abstract class CursorCodec<T extends Cursor> {
    protected final ObjectMapper objectMapper;
    protected final Class<T> classType;

    public CursorCodec(Class<T> classType, ObjectMapper objectMapper) {
        this.classType = classType;
        this.objectMapper = objectMapper;
    }

    abstract public void validate(T cursor);

    public String encode(T cursor) {
        if (cursor == null) {
            return null;
        }

        try {
            byte[] json = objectMapper.writeValueAsBytes(cursor);
            return Base64.getUrlEncoder().withoutPadding().encodeToString(json);
        } catch (JacksonException e) {
            throw new IllegalStateException("Could not encode cursor", e);
        }
    }

    public final T decode(String cursor) {
        if (cursor == null) {
            return null;
        }

        try {
            byte[] json = Base64.getUrlDecoder().decode(cursor);
            T position = objectMapper.readValue(json, classType);

            if (position == null) {
                throw new InvalidCursorException("Cursor payload must not be null");
            }

            validate(position);

            return position;
        } catch (IllegalArgumentException | JacksonException e) {
            throw new InvalidCursorException(e.getMessage());
        }
    }
}
