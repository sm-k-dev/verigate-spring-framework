package io.verigate.module;

import io.verigate.common.security.ApiKeyPrincipal;
import io.verigate.common.tenant.TenantContext;
import io.verigate.sentinel.SentinelService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

/**
 * SentinelOps - 보안 이벤트를 받아 규칙에 맞으면 사건(incident)을 기록한다
 */
@RestController
public class SentinelController {

    public record EventRequest(@NotBlank @Size(max = 50) String eventType) {}

    public record EventResult(boolean incidentCreated, String incidentNo, String message) {}

    private final SentinelService sentinelService;

    public SentinelController(SentinelService sentinelService){
        this.sentinelService = sentinelService;
    }

    @PostMapping("/v1/sentinel/events")
    @PreAuthorize("hasAuthority('SCOPE_sentinel:write')")
    public ResponseEntity<EventResult> receive(@Valid @RequestBody EventRequest req, @AuthenticationPrincipal ApiKeyPrincipal key) {
        Optional<String> incidentNo = sentinelService.report(TenantContext.require(), "api-key:" + key.keyName() + "#" + key.keyId(), req.eventType());
        if (incidentNo.isPresent()) {
            return ResponseEntity.status(HttpStatus.CREATED).body(new EventResult(true, incidentNo.get(), "사건이 기록되었습니다."));
        }

        return ResponseEntity.ok(new EventResult(false, null, "해당 이벤트는 적합한 규칙이 없어 기록되지 않았습니다."));
    }
}
