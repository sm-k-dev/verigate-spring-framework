package io.verigate.common.audit;

/** 감사 기록에 남는 작업 종류. 새 작업은 여기에만 추가한다 (문자열을 직접 넘기지 않는다). DB에는 이름이 저장된다. */
public enum AuditAction {
    SIGNUP,
    ISSUE_API_KEY,
    REVOKE_API_KEY,
    ROTATE_API_KEY,
    INCIDENT_CREATED
}
