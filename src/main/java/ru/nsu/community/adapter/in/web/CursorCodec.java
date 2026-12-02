package ru.nsu.community.adapter.in.web;

import ru.nsu.community.application.port.in.Cursor;

public interface CursorCodec<T extends Cursor> {
    String encode(T cursor);
    T decode(String cursor);
}
