package io.verigate.sentinel;

/** 사건의 심각도. DB에는 이름(LOW 등)이 문자열로 저장된다. */
public enum Severity {
    LOW, MEDIUM, HIGH, CRITICAL
}
