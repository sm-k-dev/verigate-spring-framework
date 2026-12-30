package io.verigate.sentinel;

import io.verigate.common.audit.AuditAction;
import io.verigate.common.audit.AuditService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * 보안 이벤트를 받아 규칙에 맞으면 사건(incident)을 만든다.
 * 모든 조회·저장은 tenantId 기준이다.
 */
@Service
public class SentinelService {

    private final IncidentMapper incidentMapper;
    private final AuditService auditService;

    public SentinelService(IncidentMapper incidentMapper, AuditService auditService) {
        this.incidentMapper = incidentMapper;
        this.auditService = auditService;
    }

    /**
     * 이벤트 종류가 규칙과 맞으면 사건을 만들고 사건 번호를 돌려준다.
     * 맞는 규칙이 없으면 아무것도 만들지 않고 빈 값을 돌려준다.
     */
    @Transactional
    public Optional<String> report(String tenantId, String actor, String eventType) {
        return SentinelRule.fromEventType(eventType)
                .filter(rule -> Boolean.TRUE.equals(incidentMapper.isRuleEnabled(rule.id())))
                .map(rule -> {
                    String incidentNo = newIncidentNo();
                    incidentMapper.insert(incidentNo, tenantId, rule.id(), rule.severity().name(), rule.ruleName());
                    auditService.record(tenantId, actor, AuditAction.INCIDENT_CREATED, incidentNo + " (" + rule.id() + ")");
                    return incidentNo;
                });
    }

    /**
     * 이 조직의 최근 사건 (최신순), limit은 1~100으로 제한한다.
     */
    public List<Incident> recent(String tenantId, int limit) {
        return incidentMapper.findRecentByTenant(tenantId, Math.max(1, Math.min(limit,100)));
    }

    /**
     * "INC-" + 대문자 16진수 12자 = 16자 (컬럼 길이 20 이내).
     */
    private static String newIncidentNo() {
        return "INC-" + UUID.randomUUID().toString().replace("-", "").substring(0,12).toUpperCase();
    }
}
