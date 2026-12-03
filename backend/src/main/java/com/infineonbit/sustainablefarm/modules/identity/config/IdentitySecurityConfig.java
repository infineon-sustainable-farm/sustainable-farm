package com.infineonbit.sustainablefarm.modules.identity.config;

import com.infineonbit.sustainablefarm.modules.identity.entity.GlobalRole;
import com.infineonbit.sustainablefarm.modules.identity.entity.UserAccount;
import com.infineonbit.sustainablefarm.modules.identity.repository.UserAccountRepository;
import com.infineonbit.sustainablefarm.modules.identity.service.IdentityCurrentUserProvider;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextHolderFilter;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

/**
 * HTTP security while the identity module is enabled (ADR 0005). It takes precedence over the open
 * chain of {@code core.config.SecurityConfig}, which answers again as soon as this module is
 * disabled or removed.
 *
 * <ul>
 *   <li>Server session (Spring Session JDBC, table {@code spring_session}), cookie {@code SF_SESSION}
 *       ({@code HttpOnly}, {@code SameSite=Lax}, {@code Secure} outside development).</li>
 *   <li>CSRF for a single-page application: token in the {@code XSRF-TOKEN} cookie, sent back in
 *       the {@code X-XSRF-TOKEN} header (axios does it on the same origin).</li>
 *   <li>Open routes: sign-in, invitation, password reset, the auth status, the health check, the
 *       routes a module marks {@code @PublicEndpoint}, and the API docs when
 *       {@code app.identity.public-api-docs=true}. The account and role admin API is
 *       for platform admins; everything else needs a signed-in user. No redirect: 401 and 403.</li>
 * </ul>
 */
@Configuration
@IdentityEnabled
public class IdentitySecurityConfig {

    static final String ROLE_PREFIX = "ROLE_";

    @Bean
    @Order(1)
    public SecurityFilterChain identitySecurityFilterChain(HttpSecurity http, UserAccountRepository accounts,
            SecurityContextRepository securityContextRepository,
            @Qualifier("requestMappingHandlerMapping") RequestMappingHandlerMapping handlerMappings,
            @Value("${app.identity.public-api-docs:false}") boolean publicApiDocs) throws Exception {
        http
            .securityMatcher("/**")
            .csrf(csrf -> csrf.spa())
            .formLogin(AbstractHttpConfigurer::disable)
            .httpBasic(AbstractHttpConfigurer::disable)
            .logout(AbstractHttpConfigurer::disable)
            .securityContext(context -> context.securityContextRepository(securityContextRepository))
            .exceptionHandling(errors -> errors.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
            .authorizeHttpRequests(auth -> {
                auth.requestMatchers(HttpMethod.GET, "/api/auth/status").permitAll()
                    .requestMatchers(HttpMethod.POST, "/api/auth/login", "/api/auth/invitations/accept",
                            "/api/auth/password-reset", "/api/auth/password-reset/confirm").permitAll()
                    .requestMatchers("/actuator/health", "/actuator/health/**", "/error").permitAll()
                    .requestMatchers(new PublicEndpointMatcher(handlerMappings)).permitAll();
                if (publicApiDocs) {
                    auth.requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/api-docs", "/api-docs/**").permitAll();
                }
                auth.requestMatchers("/api/identity/accounts", "/api/identity/accounts/**", "/api/identity/people", "/api/identity/people/**",
                            "/api/identity/users", "/api/identity/users/**")
                        .hasRole(GlobalRole.PLATFORM_ADMIN.name())
                    .anyRequest().authenticated();
            })
            .addFilterAfter(new AccountStatusFilter(accounts, securityContextRepository), SecurityContextHolderFilter.class)
            .addFilterAfter(new CsrfCookieFilter(), CsrfFilter.class);
        return http.build();
    }

    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    /** BCrypt today, behind a delegating encoder: a stronger algorithm can replace it without a migration. */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    /** The authentication of a signed-in account: the account id as principal, its global role as authority. */
    public static Authentication authenticationOf(UserAccount account) {
        return UsernamePasswordAuthenticationToken.authenticated(account.getId(), null,
                List.of(new SimpleGrantedAuthority(ROLE_PREFIX + account.getGlobalRole().name())));
    }

    /**
     * Reads the account of the session on every request: a disabled account is signed out at once,
     * and a changed global role applies without signing in again.
     */
    static final class AccountStatusFilter extends OncePerRequestFilter {

        private final UserAccountRepository accounts;
        private final SecurityContextRepository securityContextRepository;

        AccountStatusFilter(UserAccountRepository accounts, SecurityContextRepository securityContextRepository) {
            this.accounts = accounts;
            this.securityContextRepository = securityContextRepository;
        }

        @Override
        protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
                throws ServletException, IOException {
            Optional<Long> accountId = IdentityCurrentUserProvider.currentAccountId();
            if (accountId.isPresent()) {
                Optional<UserAccount> account = accounts.findById(accountId.get()).filter(UserAccount::isActive);
                if (account.isEmpty()) {
                    SecurityContextHolder.clearContext();
                    HttpSession session = request.getSession(false);
                    if (session != null) {
                        session.invalidate();
                    }
                } else if (!hasRole(account.get())) {
                    SecurityContext context = SecurityContextHolder.createEmptyContext();
                    context.setAuthentication(authenticationOf(account.get()));
                    SecurityContextHolder.setContext(context);
                    securityContextRepository.saveContext(context, request, response);
                }
            }
            chain.doFilter(request, response);
        }

        private static boolean hasRole(UserAccount account) {
            Authentication current = SecurityContextHolder.getContext().getAuthentication();
            String expected = ROLE_PREFIX + account.getGlobalRole().name();
            return current.getAuthorities().stream().anyMatch(a -> expected.equals(a.getAuthority()));
        }
    }

    /** Loads the CSRF token on every request, so that its cookie is always there for the frontend. */
    static final class CsrfCookieFilter extends OncePerRequestFilter {

        @Override
        protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
                throws ServletException, IOException {
            CsrfToken token = (CsrfToken) request.getAttribute(CsrfToken.class.getName());
            if (token != null) {
                token.getToken();
            }
            chain.doFilter(request, response);
        }
    }
}
