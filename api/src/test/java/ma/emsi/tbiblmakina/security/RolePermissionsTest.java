package ma.emsi.tbiblmakina.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.EnumSet;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Recopie de la matrice des droits du cahier des charges (§3.1) : toute divergence entre
 * le code (RolePermissions) et le document fait échouer ce test.
 *
 * <pre>
 * Ressource                 Resp.     Tech.          Opér.          Mag.      Dir.  Admin
 * Équipements               C L M     L              L (via QR)     L         L     C L M
 * Demandes d'intervention   L M V     C L            C L (siennes)  —         L     L
 * Ordres de travail         C L M V   L M (siens)    —              L         L     L
 * Plans préventifs          C L M     L              —              —         L     L
 * Stock et pièces           L         L + sortie     —              C L M V   L     L
 *                                                                  + sortie (ADR 0004)
 * Indicateurs et coûts      L         L (ses stats)  —              L (stock) L     L
 * Utilisateurs/référentiels —         —              —              —         —     C L M
 * Relevés de compteur       C         C              —              —         —     C
 *   (écart assumé à la matrice : METER_READING_CREATE, ADR 0005)
 * </pre>
 */
class RolePermissionsTest {

    static Stream<Arguments> matrix() {
        return Stream.of(
                Arguments.of(RoleCode.MAINTENANCE_MANAGER, EnumSet.of(
                        Permission.EQUIPMENT_READ, Permission.EQUIPMENT_WRITE, Permission.METER_READING_CREATE,
                        Permission.WORK_REQUEST_READ_ALL, Permission.WORK_REQUEST_UPDATE, Permission.WORK_REQUEST_VALIDATE,
                        Permission.WORK_ORDER_CREATE, Permission.WORK_ORDER_READ_ALL, Permission.WORK_ORDER_UPDATE_ALL,
                        Permission.WORK_ORDER_VALIDATE,
                        Permission.PREVENTIVE_READ, Permission.PREVENTIVE_WRITE,
                        Permission.STOCK_READ,
                        Permission.KPI_READ_ALL)),
                Arguments.of(RoleCode.TECHNICIAN, EnumSet.of(
                        Permission.EQUIPMENT_READ, Permission.METER_READING_CREATE,
                        Permission.WORK_REQUEST_CREATE, Permission.WORK_REQUEST_READ_ALL,
                        Permission.WORK_ORDER_READ_ASSIGNED, Permission.WORK_ORDER_UPDATE_ASSIGNED,
                        Permission.PREVENTIVE_READ,
                        Permission.STOCK_READ, Permission.STOCK_ISSUE,
                        Permission.KPI_READ_OWN)),
                Arguments.of(RoleCode.OPERATOR, EnumSet.of(
                        Permission.EQUIPMENT_READ,
                        Permission.WORK_REQUEST_CREATE, Permission.WORK_REQUEST_READ_OWN)),
                Arguments.of(RoleCode.STOREKEEPER, EnumSet.of(
                        Permission.EQUIPMENT_READ,
                        Permission.WORK_ORDER_READ_ALL,
                        Permission.STOCK_READ, Permission.STOCK_WRITE, Permission.STOCK_VALIDATE, Permission.STOCK_ISSUE,
                        Permission.KPI_READ_STOCK)),
                Arguments.of(RoleCode.MANAGEMENT, EnumSet.of(
                        Permission.EQUIPMENT_READ, Permission.WORK_REQUEST_READ_ALL, Permission.WORK_ORDER_READ_ALL,
                        Permission.PREVENTIVE_READ, Permission.STOCK_READ, Permission.KPI_READ_ALL)),
                Arguments.of(RoleCode.ADMIN, EnumSet.of(
                        Permission.EQUIPMENT_READ, Permission.EQUIPMENT_WRITE, Permission.METER_READING_CREATE,
                        Permission.WORK_REQUEST_READ_ALL, Permission.WORK_ORDER_READ_ALL,
                        Permission.PREVENTIVE_READ, Permission.STOCK_READ, Permission.KPI_READ_ALL,
                        Permission.USER_MANAGE, Permission.REFERENTIAL_MANAGE)));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("matrix")
    void permissionsMatchSpecificationMatrix(RoleCode role, Set<Permission> expected) {
        assertThat(RolePermissions.of(role)).containsExactlyInAnyOrderElementsOf(expected);
    }

    @Test
    void onlyAdminManagesUsersAndReferentials() {
        for (RoleCode role : RoleCode.values()) {
            boolean expected = role == RoleCode.ADMIN;
            assertThat(RolePermissions.of(role).contains(Permission.USER_MANAGE)).as(role.name()).isEqualTo(expected);
            assertThat(RolePermissions.of(role).contains(Permission.REFERENTIAL_MANAGE)).as(role.name())
                    .isEqualTo(expected);
        }
    }

    /** ADR 0004 : la sortie de pièces (toujours liée à un OT) est ouverte au technicien ET au magasinier. */
    @Test
    void stockIssueIsGrantedToTechnicianAndStorekeeperOnly() {
        for (RoleCode role : RoleCode.values()) {
            boolean expected = role == RoleCode.TECHNICIAN || role == RoleCode.STOREKEEPER;
            assertThat(RolePermissions.of(role).contains(Permission.STOCK_ISSUE)).as(role.name()).isEqualTo(expected);
        }
    }

    /** ADR 0005 : relevés saisis au pied de la machine (technicien) ou au bureau (responsable, admin). */
    @Test
    void meterReadingsAreEnteredByTechnicianManagerAndAdminOnly() {
        for (RoleCode role : RoleCode.values()) {
            boolean expected = role == RoleCode.TECHNICIAN || role == RoleCode.MAINTENANCE_MANAGER
                    || role == RoleCode.ADMIN;
            assertThat(RolePermissions.of(role).contains(Permission.METER_READING_CREATE)).as(role.name())
                    .isEqualTo(expected);
        }
    }

    @Test
    void permissionsOfSeveralRolesAreUnited() {
        assertThat(RolePermissions.of(Set.of(RoleCode.OPERATOR, RoleCode.STOREKEEPER)))
                .contains(Permission.WORK_REQUEST_CREATE, Permission.STOCK_WRITE);
    }

    @Test
    void everyPermissionIsGrantedToAtLeastOneRole() {
        assertThat(RolePermissions.of(EnumSet.allOf(RoleCode.class)))
                .containsExactlyInAnyOrder(Permission.values());
    }
}
