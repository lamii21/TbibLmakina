package ma.emsi.tbiblmakina.equipment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import ma.emsi.tbiblmakina.area.Area;
import ma.emsi.tbiblmakina.area.AreaRepository;
import ma.emsi.tbiblmakina.area.AreaType;
import ma.emsi.tbiblmakina.audit.AuditService;
import ma.emsi.tbiblmakina.common.error.ApiException;
import ma.emsi.tbiblmakina.equipment.dto.EquipmentRequest;
import ma.emsi.tbiblmakina.equipment.dto.EquipmentResponse;
import ma.emsi.tbiblmakina.equipment.dto.EquipmentTreeNode;
import ma.emsi.tbiblmakina.equipment.dto.EquipmentTreeNode.NodeType;
import ma.emsi.tbiblmakina.equipment.qr.PortalProperties;
import ma.emsi.tbiblmakina.equipment.qr.QrCodeService;
import ma.emsi.tbiblmakina.site.Site;
import ma.emsi.tbiblmakina.site.SiteRepository;
import ma.emsi.tbiblmakina.supplier.SupplierRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

/** EF-01 / EF-02 : règles de l'arborescence et du référentiel équipements. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class EquipmentServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-01T10:00:00Z");

    @Mock
    EquipmentRepository equipmentRepository;
    @Mock
    AreaRepository areaRepository;
    @Mock
    SiteRepository siteRepository;
    @Mock
    SupplierRepository supplierRepository;
    @Mock
    AuditService auditService;

    EquipmentService service;

    Site site;
    Area workshop;
    Area line1;
    Area line2;

    @BeforeEach
    void setUp() {
        service = new EquipmentService(equipmentRepository, areaRepository, siteRepository, supplierRepository,
                new QrCodeService(new PortalProperties("http://192.168.1.25:3000/")), auditService,
                Clock.fixed(NOW, ZoneOffset.UTC));
        site = withId(new Site("CAS", "Casablanca", null, null));
        workshop = withId(new Area(site, null, "EMB", "Emboutissage", AreaType.WORKSHOP, null));
        line1 = withId(new Area(site, workshop, "L1", "Ligne 1", AreaType.LINE, null));
        line2 = withId(new Area(site, workshop, "L2", "Ligne 2", AreaType.LINE, null));
        for (Area area : List.of(workshop, line1, line2)) {
            when(areaRepository.findById(area.getId())).thenReturn(Optional.of(area));
        }
        when(equipmentRepository.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    private static <T extends ma.emsi.tbiblmakina.common.domain.BaseEntity> T withId(T entity) {
        entity.assignId(UUID.randomUUID());
        return entity;
    }

    private Equipment equipment(String code, Area area, Equipment parent) {
        Equipment e = withId(new Equipment(area, code, code, EquipmentFamily.PRESS, QrTokens.generate()));
        e.setParent(parent);
        ReflectionTestUtils.setField(e, "version", 0L); // entité « déjà persistée »
        when(equipmentRepository.findById(e.getId())).thenReturn(Optional.of(e));
        when(equipmentRepository.findWithDetailsById(e.getId())).thenReturn(Optional.of(e));
        return e;
    }

    private static EquipmentRequest request(UUID id, UUID areaId, UUID parentId, String code, Long version) {
        return new EquipmentRequest(id, areaId, parentId, code, "Presse " + code, EquipmentFamily.PRESS, "Schuler",
                null, null, null, Criticality.A, EquipmentStatus.RUNNING, null, null, null, version);
    }

    @Test
    void createNormalizesTheCodeGeneratesAQrTokenAndExposesThePortalUrl() {
        EquipmentResponse created = service.create(request(null, line1.getId(), null, " prs-01 ", null));

        assertThat(created.code()).isEqualTo("PRS-01");
        assertThat(created.qrToken()).hasSize(22);
        assertThat(created.qrUrl()).isEqualTo("http://192.168.1.25:3000/q/" + created.qrToken());
        assertThat(created.site().code()).isEqualTo("CAS");
        assertThat(created.workshop().code()).isEqualTo("EMB");
        assertThat(created.area().code()).isEqualTo("L1");
    }

    @Test
    void createAcceptsAClientGeneratedId() {
        UUID id = UUID.randomUUID();

        EquipmentResponse created = service.create(request(id, line1.getId(), null, "PRS-02", null));

        assertThat(created.id()).isEqualTo(id);
    }

    @Test
    void createRejectsADuplicateCode() {
        when(equipmentRepository.existsByCodeIgnoreCase("PRS-01")).thenReturn(true);

        assertThatThrownBy(() -> service.create(request(null, line1.getId(), null, "prs-01", null)))
                .isInstanceOf(ApiException.class).hasFieldOrPropertyWithValue("code", "CODE_ALREADY_USED");
    }

    @Test
    void aSubAssemblyMustBeInTheSameAreaAsItsParent() {
        Equipment press = equipment("PRS-01", line1, null);

        assertThatThrownBy(() -> service.create(request(null, line2.getId(), press.getId(), "PRS-01-HYD", null)))
                .isInstanceOf(ApiException.class).hasFieldOrPropertyWithValue("code", "INVALID_HIERARCHY");
    }

    @Test
    void anEquipmentCannotBecomeItsOwnParent() {
        Equipment press = equipment("PRS-01", line1, null);

        assertThatThrownBy(() -> service.update(press.getId(),
                request(null, line1.getId(), press.getId(), "PRS-01", 0L)))
                .isInstanceOf(ApiException.class).hasFieldOrPropertyWithValue("code", "INVALID_HIERARCHY");
    }

    @Test
    void anEquipmentCannotBeMovedUnderOneOfItsDescendants() {
        Equipment press = equipment("PRS-01", line1, null);
        Equipment hydraulic = equipment("PRS-01-HYD", line1, press);
        Equipment pump = equipment("PRS-01-HYD-P", line1, hydraulic);

        assertThatThrownBy(() -> service.update(press.getId(),
                request(null, line1.getId(), pump.getId(), "PRS-01", 0L)))
                .isInstanceOf(ApiException.class).hasFieldOrPropertyWithValue("code", "INVALID_HIERARCHY");
    }

    @Test
    void updateRejectsAStaleVersion() {
        Equipment press = equipment("PRS-01", line1, null);

        assertThatThrownBy(() -> service.update(press.getId(), request(null, line1.getId(), null, "PRS-01", 7L)))
                .isInstanceOf(ApiException.class).hasFieldOrPropertyWithValue("code", "CONCURRENT_MODIFICATION");
    }

    @Test
    void updateRequiresAVersion() {
        Equipment press = equipment("PRS-01", line1, null);

        assertThatThrownBy(() -> service.update(press.getId(), request(null, line1.getId(), null, "PRS-01", null)))
                .isInstanceOf(ApiException.class).hasFieldOrPropertyWithValue("code", "VALIDATION_FAILED");
    }

    @Test
    void movingAMachineToAnotherLineMovesItsSubAssembliesToo() {
        Equipment press = equipment("PRS-01", line1, null);
        List<UUID> descendants = List.of(UUID.randomUUID(), UUID.randomUUID());
        when(equipmentRepository.findDescendantIds(press.getId())).thenReturn(descendants);

        service.update(press.getId(), request(null, line2.getId(), null, "PRS-01", 0L));

        verify(equipmentRepository).moveToArea(descendants, line2.getId(), NOW);
        assertThat(press.getArea()).isEqualTo(line2);
    }

    @Test
    void stayingOnTheSameLineDoesNotTouchSubAssemblies() {
        Equipment press = equipment("PRS-01", line1, null);

        service.update(press.getId(), request(null, line1.getId(), null, "PRS-01", 0L));

        verify(equipmentRepository, never()).moveToArea(anyCollection(), any(), any());
    }

    @Test
    void deleteIsRefusedWhileSubAssembliesRemain() {
        Equipment press = equipment("PRS-01", line1, null);
        when(equipmentRepository.existsByParentId(press.getId())).thenReturn(true);

        assertThatThrownBy(() -> service.delete(press.getId()))
                .isInstanceOf(ApiException.class).hasFieldOrPropertyWithValue("code", "RESOURCE_IN_USE");
        assertThat(press.isDeleted()).isFalse();
    }

    @Test
    void deleteIsRefusedWhenTheEquipmentHasAMaintenanceHistory() {
        Equipment press = equipment("PRS-01", line1, null);
        when(equipmentRepository.hasMaintenanceRecords(press.getId())).thenReturn(true);

        assertThatThrownBy(() -> service.delete(press.getId()))
                .isInstanceOf(ApiException.class).hasFieldOrPropertyWithValue("code", "RESOURCE_IN_USE");
    }

    @Test
    void deleteIsLogicalAndCascadesToMetersAndDocuments() {
        Equipment press = equipment("PRS-01", line1, null);

        service.delete(press.getId());

        assertThat(press.getDeletedAt()).isEqualTo(NOW);
        verify(equipmentRepository).softDeleteMeters(press.getId(), NOW);
        verify(equipmentRepository).softDeleteDocuments(press.getId(), NOW);
        verify(auditService).record(eq("Equipment"), eq(press.getId()), any(), any());
    }

    @Test
    void treeNestsSitesWorkshopsLinesMachinesAndSubAssembliesSortedByCode() {
        Equipment press = equipment("PRS-02", line1, null);
        Equipment other = equipment("PRS-01", line1, null);
        Equipment hydraulic = equipment("PRS-02-HYD", line1, press);
        Equipment pump = equipment("PRS-02-HYD-P", line1, hydraulic);
        when(siteRepository.findAll()).thenReturn(List.of(site));
        when(areaRepository.findAll()).thenReturn(List.of(line2, workshop, line1));
        when(equipmentRepository.findForTree(null)).thenReturn(List.of(pump, press, hydraulic, other));

        List<EquipmentTreeNode> tree = service.tree(null);

        EquipmentTreeNode siteNode = tree.get(0);
        assertThat(siteNode.type()).isEqualTo(NodeType.SITE);
        EquipmentTreeNode workshopNode = siteNode.children().get(0);
        assertThat(workshopNode.type()).isEqualTo(NodeType.WORKSHOP);
        assertThat(workshopNode.children()).extracting(EquipmentTreeNode::code).containsExactly("L1", "L2");
        EquipmentTreeNode lineNode = workshopNode.children().get(0);
        assertThat(lineNode.children()).extracting(EquipmentTreeNode::code).containsExactly("PRS-01", "PRS-02");
        EquipmentTreeNode pressNode = lineNode.children().get(1);
        assertThat(pressNode.status()).isEqualTo(EquipmentStatus.RUNNING);
        assertThat(pressNode.children().get(0).code()).isEqualTo("PRS-02-HYD");
        assertThat(pressNode.children().get(0).children().get(0).code()).isEqualTo("PRS-02-HYD-P");
    }

    @Test
    void qrTokenLookupReturnsNotFoundForAnUnknownToken() {
        when(equipmentRepository.findByQrToken(anyString())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getByQrToken("unknown"))
                .isInstanceOf(ApiException.class).hasFieldOrPropertyWithValue("code", "RESOURCE_NOT_FOUND");
    }
}
