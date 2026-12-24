package io.verigate.sentinel;

/**
 * 사건의 처리 상태.
 * OPEN → INVESTIGATING → RESOLVED 순서로 바뀐다
 */
public enum IncidentStatus {
    OPEN, INVESTIGATING, RESOLVED
}
