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
    /** 29 mm : modules d'environ 1 mm, lisibles à 30-40 cm, en laissant la place au code en clair. */
    private static final float QR_SIZE = 29f * MM;
    private static final float CODE_MAX_FONT = 11;
    private static final float CODE_MIN_FONT = 6;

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

        drawQr(content, qrCodeService.matrix(label.qrContent()), x + PADDING, y + (LABEL_HEIGHT - QR_SIZE) / 2, QR_SIZE);

        float textX = x + PADDING + QR_SIZE + 2 * MM;
        float textWidth = x + LABEL_WIDTH - PADDING - textX;
        float cursor = top - PADDING - 9;
        for (String line : wrap(printable(label.name()), BOLD, 8, textWidth, 3)) {
            text(content, BOLD, 8, textX, cursor, line);
            cursor -= 9.5f;
        }
        // Le code est l'identifiant lu par l'opérateur : jamais tronqué, la police rétrécit.
        String code = printable(label.code());
        float codeSize = codeFontSize(code, textWidth);
        cursor -= codeSize - 7;
        for (String line : splitToWidth(code, BOLD, codeSize, textWidth)) {
            text(content, BOLD, codeSize, textX, cursor, line);
            cursor -= codeSize + 1;
        }
        if (label.location() != null) {
            cursor -= 1;
            for (String line : wrap(printable(label.location()), REGULAR, 6.5f, textWidth, 2)) {
                text(content, REGULAR, 6.5f, textX, cursor, line);
                cursor -= 8;
            }
        }
    }

    /** Plus grande police (11 à 6 pt) dans laquelle le code tient sur une ligne. */
    static float codeFontSize(String code, float width) throws IOException {
        for (float size = CODE_MAX_FONT; size > CODE_MIN_FONT; size -= 0.5f) {
            if (width(code, BOLD, size) <= width) {
                return size;
            }
        }
        return CODE_MIN_FONT;
    }

    /** Coupe un texte sans espace en lignes d'au plus {@code width} points (aucun caractère perdu). */
    static List<String> splitToWidth(String text, PDType1Font font, float size, float width) throws IOException {
        List<String> lines = new ArrayList<>();
        int start = 0;
        while (start < text.length()) {
            int end = text.length();
            while (end > start + 1 && width(text.substring(start, end), font, size) > width) {
                end--;
            }
            lines.add(text.substring(start, end));
            start = end;
        }
        return lines;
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

    /**
     * Découpe en lignes d'au plus {@code width} points ; la dernière ligne est tronquée avec « ... ».
     * Un mot trop long est coupé après ses traits d'union, sans espace ajoutée au recollage.
     */
    static List<String> wrap(String text, PDType1Font font, float size, float width, int maxLines) throws IOException {
        List<String> lines = new ArrayList<>();
        String current = "";
        for (Token token : tokens(text, font, size, width)) {
            String candidate = current.isEmpty() ? token.text() : current + token.separator() + token.text();
            if (width(candidate, font, size) <= width) {
                current = candidate;
            } else {
                if (!current.isEmpty()) {
                    lines.add(current);
                }
                current = token.text();
            }
        }
        if (!current.isEmpty()) {
            lines.add(current);
        }
        if (lines.size() > maxLines) {
            List<String> kept = new ArrayList<>(lines.subList(0, maxLines));
            kept.set(maxLines - 1, kept.get(maxLines - 1) + "...");
            lines = kept;
        }
        List<String> fitted = new ArrayList<>();
        for (String line : lines) {
            fitted.add(fit(line, font, size, width));
        }
        return fitted;
    }

    /** Morceau de texte et séparateur qui le précède (espace entre deux mots, rien dans un mot coupé). */
    private record Token(String text, String separator) {
    }

    private static List<Token> tokens(String text, PDType1Font font, float size, float width) throws IOException {
        List<Token> tokens = new ArrayList<>();
        for (String word : text.split(" ")) {
            if (word.isEmpty()) {
                continue;
            }
            if (width(word, font, size) <= width || !word.contains("-")) {
                tokens.add(new Token(word, " "));
                continue;
            }
            int start = 0;
            for (int i = word.indexOf('-'); i >= 0; i = word.indexOf('-', i + 1)) {
                tokens.add(new Token(word.substring(start, i + 1), start == 0 ? " " : ""));
                start = i + 1;
            }
            if (start < word.length()) {
                tokens.add(new Token(word.substring(start), ""));
            }
        }
        return tokens;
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
