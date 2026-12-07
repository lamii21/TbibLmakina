package ma.emsi.tbiblmakina.alert;

/** Cycle de vie d'une alerte : NEW → ACKNOWLEDGED → RESOLVED (ADR 0011). */
public enum AlertStatus {
    NEW,
    ACKNOWLEDGED,
    RESOLVED;

    public boolean isOpen() {
        return this != RESOLVED;
    }
}
