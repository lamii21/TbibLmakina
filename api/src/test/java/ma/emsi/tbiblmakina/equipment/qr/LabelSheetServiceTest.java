package ma.emsi.tbiblmakina.equipment.qr;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.google.zxing.BinaryBitmap;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.Result;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.multi.qrcode.QRCodeMultiReader;
import com.google.zxing.qrcode.QRCodeReader;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;
import javax.imageio.ImageIO;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;

/** EF-04 : QR codes lisibles et planche A4 Avery L7160 (3 × 7 = 21 étiquettes). */
class LabelSheetServiceTest {

    private final QrCodeService qr = new QrCodeService(new PortalProperties("http://192.168.1.25:3000"));
    private final LabelSheetService sheets = new LabelSheetService(qr);

    private static List<LabelSheetService.Label> labels(int count) {
        return IntStream.rangeClosed(1, count)
                .mapToObj(i -> new LabelSheetService.Label("Presse hydraulique " + i, "PRS-%02d".formatted(i),
                        "CAS / Ligne emboutissage 1", "http://192.168.1.25:3000/q/token" + i))
                .toList();
    }

    private static String decode(BufferedImage image, boolean multiple) throws Exception {
        int[] pixels = image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth());
        BinaryBitmap bitmap = new BinaryBitmap(new HybridBinarizer(
                new RGBLuminanceSource(image.getWidth(), image.getHeight(), pixels)));
        if (!multiple) {
            return new QRCodeReader().decode(bitmap).getText();
        }
        Result[] results = new QRCodeMultiReader().decodeMultiple(bitmap);
        return String.join("\n", Arrays.stream(results).map(Result::getText).sorted().toList());
    }

    @Test
    void qrUrlPointsToTheOperatorPortal() {
        assertThat(qr.urlFor("abc")).isEqualTo("http://192.168.1.25:3000/q/abc");
    }

    @Test
    void pngQrCodeDecodesToItsContent() throws Exception {
        byte[] png = qr.png("http://192.168.1.25:3000/q/Xy_12", 320);

        BufferedImage image = ImageIO.read(new ByteArrayInputStream(png));
        assertThat(decode(image, false)).isEqualTo("http://192.168.1.25:3000/q/Xy_12");
    }

    @Test
    void twentyTwoLabelsNeedTwoA4Pages() throws Exception {
        byte[] pdf = sheets.render(labels(22), 1);

        try (PDDocument document = Loader.loadPDF(pdf)) {
            assertThat(document.getNumberOfPages()).isEqualTo(2);
            assertThat(document.getPage(0).getMediaBox().getWidth()).isEqualTo(PDRectangle.A4.getWidth());
            String firstPage = text(document, 1);
            assertThat(firstPage).contains("PRS-01", "PRS-21").doesNotContain("PRS-22");
            assertThat(text(document, 2)).contains("PRS-22");
        }
    }

    @Test
    void startPositionReusesAPartiallyUsedSheet() throws Exception {
        try (PDDocument document = Loader.loadPDF(sheets.render(labels(2), 21))) {
            assertThat(document.getNumberOfPages()).isEqualTo(2);
        }
        try (PDDocument document = Loader.loadPDF(sheets.render(labels(1), 21))) {
            assertThat(document.getNumberOfPages()).isEqualTo(1);
        }
        assertThatThrownBy(() -> sheets.render(labels(1), 22)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void printedQrCodesAreReadableOnTheRenderedSheet() throws Exception {
        try (PDDocument document = Loader.loadPDF(sheets.render(labels(5), 1))) {
            BufferedImage page = new PDFRenderer(document).renderImageWithDPI(0, DPI);
            // Étiquettes 1 à 3 (rangée 1) et 5 (rangée 2, colonne 2), découpées selon le gabarit L7160.
            assertThat(decode(label(page, 0, 0), false)).isEqualTo("http://192.168.1.25:3000/q/token1");
            assertThat(decode(label(page, 1, 0), false)).isEqualTo("http://192.168.1.25:3000/q/token2");
            assertThat(decode(label(page, 2, 0), false)).isEqualTo("http://192.168.1.25:3000/q/token3");
            assertThat(decode(label(page, 1, 1), false)).isEqualTo("http://192.168.1.25:3000/q/token5");
        }
    }

    @Test
    void theEquipmentCodeIsNeverTruncatedAndLongWordsBreakAtHyphens() throws Exception {
        String longCode = "ATELIER-NORD-LIGNE-3-PRESSE-0012"; // 32 caractères : taille maximale d'un code
        byte[] pdf = sheets.render(List.of(
                new LabelSheetService.Label("Dérouleur-redresseur de bobines", "CAS-ALM-01", "CAS / Ligne presses",
                        "http://192.168.1.25:3000/q/a"),
                new LabelSheetService.Label("Presse", longCode, null, "http://192.168.1.25:3000/q/b")), 1);

        try (PDDocument document = Loader.loadPDF(pdf)) {
            String text = text(document, 1);
            assertThat(text).contains("CAS-ALM-01").doesNotContain("CAS-ALM-...");
            // Un code trop long pour une ligne passe sur deux lignes, sans perdre de caractère.
            assertThat(text.replaceAll("\\R", "")).contains(longCode);
            assertThat(text.replaceAll("\\R", " ")).contains("redresseur de bobines");
            assertThat(text).contains("Dérouleur-" + System.lineSeparator() + "redresseur");
        }
    }

    @Test
    void accentsAreKeptAndUnsupportedCharactersReplaced() {
        assertThat(LabelSheetService.printable("Compresseur à vis — Él")).isEqualTo("Compresseur à vis — Él");
        assertThat(LabelSheetService.printable("مضخة P1")).isEqualTo("???? P1");
        assertThat(LabelSheetService.printable("Ligne\n  2")).isEqualTo("Ligne 2");
    }

    private static final int DPI = 200;

    /** Zone d'une étiquette sur la page rendue (marges et pas du gabarit Avery L7160). */
    private static BufferedImage label(BufferedImage page, int column, int row) {
        double px = DPI / 25.4;
        int x = (int) Math.round((7.25 + column * 66.04) * px);
        int y = (int) Math.round((15.15 + row * 38.1) * px);
        return page.getSubimage(x, y, (int) Math.round(63.5 * px), (int) Math.round(38.1 * px));
    }

    private static String text(PDDocument document, int page) throws Exception {
        PDFTextStripper stripper = new PDFTextStripper();
        stripper.setStartPage(page);
        stripper.setEndPage(page);
        return stripper.getText(document);
    }
}
