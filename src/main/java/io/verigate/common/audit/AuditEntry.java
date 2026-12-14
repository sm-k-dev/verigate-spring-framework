package io.verigate.common.audit;

import java.time.LocalDateTime;

/** 조회용 감사 기록 한 줄. 컬럼 이름과 생성자 인자 이름이 같아야 MyBatis가 매핑한다. */
public record AuditEntry(long id, String tenantId, String actor, String action, String result, String target,
                         String requestId, String ip, LocalDateTime createdAt) {
}
