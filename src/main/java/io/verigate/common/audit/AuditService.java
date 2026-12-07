package io.verigate.common.audit;

import org.springframework.stereotype.Service;

/** Append-only audit trail (API key issue/rotate/revoke, sign-up ...). */
@Service
public class AuditService {

    private final AuditMapper auditMapper;

    public AuditService(AuditMapper auditMapper) {
        this.auditMapper = auditMapper;
    }

    public void record(String tenantId, String actor, String action, String target) {
        auditMapper.insert(tenantId, actor, action, target);
    }
}
