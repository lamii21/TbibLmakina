package ma.emsi.tbiblmakina.storage;

import java.time.Duration;

/** Stockage des fichiers binaires (photos, PDF). Implémentation MinIO/S3 ; en mémoire dans les tests. */
public interface FileStorage {

    /** Enregistre l'objet sous {@code key} (écrase un objet existant). */
    void put(String key, byte[] content, String contentType);

    /**
     * URL de lecture signée, valable {@code ttl}. {@code downloadFileName} est proposé au
     * navigateur (Content-Disposition inline).
     */
    String signedGetUrl(String key, Duration ttl, String downloadFileName);
}
