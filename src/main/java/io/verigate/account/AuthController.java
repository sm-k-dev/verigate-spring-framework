package io.verigate.account;

import io.verigate.common.security.AccountUserDetailsService;
import io.verigate.common.web.ApiException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.stream.Collectors;

/**
 * /auth/login (GET) renders the page; the POST is processed by Spring Security's UsernamePasswordAuthenticationFilter.
 * /auth/signup creates tenant + account + starter key, then signs the new user in programmatically.
 */
@Controller
@RequestMapping("/auth")
public class AuthController {

    private final SignupService signupService;
    private final AccountUserDetailsService userDetailsService;
    private final SecurityContextRepository securityContextRepository;

    public AuthController(SignupService signupService, AccountUserDetailsService userDetailsService,
                          SecurityContextRepository securityContextRepository) {
        this.signupService = signupService;
        this.userDetailsService = userDetailsService;
        this.securityContextRepository = securityContextRepository;
    }

    @GetMapping("/login")
    public String login() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken)) {
            return "redirect:/portal";
        }
        return "auth";
    }

    @PostMapping("/signup")
    public String signup(@Valid @ModelAttribute SignupForm form, BindingResult binding, Model model,
                         HttpServletRequest request, HttpServletResponse response, RedirectAttributes redirect) {
        if (binding.hasErrors()) {
            model.addAttribute("signupError", binding.getFieldErrors().stream()
                    .map(fe -> fe.getField() + ": " + fe.getDefaultMessage())
                    .collect(Collectors.joining(" / ")));
            model.addAttribute("authMode", "signup");
            return "auth";
        }
        SignupService.SignupResult result;
        try {
            result = signupService.signup(form);
        } catch (ApiException e) {
            model.addAttribute("signupError", e.getMessage());
            model.addAttribute("authMode", "signup");
            return "auth";
        }

        // programmatic login: new session id (fixation protection) + persist the SecurityContext in the session
        request.getSession(true);
        request.changeSessionId();
        UserDetails user = userDetailsService.loadUserByUsername(result.email());
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(user, null, user.getAuthorities()));
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, request, response);

        redirect.addFlashAttribute("flashKey", result.starterKey().rawKey());
        redirect.addFlashAttribute("flashToast",
                "조직 [" + form.orgName() + "](" + result.tenantId() + ") 생성 및 스타터 API Key 발급 완료!");
        return "redirect:/portal?tab=keys";
    }
}
