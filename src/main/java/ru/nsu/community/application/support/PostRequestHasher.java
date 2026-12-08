package ru.nsu.community.application.support;

import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;
import ru.nsu.community.application.port.in.CommunityOperationException;

import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.security.DigestOutputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.UUID;

@Component
public class PostRequestHasher {
    public String calculate(
            UUID communityId,
            String text,
            String catalogObjectId,
            MultipartFile image
    ) {
        MessageDigest digest;
        try {
            digest = MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException exception) {
            throw new CommunityOperationException("Failed to initialize request hashing", exception);
        }

        try (var output = new DataOutputStream(
                new DigestOutputStream(OutputStream.nullOutputStream(), digest)
        )) {
            writeHashField(output, communityId.toString());
            writeHashField(output, text);
            writeHashField(output, catalogObjectId);

            boolean hasImage = image != null && !image.isEmpty();
            output.writeBoolean(hasImage);

            if (hasImage) {
                output.writeLong(image.getSize());

                try (InputStream input = image.getInputStream()) {
                    input.transferTo(output);
                }
            }
        } catch (IOException exception) {
            throw new CommunityOperationException("Failed to calculate request hash", exception);
        }

        return HexFormat.of().formatHex(digest.digest());
    }

    private void writeHashField(DataOutputStream output, String value)
            throws IOException {
        if (value == null) {
            output.writeInt(-1);
            return;
        }

        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        output.writeInt(bytes.length);
        output.write(bytes);
    }
}
