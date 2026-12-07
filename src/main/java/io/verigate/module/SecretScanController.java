package io.verigate.module;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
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

    private static final Map<String, Pattern> DETECTORS = new LinkedHashMap<>();

    static {
        DETECTORS.put("AWS_ACCESS_KEY", Pattern.compile("\\b(AKIA|ASIA)[0-9A-Z]{16}\\b"));
        DETECTORS.put("GITHUB_TOKEN", Pattern.compile("\\bgh[pousr]_[A-Za-z0-9]{36,}\\b"));
        DETECTORS.put("SLACK_TOKEN", Pattern.compile("\\bxox[baprs]-[A-Za-z0-9-]{10,}\\b"));
        DETECTORS.put("PRIVATE_KEY", Pattern.compile("-----BEGIN (RSA |EC |OPENSSH )?PRIVATE KEY-----"));
        DETECTORS.put("VERIGATE_API_KEY", Pattern.compile("\\bvg_(live|test)_[A-Za-z0-9_]{16,}\\b"));
        DETECTORS.put("GENERIC_PASSWORD", Pattern.compile("(?i)\\b(password|passwd|secret)\\s*[:=]\\s*['\"]?([^'\"\\s]{6,})"));
    }

    @PostMapping("/v1/secret/scan")
    @PreAuthorize("hasAuthority('SCOPE_secret:scan')")
    public Map<String, Object> scan(@Valid @RequestBody ScanRequest req) {
        List<Finding> findings = new ArrayList<>();
        String[] lines = req.content().split("\\R", -1);
        for (int i = 0; i < lines.length; i++) {
            for (Map.Entry<String, Pattern> d : DETECTORS.entrySet()) {
                Matcher m = d.getValue().matcher(lines[i]);
                while (m.find()) {
                    String hit = m.group();
                    findings.add(new Finding(d.getKey(), i + 1, mask(hit),
                            d.getKey().equals("GENERIC_PASSWORD") ? "MEDIUM" : "CRITICAL"));
                }
            }
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("leaked", !findings.isEmpty());
        body.put("findings", findings);
        body.put("stored", false);
        return body;
    }

    private static String mask(String s) {
        if (s.length() <= 8) {
            return "****";
        }
        return s.substring(0, 4) + "*".repeat(Math.min(16, s.length() - 6)) + s.substring(s.length() - 2);
    }
}
