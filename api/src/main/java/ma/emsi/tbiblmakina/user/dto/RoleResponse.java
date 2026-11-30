package ma.emsi.tbiblmakina.user.dto;

import java.util.List;
import ma.emsi.tbiblmakina.security.RolePermissions;
import ma.emsi.tbiblmakina.user.Role;

public record RoleResponse(String code, String labelFr, String labelAr, List<String> permissions) {

    public static RoleResponse from(Role role) {
        return new RoleResponse(role.getCode().name(), role.getLabelFr(), role.getLabelAr(),
                RolePermissions.of(role.getCode()).stream().map(Enum::name).sorted().toList());
    }
}
