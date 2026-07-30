package com.ikal.ops.file.validation;

import com.ikal.ops.common.exception.UploadException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import org.springframework.stereotype.Component;

/** Validates file magic bytes independently of client filename and Content-Type headers. */
@Component
public class FileSignatureValidator {
    private static final byte[] PNG = bytes(0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a);
    private static final byte[] JPEG = bytes(0xff, 0xd8, 0xff);
    private static final byte[] PDF = bytes(0x25, 0x50, 0x44, 0x46, 0x2d);
    private static final byte[] OLE = bytes(0xd0, 0xcf, 0x11, 0xe0, 0xa1, 0xb1, 0x1a, 0xe1);
    private static final Set<String> ZIP_OFFICE_TYPES = Set.of(
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    public void validate(byte[] content, String contentType) {
        if (content == null || content.length == 0 || contentType == null) {
            throw UploadException.signatureMismatch();
        }
        if (looksExecutable(content)) {
            throw UploadException.signatureMismatch();
        }
        boolean valid = switch (contentType) {
            case "image/png" -> startsWith(content, PNG);
            case "image/jpeg" -> startsWith(content, JPEG);
            case "image/gif" -> startsWithAscii(content, "GIF87a")
                    || startsWithAscii(content, "GIF89a");
            case "image/webp" -> content.length >= 12
                    && startsWithAscii(content, "RIFF")
                    && asciiAt(content, 8, "WEBP");
            case "application/pdf" -> startsWith(content, PDF);
            case "application/msword", "application/vnd.ms-excel" -> startsWith(content, OLE);
            case "text/plain", "text/csv", "application/csv" -> isSafeUtf8Text(content);
            default -> ZIP_OFFICE_TYPES.contains(contentType)
                    && (startsWith(content, bytes(0x50, 0x4b, 0x03, 0x04))
                    || startsWith(content, bytes(0x50, 0x4b, 0x05, 0x06)));
        };
        if (!valid) {
            throw UploadException.signatureMismatch();
        }
    }

    private static boolean looksExecutable(byte[] content) {
        return startsWith(content, bytes(0x4d, 0x5a))
                || startsWith(content, bytes(0x7f, 0x45, 0x4c, 0x46))
                || startsWith(content, bytes(0xca, 0xfe, 0xba, 0xbe))
                || startsWith(content, bytes(0x64, 0x65, 0x78, 0x0a))
                || startsWith(content, bytes(0xfe, 0xed, 0xfa, 0xce))
                || startsWith(content, bytes(0xfe, 0xed, 0xfa, 0xcf))
                || startsWith(content, bytes(0xce, 0xfa, 0xed, 0xfe))
                || startsWith(content, bytes(0xcf, 0xfa, 0xed, 0xfe))
                || startsWithAscii(content, "#!")
                || (startsWith(content, bytes(0xef, 0xbb, 0xbf))
                && asciiAt(content, 3, "#!"));
    }

    private static boolean isSafeUtf8Text(byte[] content) {
        try {
            String decoded = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(content))
                    .toString();
            return !decoded.isBlank() && decoded.chars()
                    .noneMatch(character -> character == 0
                            || (Character.isISOControl(character)
                            && character != '\r' && character != '\n' && character != '\t'));
        } catch (CharacterCodingException exception) {
            return false;
        }
    }

    private static boolean startsWithAscii(byte[] content, String signature) {
        return asciiAt(content, 0, signature);
    }

    private static boolean asciiAt(byte[] content, int offset, String signature) {
        return startsWith(content, offset, signature.getBytes(StandardCharsets.US_ASCII));
    }

    private static boolean startsWith(byte[] content, byte[] signature) {
        return startsWith(content, 0, signature);
    }

    private static boolean startsWith(byte[] content, int offset, byte[] signature) {
        if (content.length - offset < signature.length) {
            return false;
        }
        for (int index = 0; index < signature.length; index++) {
            if (content[offset + index] != signature[index]) {
                return false;
            }
        }
        return true;
    }

    private static byte[] bytes(int... values) {
        byte[] result = new byte[values.length];
        for (int index = 0; index < values.length; index++) {
            result[index] = (byte) values[index];
        }
        return result;
    }
}
