package ma.emsi.tbiblmakina.meter;

/**
 * COUNTER : compteur cumulatif (heures, cycles, km), qui ne peut pas reculer.
 * GAUGE : mesure instantanée (température, pression), qui peut monter ou descendre.
 */
public enum MeterKind {
    COUNTER, GAUGE
}
