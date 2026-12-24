package io.verigate.sentinel;

import java.time.LocalDateTime;

/**
 * 조회용 사건 한 줄, 컬럼 이름과 생성자 인자 이름이 같아야 MyBatis가 매핑한다.
 */
public record Incident(long id, String incidentNo, String tenantId, String ruleId, String severity, String title, String status, LocalDateTime createdAt, LocalDateTime resolvedAt) {
}
