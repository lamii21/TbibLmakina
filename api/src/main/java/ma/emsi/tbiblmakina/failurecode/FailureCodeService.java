package ma.emsi.tbiblmakina.failurecode;

import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.audit.AuditAction;
import ma.emsi.tbiblmakina.audit.AuditService;
import ma.emsi.tbiblmakina.common.error.ApiException;
import ma.emsi.tbiblmakina.common.error.ErrorCodes;
import ma.emsi.tbiblmakina.equipment.EquipmentFamily;
import ma.emsi.tbiblmakina.failurecode.FailureCodeDtos.FailureCodeRequest;
import ma.emsi.tbiblmakina.failurecode.FailureCodeDtos.FailureCodeResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Codes de panne (EF-18) : lecture pour tous, gestion par l'administrateur (REFERENTIAL_MANAGE). */
@Service
@RequiredArgsConstructor
public class FailureCodeService {

    private final FailureCodeRepository repository;
    private final AuditService auditService;
    private final Clock clock;

    @Transactional(readOnly = true)
    public List<FailureCodeResponse> search(FailureCodeType type, EquipmentFamily family) {
        return repository.search(type, family).stream().map(FailureCodeResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public FailureCodeResponse get(UUID id) {
        return FailureCodeResponse.from(find(id));
    }

    @Transactional
    public FailureCodeResponse create(FailureCodeRequest request) {
        String code = request.code().trim();
        if (repository.existsByTypeAndCodeIgnoreCase(request.type(), code)) {
            throw ApiException.conflict(ErrorCodes.CODE_ALREADY_USED, "Code already used: " + code);
        }
        FailureCode failureCode = new FailureCode(request.type(), code, request.labelFr().trim());
        if (request.id() != null) {
            if (repository.existsById(request.id())) {
                throw ApiException.conflict(ErrorCodes.DATA_INTEGRITY_VIOLATION, "Id already used");
            }
            failureCode.assignId(request.id());
        }
        apply(failureCode, request);
        FailureCode saved = repository.saveAndFlush(failureCode);
        auditService.record("FailureCode", saved.getId(), AuditAction.CREATE,
                Map.of("type", saved.getType(), "code", saved.getCode()));
        return FailureCodeResponse.from(saved);
    }

    @Transactional
    public FailureCodeResponse update(UUID id, FailureCodeRequest request) {
        FailureCode failureCode = find(id);
        ApiException.checkVersion(request.version(), failureCode.getVersion());
        if (request.type() != failureCode.getType()) {
            throw ApiException.badRequest(ErrorCodes.VALIDATION_FAILED, "The type of a failure code cannot change");
        }
        String code = request.code().trim();
        if (repository.existsByTypeAndCodeIgnoreCaseAndIdNot(failureCode.getType(), code, id)) {
            throw ApiException.conflict(ErrorCodes.CODE_ALREADY_USED, "Code already used: " + code);
        }
        failureCode.setCode(code);
        failureCode.setLabelFr(request.labelFr().trim());
        apply(failureCode, request);
        auditService.record("FailureCode", id, AuditAction.UPDATE, Map.of("code", code));
        repository.flush();
        return FailureCodeResponse.from(failureCode);
    }

    @Transactional
    public void delete(UUID id) {
        FailureCode failureCode = find(id);
        if (repository.isReferenced(id)) {
            throw ApiException.conflict(ErrorCodes.RESOURCE_IN_USE, "The failure code is used by work requests or orders");
        }
        failureCode.markDeleted(clock.instant());
        auditService.record("FailureCode", id, AuditAction.DELETE, Map.of("code", failureCode.getCode()));
    }

    /** Vérifie qu'un code existe et a le type attendu (rapport d'intervention, DI). */
    @Transactional(readOnly = true)
    public FailureCode require(UUID id, FailureCodeType expected) {
        FailureCode failureCode = repository.findById(id).orElseThrow(() -> invalid(id, expected));
        if (failureCode.getType() != expected) {
            throw invalid(id, expected);
        }
        return failureCode;
    }

    private static ApiException invalid(UUID id, FailureCodeType expected) {
        return new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, ErrorCodes.INVALID_FAILURE_CODE,
                "Unknown " + expected + " code: " + id, Map.of("expectedType", expected));
    }

    private static void apply(FailureCode failureCode, FailureCodeRequest request) {
        failureCode.setLabelAr(request.labelAr() == null || request.labelAr().isBlank() ? null : request.labelAr().trim());
        failureCode.setEquipmentFamily(request.equipmentFamily());
    }

    private FailureCode find(UUID id) {
        return repository.findById(id).orElseThrow(() -> ApiException.notFound("FailureCode", id));
    }
}
