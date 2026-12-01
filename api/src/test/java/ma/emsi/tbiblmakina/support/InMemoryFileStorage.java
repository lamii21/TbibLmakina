package ma.emsi.tbiblmakina.support;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import ma.emsi.tbiblmakina.storage.FileStorage;

/** Stockage de fichiers en mémoire pour les tests d'intégration (pas de MinIO nécessaire). */
public class InMemoryFileStorage implements FileStorage {

    public record StoredObject(byte[] content, String contentType) {
    }

    private final Map<String, StoredObject> objects = new ConcurrentHashMap<>();

    @Override
    public void put(String key, byte[] content, String contentType) {
        objects.put(key, new StoredObject(content.clone(), contentType));
    }

    @Override
    public String signedGetUrl(String key, Duration ttl, String downloadFileName) {
        return "http://storage.test/" + key + "?ttl=" + ttl.toSeconds();
    }

    public StoredObject get(String key) {
        return objects.get(key);
    }
}
