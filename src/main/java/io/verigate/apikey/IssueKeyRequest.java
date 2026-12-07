package io.verigate.apikey;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

public record IssueKeyRequest(
        @Size(max = 100) String name,
        @Pattern(regexp = "live|test") String env,
        @Min(1) @Max(6000) int ratePerMinute,
        @NotEmpty List<@Pattern(regexp = ApiKeyService.SCOPE_REGEX) String> scopes) {
}
