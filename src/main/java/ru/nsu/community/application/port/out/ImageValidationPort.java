package ru.nsu.community.application.port.out;

import java.io.IOException;
import java.io.InputStream;

public interface ImageValidationPort {
    String validate(InputStream input, long sizeBytes) throws IOException;
}
