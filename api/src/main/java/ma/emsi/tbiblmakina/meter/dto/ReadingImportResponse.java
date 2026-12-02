package ma.emsi.tbiblmakina.meter.dto;

/** Résultat d'un import CSV réussi (tout ou rien : en cas d'erreur, rien n'est importé). */
public record ReadingImportResponse(int imported, int meters) {
}
