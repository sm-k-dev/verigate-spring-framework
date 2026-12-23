package io.verigate.sentinel;

import java.util.Optional;

/**
 * 탐지 규칙 목록. 이벤트 종류(type)가 여기 있는 이름과 같으면 사건이 만들어진다.
 * 심각도는 규칙이 정한다 (호출하는 쪽이 정하지 않는다).
 */
public enum SentinelRule {
    SSRF_ATTEMPT("RULE-SSRF-01", "SSRF 시도", "내부 주소로 요청을 보내려는 시도", Severity.HIGH),
    SECRET_LEAK("RULE-SECRET-01", "비밀값 유출 의심", "코드나 로그에서 키·토큰이 발견됨", Severity.CRITICAL),
    KEY_BRUTE_FORCE("RULE-AUTH-01", "API 키 무차별 대입", "짧은 시간에 잘못된 키로 반복 호출", Severity.MEDIUM);

    private final String id;
    private final String ruleName;
    private final String description;
    private final Severity severity;

    SentinelRule(String id, String ruleName, String description, Severity severity) {
        this.id = id;
        this.ruleName = ruleName;
        this.description = description;
        this.severity = severity;
    }

    public String id() { return id; }
    public String ruleName() { return ruleName; }
    public String description() { return description; }
    public Severity severity() { return severity; }

    /**
     * 이벤트 종류 문자열에 맞는 규칙. 없으면 비어 있다.
     */
    public static Optional<SentinelRule> fromEventType(String type) {
        for (SentinelRule rule : values()) {
            if (rule.name().equals(type)) {
                return Optional.of(rule);
            }
        }
        return Optional.empty();
    }
}
