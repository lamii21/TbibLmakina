package ma.emsi.tbiblmakina.equipment.document;

import java.util.Optional;

/**
 * Type réel d'un fichier d'après ses premiers octets (« nombres magiques ») : on ne se fie ni à
 * l'extension ni au Content-Type annoncé par le client. Seuls PDF, PNG, JPEG et WebP sont admis.
 */
public final class FileTypeDetector {

    public enum FileType {
        PDF("application/pdf", "pdf"),
        PNG("image/png", "png"),
        JPEG("image/jpeg", "jpg"),
        WEBP("image/webp", "webp");

        public final String contentType;
        public final String extension;

        FileType(String contentType, String extension) {
            this.contentType = contentType;
            this.extension = extension;
        }
    }

    private FileTypeDetector() {
    }

    public static Optional<FileType> detect(byte[] b) {
        if (startsWith(b, 0, 0x25, 0x50, 0x44, 0x46, 0x2D)) {                    // %PDF-
            return Optional.of(FileType.PDF);
        }
        if (startsWith(b, 0, 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)) {  // \x89PNG\r\n\x1a\n
            return Optional.of(FileType.PNG);
        }
        if (startsWith(b, 0, 0xFF, 0xD8, 0xFF)) {
            return Optional.of(FileType.JPEG);
        }
        if (startsWith(b, 0, 0x52, 0x49, 0x46, 0x46) && startsWith(b, 8, 0x57, 0x45, 0x42, 0x50)) { // RIFF....WEBP
            return Optional.of(FileType.WEBP);
        }
        return Optional.empty();
    }

    private static boolean startsWith(byte[] bytes, int offset, int... expected) {
        if (bytes == null || bytes.length < offset + expected.length) {
            return false;
        }
        for (int i = 0; i < expected.length; i++) {
            if ((bytes[offset + i] & 0xFF) != expected[i]) {
                return false;
            }
        }
        return true;
    }
}
