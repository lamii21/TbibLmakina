package ma.emsi.tbiblmakina.security;

import static ma.emsi.tbiblmakina.security.Permission.*;

import java.util.Collection;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Traduction ligne par ligne de la matrice des droits du cahier des charges (§3.1).
 * Toute modification doit rester alignée avec RolePermissionsTest, qui recopie la matrice.
 */
public final class RolePermissions {

    private static final Map<RoleCode, Set<Permission>> MATRIX = new EnumMap<>(RoleCode.class);

    static {
        MATRIX.put(RoleCode.MAINTENANCE_MANAGER, EnumSet.of(
                EQUIPMENT_READ, EQUIPMENT_WRITE,                                   // C L M
                METER_READING_CREATE,                                              // relevés (ADR 0005)
                WORK_REQUEST_READ_ALL, WORK_REQUEST_UPDATE, WORK_REQUEST_VALIDATE, // L M V
                WORK_ORDER_CREATE, WORK_ORDER_READ_ALL, WORK_ORDER_UPDATE_ALL,     // C L M V
                WORK_ORDER_VALIDATE,
                PREVENTIVE_READ, PREVENTIVE_WRITE,                                 // C L M
                STOCK_READ,                                                        // L
                KPI_READ_ALL));                                                    // L

        MATRIX.put(RoleCode.TECHNICIAN, EnumSet.of(
                EQUIPMENT_READ,                                                    // L
                METER_READING_CREATE,                                              // relevés (ADR 0005)
                WORK_REQUEST_CREATE, WORK_REQUEST_READ_ALL,                        // C L
                WORK_ORDER_READ_ASSIGNED, WORK_ORDER_UPDATE_ASSIGNED,              // L M (les siens)
                PREVENTIVE_READ,                                                   // L
                STOCK_READ, STOCK_ISSUE,                                           // L + sortie
                KPI_READ_OWN));                                                    // L (ses stats)

        MATRIX.put(RoleCode.OPERATOR, EnumSet.of(
                EQUIPMENT_READ,                                                    // L (via QR)
                WORK_REQUEST_CREATE, WORK_REQUEST_READ_OWN));                      // C L (les siennes)

        MATRIX.put(RoleCode.STOREKEEPER, EnumSet.of(
                EQUIPMENT_READ,                                                    // L
                WORK_ORDER_READ_ALL,                                               // L
                STOCK_READ, STOCK_WRITE, STOCK_VALIDATE, STOCK_ISSUE,              // C L M V
                KPI_READ_STOCK));                                                  // L (stock)

        MATRIX.put(RoleCode.MANAGEMENT, EnumSet.of(
                EQUIPMENT_READ,
                WORK_REQUEST_READ_ALL,
                WORK_ORDER_READ_ALL,
                PREVENTIVE_READ,
                STOCK_READ,
                KPI_READ_ALL));

        MATRIX.put(RoleCode.ADMIN, EnumSet.of(
                EQUIPMENT_READ, EQUIPMENT_WRITE,                                   // C L M
                METER_READING_CREATE,                                              // relevés (ADR 0005)
                WORK_REQUEST_READ_ALL,                                             // L
                WORK_ORDER_READ_ALL,                                               // L
                PREVENTIVE_READ,                                                   // L
                STOCK_READ,                                                        // L
                KPI_READ_ALL,                                                      // L
                USER_MANAGE, REFERENTIAL_MANAGE));                                 // C L M
    }

    private RolePermissions() {
    }

    public static Set<Permission> of(RoleCode role) {
        return EnumSet.copyOf(MATRIX.get(role));
    }

    public static Set<Permission> of(Collection<RoleCode> roles) {
        Set<Permission> result = EnumSet.noneOf(Permission.class);
        roles.forEach(role -> result.addAll(MATRIX.get(role)));
        return result;
    }
}
