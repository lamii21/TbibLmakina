package ma.emsi.tbiblmakina.equipment.document;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import ma.emsi.tbiblmakina.equipment.document.FileTypeDetector.FileType;
import org.junit.jupiter.api.Test;

/** EF-03 : le type d'un document est déterminé par son contenu, pas par son nom. */
class FileTypeDetectorTest {

    private static byte[] bytes(int... values) {
        byte[] b = new byte[values.length];
        for (int i = 0; i < values.length; i++) {
            b[i] = (byte) values[i];
        }
        return b;
    }

    @Test
    void recognizesAcceptedFormats() {
        assertThat(FileTypeDetector.detect("%PDF-1.7\n".getBytes(StandardCharsets.US_ASCII))).contains(FileType.PDF);
        assertThat(FileTypeDetector.detect(bytes(0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0))).contains(FileType.PNG);
        assertThat(FileTypeDetector.detect(bytes(0xFF, 0xD8, 0xFF, 0xE0))).contains(FileType.JPEG);
        assertThat(FileTypeDetector.detect("RIFF0000WEBPVP8 ".getBytes(StandardCharsets.US_ASCII)))
                .contains(FileType.WEBP);
    }

    @Test
    void rejectsExecutablesScriptsAndTruncatedFiles() {
        assertThat(FileTypeDetector.detect(bytes(0x4D, 0x5A, 0x90, 0x00))).isEmpty(); // MZ : exécutable Windows
        assertThat(FileTypeDetector.detect("<svg onload=alert(1)>".getBytes(StandardCharsets.UTF_8))).isEmpty();
        assertThat(FileTypeDetector.detect("%PD".getBytes(StandardCharsets.US_ASCII))).isEmpty();
        assertThat(FileTypeDetector.detect(new byte[0])).isEmpty();
    }

    @Test
    void fileNameIsSanitizedAndGetsTheRealExtension() {
        assertThat(EquipmentDocumentService.safeFileName("C:\\Users\\x\\notice presse.exe", FileType.PDF))
                .isEqualTo("notice presse.pdf");
        assertThat(EquipmentDocumentService.safeFileName("../../etc/passwd", FileType.PNG)).isEqualTo("passwd.png");
        assertThat(EquipmentDocumentService.safeFileName(null, FileType.JPEG)).isEqualTo("document.jpg");
        assertThat(EquipmentDocumentService.safeFileName(".pdf", FileType.PDF)).isEqualTo("document.pdf");
    }
}
