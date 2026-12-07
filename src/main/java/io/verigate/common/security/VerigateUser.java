package io.verigate.common.security;

import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.io.Serial;
import java.io.Serializable;
import java.util.Collection;
import java.util.List;

/** Portal session principal (stored in HttpSession, so it must be Serializable). */
public class VerigateUser implements UserDetails, CredentialsContainer, TenantAware, Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final long accountId;
    private final String email;
    private String passwordHash;
    private final String displayName;
    private final String title;
    private final String role;
    private final String tenantId;
    private final String orgName;
    private final String plan;
    private final boolean enabled;

    public VerigateUser(long accountId, String email, String passwordHash, String displayName, String title,
                        String role, String tenantId, String orgName, String plan, boolean enabled) {
        this.accountId = accountId;
        this.email = email;
        this.passwordHash = passwordHash;
        this.displayName = displayName;
        this.title = title;
        this.role = role;
        this.tenantId = tenantId;
        this.orgName = orgName;
        this.plan = plan;
        this.enabled = enabled;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role));
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }

    @Override
    public void eraseCredentials() {
        this.passwordHash = null;
    }

    public long getAccountId() { return accountId; }
    public String getEmail() { return email; }
    public String getDisplayName() { return displayName; }
    public String getTitle() { return title; }
    public String getRole() { return role; }
    @Override
    public String getTenantId() { return tenantId; }
    public String getOrgName() { return orgName; }
    public String getPlan() { return plan; }
}
