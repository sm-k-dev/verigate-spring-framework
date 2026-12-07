package io.verigate.common.web;

import io.verigate.common.security.VerigateUser;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** Adds the logged-in user (for the session strip) and the demo password (dev only) to every page model. */
@ControllerAdvice(annotations = Controller.class)
public class GlobalModelAdvice {

    private final boolean demoEnabled;
    private final String demoPassword;

    public GlobalModelAdvice(@Value("${verigate.demo.enabled:false}") boolean demoEnabled,
                             @Value("${verigate.demo.password:}") String demoPassword) {
        this.demoEnabled = demoEnabled;
        this.demoPassword = demoPassword;
    }

    @ModelAttribute("currentUser")
    public VerigateUser currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return (auth != null && auth.getPrincipal() instanceof VerigateUser user) ? user : null;
    }

    @ModelAttribute("demoPassword")
    public String demoPassword() {
        return demoEnabled ? demoPassword : "";
    }
}
