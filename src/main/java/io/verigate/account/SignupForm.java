package io.verigate.account;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Sign-up form posted by /auth (field names match the inputs' name attributes). */
public record SignupForm(
        @NotBlank @Size(max = 60)
        @Pattern(regexp = "^[a-z0-9][a-z0-9-]{1,58}[a-z0-9]$", message = "영문 소문자/숫자/하이픈 3~60자")
        String orgName,
        @NotBlank @Size(max = 50) String displayName,
        @NotBlank @Email @Size(max = 200) String email,
        @NotBlank @Size(min = 10, max = 100, message = "10자 이상") String password,
        @AssertTrue(message = "약관 동의가 필요합니다") boolean agree) {
}
