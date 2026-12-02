package ma.emsi.tbiblmakina.meter;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import ma.emsi.tbiblmakina.meter.CsvReadingParser.Result;
import org.junit.jupiter.api.Test;

/** EF-06 : syntaxe du fichier d'import de relevés. */
class CsvReadingParserTest {

    /**
     * Décalage fixe : le test ne doit pas dépendre de la version de la base tz du JDK (le décalage
     * réel de Casablanca varie selon les années et les mises à jour de tzdata).
     */
    private static final ZoneId ORGANIZATION_ZONE = ZoneOffset.ofHours(1);

    private static Result parse(String csv) {
        return CsvReadingParser.parse(csv.getBytes(StandardCharsets.UTF_8), ORGANIZATION_ZONE);
    }

    @Test
    void readsSemicolonFileWithHeaderAndDecimalComma() {
        Result result = parse("""
                equipment_code;meter_name;value;read_at
                PRS-01;Heures de marche;12 450,5;2026-11-30T08:00:00Z
                PRS-01;Cycles;"1500000";2026-11-30 09:30
                """);

        assertThat(result.errors()).isEmpty();
        assertThat(result.rows()).hasSize(2);
        assertThat(result.rows().get(0).value()).isEqualByComparingTo(new BigDecimal("12450.5"));
        assertThat(result.rows().get(0).readAt()).isEqualTo(Instant.parse("2026-11-30T08:00:00Z"));
        assertThat(result.rows().get(0).line()).isEqualTo(2);
        // Date locale interprétée dans le fuseau de l'organisation (ici UTC+1).
        assertThat(result.rows().get(1).readAt()).isEqualTo(Instant.parse("2026-11-30T08:30:00Z"));
        assertThat(result.rows().get(1).meterName()).isEqualTo("Cycles");
    }

    @Test
    void readsCommaFileWithoutHeaderAndFrenchDate() {
        Result result = parse("CMP-02,Heures,830.25,30/11/2026 07:15\r\nCMP-02,Heures,831,30/11/2026 08:15\r\n");

        assertThat(result.errors()).isEmpty();
        assertThat(result.rows()).extracting(CsvReadingParser.Row::value)
                .usingElementComparator(BigDecimal::compareTo)
                .containsExactly(new BigDecimal("830.25"), new BigDecimal("831"));
    }

    @Test
    void ignoresTheByteOrderMarkAddedByExcel() {
        String bom = String.valueOf((char) 0xFEFF);
        Result result = parse(bom + "equipment_code;meter_name;value;read_at\nPRS-01;Heures;10;2026-11-30T08:00:00Z\n");

        assertThat(result.errors()).isEmpty();
        assertThat(result.rows()).hasSize(1);
    }

    @Test
    void reportsEveryInvalidLineWithItsNumber() {
        Result result = parse("""
                equipment_code;meter_name;value;read_at
                PRS-01;Heures;abc;2026-11-30T08:00:00Z
                PRS-01;Heures;10
                ;Heures;10;hier
                PRS-01;Heures;12;2026-11-30T09:00:00Z
                """);

        assertThat(result.rows()).hasSize(1);
        assertThat(result.errors()).extracting(CsvReadingParser.LineError::line, CsvReadingParser.LineError::field)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple(2, "value"),
                        org.assertj.core.groups.Tuple.tuple(3, "line"),
                        org.assertj.core.groups.Tuple.tuple(4, "equipment_code"),
                        org.assertj.core.groups.Tuple.tuple(4, "read_at"));
    }

    @Test
    void rejectsAnEmptyFile() {
        Result result = parse("equipment_code;meter_name;value;read_at\n\n");

        assertThat(result.rows()).isEmpty();
        assertThat(result.errors()).singleElement().extracting(CsvReadingParser.LineError::field).isEqualTo("file");
    }

    @Test
    void rejectsValuesThatDoNotFitTheColumn() {
        assertThat(CsvReadingParser.parseValue("1.2345", ';')).isNull();
        assertThat(CsvReadingParser.parseValue("123456789012", ';')).isNull();
        assertThat(CsvReadingParser.parseValue("-18,5", ';')).isEqualByComparingTo("-18.5");
    }
}
