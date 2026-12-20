package ru.nsu.community.adapter.out.Image;

import org.springframework.stereotype.Component;
import ru.nsu.community.application.port.out.ImageValidationPort;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Iterator;
import java.util.Locale;

@Component
public class PostImageValidator implements ImageValidationPort {
    public static final int MAX_PIXELS = 16_000_000;
    private static final long MAX_SIZE_BYTES = 10L * 1024 * 1024;

    @Override
    public String validate(InputStream inputStream, long sizeBytes) throws IOException {
        if (sizeBytes == 0) {
            throw new InvalidPostImageException("Empty image is not allowed");
        }

        if (sizeBytes > MAX_SIZE_BYTES) {
            throw new InvalidPostImageException("Image exceeds the size limit");
        }

        try (ImageInputStream input = new MemoryCacheImageInputStream(inputStream)) {

            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);

            if (!readers.hasNext()) {
                throw new InvalidPostImageException("File is not a supported image");
            }

            ImageReader reader = readers.next();
            try {
                String format = reader.getFormatName().toLowerCase(Locale.ROOT);

                String contentType = switch (format) {
                    case "jpeg" -> "image/jpeg";
                    case "png" -> "image/png";
                    case "gif" -> "image/gif";
                    case "webp" -> "image/webp";
                    default -> throw new InvalidPostImageException("Image format is not allowed");
                };

                reader.setInput(input);

                int width = reader.getWidth(0);
                int height = reader.getHeight(0);

                if ((long) width * height > MAX_PIXELS) {
                    throw new InvalidPostImageException("Image exceeds the pixel limit");
                }

                if (reader.read(0) == null) {
                    throw new InvalidPostImageException("Image could not be decoded");
                }
                return contentType;
            } catch (IOException exception) {
                throw new InvalidPostImageException("Image could not be decoded", exception);
            } finally {
                reader.dispose();
            }
        }
    }
}
