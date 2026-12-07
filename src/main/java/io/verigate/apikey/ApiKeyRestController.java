package io.verigate.apikey;

import io.verigate.common.security.VerigateUser;
import io.verigate.common.tenant.TenantContext;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Session-authenticated JSON API behind the portal's "API Key 관리" screens (CSRF header required). */
@RestController
@RequestMapping("/portal/api/keys")
@PreAuthorize("hasAnyRole('ORG_ADMIN','DEVELOPER','PLATFORM_OPS')")
public class ApiKeyRestController {

    private final ApiKeyService apiKeyService;

    public ApiKeyRestController(ApiKeyService apiKeyService) {
        this.apiKeyService = apiKeyService;
    }

    @GetMapping
    public List<ApiKeyView> list() {
        return apiKeyService.list(TenantContext.require());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public IssuedKey issue(@Valid @RequestBody IssueKeyRequest req, @AuthenticationPrincipal VerigateUser user) {
        return apiKeyService.issue(TenantContext.require(), user.getEmail(), req.name(), req.env(),
                req.ratePerMinute(), req.scopes());
    }

    @PostMapping("/{id}/revoke")
    public ApiKeyView revoke(@PathVariable long id, @AuthenticationPrincipal VerigateUser user) {
        return apiKeyService.revoke(TenantContext.require(), user.getEmail(), id);
    }

    @PostMapping("/{id}/rotate")
    public IssuedKey rotate(@PathVariable long id, @AuthenticationPrincipal VerigateUser user) {
        return apiKeyService.rotate(TenantContext.require(), user.getEmail(), id);
    }
}
