package ma.emsi.tbiblmakina.equipment.qr;

import com.google.zxing.common.BitMatrix;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.springframework.stereotype.Service;

/**
 * Planche A4 d'étiquettes QR (EF-04), gabarit Avery L7160 : 3 colonnes × 7 rangées de
 * 63,5 × 38,1 mm (21 par page). Chaque étiquette : QR à gauche, nom, code et emplacement à droite.
 * Aucun texte fixe (pas de traduction nécessaire) : uniquement des données de l'équipement.
 */
@Service
public class LabelSheetService {

    public static final int COLUMNS = 3;
    public static final int ROWS = 7;
    public static final int LABELS_PER_PAGE = COLUMNS * ROWS;

    private static final float MM = 72f / 25.4f;
    private static final float LABEL_WIDTH = 63.5f * MM;
    private static final float LABEL_HEIGHT = 38.1f * MM;
    private static final float TOP_MARGIN = 15.15f * MM;
    private static final float LEFT_MARGIN = 7.25f * MM;
    private static final float H_PITCH = 66.04f * MM;
    private static final float PADDING = 2.5f * MM;
    private static final float QR_SIZE = LABEL_HEIGHT - 2 * PADDING;

    private static final PDType1Font BOLD = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
    private static final PDType1Font REGULAR = new PDType1Font(Standard14Fonts.FontName.HELVETICA);

    private final QrCodeService qrCodeService;

    public LabelSheetService(QrCodeService qrCodeService) {
        this.qrCodeService = qrCodeService;
    }

    public record Label(String name, String code, String location, String qrContent) {
    }

    /**
     * @param startPosition position (1 à 21) de la première étiquette sur la première page, pour
     *                      réutiliser une planche entamée.
     */
    public byte[] render(List<Label> labels, int startPosition) {
        if (startPosition < 1 || startPosition > LABELS_PER_PAGE) {
            throw new IllegalArgumentException("startPosition must be between 1 and " + LABELS_PER_PAGE);
        }
        try (PDDocument document = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDPageContentStream content = null;
            int slot = startPosition - 1;
            try {
                for (Label label : labels) {
                    if (content == null || slot == LABELS_PER_PAGE) {
                        if (content != null) {
                            content.close();
                        }
                        PDPage page = new PDPage(PDRectangle.A4);
                        document.addPage(page);
                        content = new PDPageContentStream(document, page);
                        if (slot == LABELS_PER_PAGE) {
                            slot = 0;
                        }
                    }
                    drawLabel(content, label, slot % COLUMNS, slot / COLUMNS);
                    slot++;
                }
            } finally {
                if (content != null) {
                    content.close();
                }
            }
            document.save(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private void drawLabel(PDPageContentStream content, Label label, int column, int row) throws IOException {
        float x = LEFT_MARGIN + column * H_PITCH;
        float top = PDRectangle.A4.getHeight() - TOP_MARGIN - row * LABEL_HEIGHT;
        float y = top - LABEL_HEIGHT;

        drawQr(content, qrCodeService.matrix(label.qrContent()), x + PADDING, y + PADDING, QR_SIZE);

        float textX = x + PADDING + QR_SIZE + 2 * MM;
        float textWidth = x + LABEL_WIDTH - PADDING - textX;
        float cursor = top - PADDING - 9;
        for (String line : wrap(printable(label.name()), BOLD, 9, textWidth, 3)) {
            text(content, BOLD, 9, textX, cursor, line);
            cursor -= 11;
        }
        cursor -= 2;
        text(content, BOLD, 11, textX, cursor, fit(printable(label.code()), BOLD, 11, textWidth));
        if (label.location() != null) {
            for (String line : wrap(printable(label.location()), REGULAR, 7, textWidth, 2)) {
                cursor -= 10;
                text(content, REGULAR, 7, textX, cursor, line);
            }
        }
    }

    private static void drawQr(PDPageContentStream content, BitMatrix matrix, float x, float y, float size)
            throws IOException {
        float module = size / matrix.getWidth();
        // Une bande par suite de modules noirs, légèrement débordante vers le bas : sans ce
        // recouvrement, l'anticrénelage des visionneuses et imprimantes laisse des liserés blancs
        // entre les modules, ce qui gêne la lecture au téléphone.
        float overlap = module * 0.08f;
        content.setNonStrokingColor(0f, 0f, 0f);
        for (int row = 0; row < matrix.getHeight(); row++) {
            int col = 0;
            while (col < matrix.getWidth()) {
                if (!matrix.get(col, row)) {
                    col++;
                    continue;
                }
                int start = col;
                while (col < matrix.getWidth() && matrix.get(col, row)) {
                    col++;
                }
                float bottom = y + size - (row + 1) * module;
                content.addRect(x + start * module, bottom - overlap, (col - start) * module, module + overlap);
            }
        }
        content.fill();
    }

    private static void text(PDPageContentStream content, PDType1Font font, float size, float x, float y, String s)
            throws IOException {
        content.beginText();
        content.setFont(font, size);
        content.newLineAtOffset(x, y);
        content.showText(s);
        content.endText();
    }

    /** Découpe en lignes d'au plus {@code width} points ; la dernière ligne est tronquée avec « … ». */
    static List<String> wrap(String text, PDType1Font font, float size, float width, int maxLines) throws IOException {
        List<String> lines = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (String word : text.split("\\s+")) {
            String candidate = current.isEmpty() ? word : current + " " + word;
            if (width(candidate, font, size) <= width) {
                current = new StringBuilder(candidate);
            } else {
                if (!current.isEmpty()) {
                    lines.add(current.toString());
                }
                current = new StringBuilder(word);
            }
        }
        if (!current.isEmpty()) {
            lines.add(current.toString());
        }
        if (lines.size() > maxLines) {
            List<String> kept = new ArrayList<>(lines.subList(0, maxLines));
            kept.set(maxLines - 1, kept.get(maxLines - 1) + " " + String.join(" ", lines.subList(maxLines, lines.size())));
            lines = kept;
        }
        lines.replaceAll(line -> {
            try {
                return fit(line, font, size, width);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        });
        return lines;
    }

    static String fit(String text, PDType1Font font, float size, float width) throws IOException {
        if (width(text, font, size) <= width) {
            return text;
        }
        String ellipsis = "...";
        int end = text.length();
        while (end > 0 && width(text.substring(0, end) + ellipsis, font, size) > width) {
            end--;
        }
        return text.substring(0, end).stripTrailing() + ellipsis;
    }

    private static float width(String text, PDType1Font font, float size) throws IOException {
        return font.getStringWidth(text) / 1000f * size;
    }

    /**
     * Les polices standard PDF (WinAnsi) couvrent le français (é, è, à, ç...) mais pas l'arabe :
     * les autres caractères sont translittérés si possible, sinon remplacés par « ? ».
     */
    static String printable(String text) {
        if (text == null) {
            return "";
        }
        StringBuilder out = new StringBuilder();
        for (char c : text.replaceAll("\\s+", " ").trim().toCharArray()) {
            if (encodable(c)) {
                out.append(c);
            } else {
                String base = Normalizer.normalize(String.valueOf(c), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
                out.append(!base.isEmpty() && encodable(base.charAt(0)) ? base.charAt(0) : '?');
            }
        }
        return out.toString();
    }

    private static boolean encodable(char c) {
        try {
            REGULAR.encode(String.valueOf(c));
            return true;
        } catch (IllegalArgumentException | IOException e) {
            return false;
        }
    }
}
