package io.verigate.module;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Module 3 — Secret Detector. Payload is scanned in memory and never stored; only masked findings return. */
@RestController
public class SecretScanController {

    public record ScanRequest(@NotNull @Size(max = 200_000) String content) {
    }

    public record Finding(String type, int line, String masked, String severity) {
    }

    private static final Pattern PASSWORD_PATTERN = Pattern.compile(
            "(?i)\\b(?:password|passwd|secret)\\s*[:=]\\s*['\"]?(?<value>[^'\"\\s]{6,})");
    private static final Map<String, Pattern> DETECTORS = new LinkedHashMap<>();

    static {
        DETECTORS.put("AWS_ACCESS_KEY", Pattern.compile("\\b(AKIA|ASIA)[0-9A-Z]{16}\\b"));
        DETECTORS.put("GITHUB_TOKEN", Pattern.compile("\\bgh[pousr]_[A-Za-z0-9]{36,}\\b"));
        DETECTORS.put("SLACK_TOKEN", Pattern.compile("\\bxox[baprs]-[A-Za-z0-9-]{10,}\\b"));
        DETECTORS.put("PRIVATE_KEY", Pattern.compile("-----BEGIN (RSA |EC |OPENSSH )?PRIVATE KEY-----"));
        DETECTORS.put("VERIGATE_API_KEY", Pattern.compile("\\bvg_(live|test)_[A-Za-z0-9_]{16,}\\b"));
        DETECTORS.put("GENERIC_PASSWORD", PASSWORD_PATTERN);
    }

    @PostMapping("/v1/secret/scan")
    @PreAuthorize("hasAuthority('SCOPE_secret:scan')")
    public Map<String, Object> scan(@Valid @RequestBody ScanRequest req) {
        List<Finding> findings = new ArrayList<>();
        String[] lines = req.content().split("\\R", -1);
        for (int i = 0; i < lines.length; i++) {
            // 탐지 규칙의 실행 순서와 관계없이 비밀번호 영역을 먼저 확인한다.
            BitSet passwordRanges = findPasswordRanges(lines[i]);
            for (Map.Entry<String, Pattern> d : DETECTORS.entrySet()) {
                Matcher m = d.getValue().matcher(lines[i]);
                while (m.find()) {
                    String type = d.getKey();
                    String masked = mask(m, passwordRanges);
                    String severity = "GENERIC_PASSWORD".equals(type)
                            ? "MEDIUM" : "CRITICAL";

                    // 중복 탐지되어도 각 유형의 위험도와 줄 번호는 유지한다.
                    findings.add(new Finding(type, i + 1, masked, severity));
                }
            }
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("leaked", !findings.isEmpty());
        body.put("findings", findings);
        body.put("stored", false);
        return body;
    }

    private static BitSet findPasswordRanges(String line) {
        BitSet ranges = new BitSet();
        Matcher password = PASSWORD_PATTERN.matcher(line);
        while (password.find()) {
            ranges.set(password.start("value"), password.end("value"));
        }
        return ranges;
    }

    private static String mask(Matcher match, BitSet passwordRanges) {
        // 비밀번호 값과 한 글자라도 겹치면 다른 유형의 탐지 결과도 전부 가린다.
        int firstPasswordChar = passwordRanges.nextSetBit(match.start());
        if (firstPasswordChar >= 0 && firstPasswordChar < match.end()) {
            return "****";
        }

        String value = match.group();
        if (value.length() <= 8) {
            return "****";
        }
        return value.substring(0, 4)
                + "*".repeat(Math.min(16, value.length() - 6))
                + value.substring(value.length() - 2);
    }
}
