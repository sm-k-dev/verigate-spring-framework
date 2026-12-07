package io.verigate.common.security;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
import org.springframework.security.web.savedrequest.HttpSessionRequestCache;

import java.io.IOException;

/** After login: go back to the page that required login, otherwise PLATFORM_OPS → /admin, others → /portal. */
public class RoleBasedSuccessHandler extends SavedRequestAwareAuthenticationSuccessHandler {

    private final HttpSessionRequestCache requestCache = new HttpSessionRequestCache();

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws ServletException, IOException {
        if (requestCache.getRequest(request, response) == null) {
            boolean ops = authentication.getAuthorities().stream()
                    .anyMatch(a -> "ROLE_PLATFORM_OPS".equals(a.getAuthority()));
            getRedirectStrategy().sendRedirect(request, response, ops ? "/admin" : "/portal");
            return;
        }
        super.onAuthenticationSuccess(request, response, authentication);
    }
}
