package io.verigate.common.audit;

/** 작업의 결과. 실패한 시도(권한 없음, 이미 폐기된 키 등)도 남겨야 침입 시도를 추적할 수 있다. */
public enum AuditResult {
    SUCCESS,
    FAILURE
}
