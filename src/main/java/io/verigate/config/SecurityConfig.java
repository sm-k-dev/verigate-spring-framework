package io.verigate.config;

import io.verigate.common.security.ApiErrorWriter;
import io.verigate.common.web.ErrorCode;
import io.verigate.common.security.ApiKeyAuthenticationFilter;
import io.verigate.common.security.RoleBasedSuccessHandler;
import io.verigate.apikey.ApiKeyService;
import io.verigate.common.security.RateLimiter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.config.web.PathPatternRequestMatcherBuilderFactoryBean;

import java.time.Clock;

/**
 * Two independent SecurityFilterChains, matched in @Order:
 * <ol>
 *   <li>{@code /v1/**} — external API. Stateless, no CSRF, X-API-Key (SHA-256 hash lookup) authentication.</li>
 *   <li>everything else — portal / member / admin screens. Form login + HttpSession + CSRF.</li>
 * </ol>
 * Lives in the ROOT context because web.xml's DelegatingFilterProxy looks up "springSecurityFilterChain" there.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    /**
     * Makes requestMatchers("/path") use PathPattern matching. Without it Security 6.x would try to build
     * MvcRequestMatchers, which need the HandlerMappingIntrospector that only exists in the CHILD
     * (DispatcherServlet) context — invisible from this root context.
     */
    @Bean
    PathPatternRequestMatcherBuilderFactoryBean requestMatcherBuilder() {
        return new PathPatternRequestMatcherBuilderFactoryBean();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder(); // {bcrypt}...
    }

    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    @Order(1)
    public SecurityFilterChain apiFilterChain(HttpSecurity http, ApiKeyService apiKeyService,
                                              RateLimiter rateLimiter, ApiErrorWriter errorWriter, Clock clock) throws Exception {
        // NOTE: created with `new`, not as a @Bean — otherwise a servlet container auto-registration
        // (Boot does this) would run it a second time outside the chain.
        ApiKeyAuthenticationFilter apiKeyFilter = new ApiKeyAuthenticationFilter(apiKeyService, rateLimiter, errorWriter, clock);

        http.securityMatcher("/v1/**")
            .csrf(csrf -> csrf.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .requestCache(rc -> rc.disable())
            .addFilterBefore(apiKeyFilter, UsernamePasswordAuthenticationFilter.class)
            .authorizeHttpRequests(auth -> auth.anyRequest().authenticated())
            .exceptionHandling(ex -> ex
                    .authenticationEntryPoint((req, res, e) ->
                            errorWriter.write(req, res, ErrorCode.MISSING_API_KEY,
                                    "X-API-Key 헤더가 필요합니다."))
                    .accessDeniedHandler((req, res, e) ->
                            errorWriter.write(req, res, ErrorCode.INSUFFICIENT_SCOPE,
                                    "이 API Key에는 해당 모듈 스코프가 없습니다.")));
        return http.build();
    }

    @Bean
    @Order(2)
    public SecurityFilterChain webFilterChain(HttpSecurity http,
                                              SecurityContextRepository securityContextRepository) throws Exception {
        http
            .securityContext(sc -> sc.securityContextRepository(securityContextRepository))
            .authorizeHttpRequests(auth -> auth
                    .requestMatchers("/", "/architecture", "/roadmap", "/status",
                            "/auth/login", "/auth/signup", "/resources/**", "/favicon.ico", "/error").permitAll()
                    .requestMatchers("/admin/**").hasRole("PLATFORM_OPS")
                    .anyRequest().authenticated())
            .formLogin(form -> form
                    .loginPage("/auth/login")
                    .loginProcessingUrl("/auth/login")
                    .usernameParameter("email")
                    .passwordParameter("password")
                    .successHandler(new RoleBasedSuccessHandler())
                    .failureUrl("/auth/login?error")
                    .permitAll())
            .logout(logout -> logout
                    .logoutUrl("/auth/logout")
                    .logoutSuccessUrl("/auth/login?logout")
                    .deleteCookies("JSESSIONID"))
            .exceptionHandling(ex -> ex
                    // JSON endpoints used by the portal JS get 401 instead of a 302 to the login page
                    .defaultAuthenticationEntryPointFor(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED),
                            PathPatternRequestMatcher.withDefaults().matcher("/portal/api/**"))
                    .defaultAuthenticationEntryPointFor(new LoginUrlAuthenticationEntryPoint("/auth/login"),
                            PathPatternRequestMatcher.withDefaults().matcher("/**")))
            .headers(h -> h.contentSecurityPolicy(csp -> csp.policyDirectives(
                    "default-src 'self'; "
                    + "script-src 'self' 'unsafe-inline'; "
                    + "style-src 'self' 'unsafe-inline' https://cdn.jsdelivr.net https://fonts.googleapis.com; "
                    + "font-src 'self' https://cdn.jsdelivr.net https://fonts.gstatic.com; "
                    + "img-src 'self' data:; frame-ancestors 'none'")));
        return http.build();
    }
}
