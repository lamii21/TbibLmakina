package ma.emsi.tbiblmakina.meter;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Lecture du fichier d'import de relevés (EF-06). Format, une ligne par relevé :
 * <pre>equipment_code;meter_name;value;read_at</pre>
 * <ul>
 *   <li>séparateur « ; » (Excel en français) ou « , », détecté sur la première ligne ;</li>
 *   <li>ligne d'en-tête facultative ;</li>
 *   <li>avec « ; », la virgule décimale est acceptée (« 1234,5 ») ;</li>
 *   <li>read_at : ISO 8601 avec fuseau (2026-11-30T08:00:00Z), ou date et heure locales
 *       (2026-11-30 08:00, 30/11/2026 08:00) interprétées dans le fuseau de l'organisation.</li>
 * </ul>
 * Classe pure : aucune règle métier ni accès base, uniquement la syntaxe.
 */
public final class CsvReadingParser {

    public static final int MAX_LINES = 5000;

    /** Marque d'ordre des octets ajoutée par Excel en tête des fichiers CSV UTF-8. */
    private static final char BOM = (char) 0xFEFF;
    /** Espaces insécables utilisées comme séparateur de milliers (Excel en français). */
    private static final String NBSP = String.valueOf((char) 0x00A0);
    private static final String NNBSP = String.valueOf((char) 0x202F);

    private static final List<DateTimeFormatter> LOCAL_FORMATS = List.of(
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm[:ss]"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm[:ss]"),
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm[:ss]"));

    private CsvReadingParser() {
    }

    public record Row(int line, String equipmentCode, String meterName, BigDecimal value, Instant readAt) {
    }

    public record LineError(int line, String field, String message, String constraint) {
    }

    public record Result(List<Row> rows, List<LineError> errors) {
    }

    public static Result parse(byte[] content, ZoneId zone) {
        String text = new String(content, StandardCharsets.UTF_8);
        if (!text.isEmpty() && text.charAt(0) == BOM) {
            text = text.substring(1);
        }
        String[] lines = text.split("\\r?\\n|\\r");
        List<Row> rows = new ArrayList<>();
        List<LineError> errors = new ArrayList<>();
        Character separator = null;
        int dataLines = 0;

        for (int i = 0; i < lines.length; i++) {
            int lineNumber = i + 1;
            String line = lines[i].strip();
            if (line.isEmpty()) {
                continue;
            }
            if (separator == null) {
                separator = count(line, ';') >= count(line, ',') ? ';' : ',';
                if (line.toLowerCase(Locale.ROOT).startsWith("equipment_code")) {
                    continue;
                }
            }
            if (++dataLines > MAX_LINES) {
                errors.add(new LineError(lineNumber, "file", "The file exceeds " + MAX_LINES + " readings", "MaxLines"));
                break;
            }
            String[] cells = line.split(java.util.regex.Pattern.quote(String.valueOf(separator)), -1);
            if (cells.length != 4) {
                errors.add(new LineError(lineNumber, "line", "Expected 4 columns, found " + cells.length, "Columns"));
                continue;
            }
            String code = unquote(cells[0]);
            String name = unquote(cells[1]);
            String rawValue = unquote(cells[2]);
            String rawDate = unquote(cells[3]);
            int errorCount = errors.size();
            if (code.isEmpty()) {
                errors.add(new LineError(lineNumber, "equipment_code", "must not be blank", "NotBlank"));
            }
            if (name.isEmpty()) {
                errors.add(new LineError(lineNumber, "meter_name", "must not be blank", "NotBlank"));
            }
            BigDecimal value = parseValue(rawValue, separator);
            if (value == null) {
                errors.add(new LineError(lineNumber, "value", "is not a valid number: " + rawValue, "Number"));
            }
            Instant readAt = parseDate(rawDate, zone);
            if (readAt == null) {
                errors.add(new LineError(lineNumber, "read_at", "is not a valid date: " + rawDate, "DateTime"));
            }
            if (errors.size() == errorCount) {
                rows.add(new Row(lineNumber, code, name, value, readAt));
            }
        }
        if (rows.isEmpty() && errors.isEmpty()) {
            errors.add(new LineError(0, "file", "The file contains no reading", "NotEmpty"));
        }
        return new Result(rows, errors);
    }

    static BigDecimal parseValue(String raw, char separator) {
        String normalized = raw.replace(" ", "").replace(NBSP, "").replace(NNBSP, "");
        if (separator == ';') {
            normalized = normalized.replace(',', '.');
        }
        if (!normalized.matches("-?\\d+(\\.\\d+)?")) {
            return null;
        }
        BigDecimal value = new BigDecimal(normalized);
        // numeric(14, 3) : 11 chiffres avant la virgule au plus.
        return value.scale() > 3 || value.precision() - value.scale() > 11 ? null : value;
    }

    static Instant parseDate(String raw, ZoneId zone) {
        try {
            return OffsetDateTime.parse(raw).toInstant();
        } catch (DateTimeParseException ignored) {
            // essai suivant : date et heure locales
        }
        for (DateTimeFormatter format : LOCAL_FORMATS) {
            try {
                return LocalDateTime.parse(raw, format).atZone(zone).toInstant();
            } catch (DateTimeParseException ignored) {
                // format suivant
            }
        }
        return null;
    }

    private static String unquote(String cell) {
        String s = cell.strip();
        if (s.length() >= 2 && s.startsWith("\"") && s.endsWith("\"")) {
            s = s.substring(1, s.length() - 1).replace("\"\"", "\"").strip();
        }
        return s;
    }

    private static long count(String line, char c) {
        return line.chars().filter(ch -> ch == c).count();
    }
}
