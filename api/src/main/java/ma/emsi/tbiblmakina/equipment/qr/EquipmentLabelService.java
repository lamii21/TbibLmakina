package ma.emsi.tbiblmakina.equipment.qr;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.area.Area;
import ma.emsi.tbiblmakina.common.error.ApiException;
import ma.emsi.tbiblmakina.equipment.Equipment;
import ma.emsi.tbiblmakina.equipment.EquipmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Étiquettes QR d'une sélection d'équipements, dans l'ordre demandé (EF-04). */
@Service
@RequiredArgsConstructor
public class EquipmentLabelService {

    private final EquipmentRepository equipmentRepository;
    private final QrCodeService qrCodeService;
    private final LabelSheetService labelSheetService;

    @Transactional(readOnly = true)
    public byte[] sheet(List<UUID> ids, Integer startPosition) {
        Set<UUID> unique = new LinkedHashSet<>(ids);
        Map<UUID, Equipment> found = equipmentRepository.findAllByIdIn(unique).stream()
                .collect(Collectors.toMap(Equipment::getId, Function.identity()));
        List<LabelSheetService.Label> labels = unique.stream().map(id -> {
            Equipment e = found.get(id);
            if (e == null) {
                throw ApiException.notFound("Equipment", id);
            }
            return new LabelSheetService.Label(e.getName(), e.getCode(), location(e.getArea()),
                    qrCodeService.urlFor(e.getQrToken()));
        }).toList();
        return labelSheetService.render(labels, startPosition == null ? 1 : startPosition);
    }

    private static String location(Area area) {
        return area.getSite().getCode() + " / " + area.getName();
    }
}
