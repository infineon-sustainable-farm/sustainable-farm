package com.infineonbit.sustainablefarm.modules.sitesecurity.config;

import com.infineonbit.sustainablefarm.modules.sitesecurity.service.SiteSecurityAuthorizationService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.cors.CorsUtils;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Optional;
import java.util.Set;

/**
 * Access control for the Site Security API. The caller is supplied by the platform identity
 * adapter and its operator role is read again on every request. Any method that is not a read
 * requires ADMIN, so new write endpoints are protected by default. It fails closed.
 *
 * <p>A refusal is thrown as a {@link ResponseStatusException}: the core handler answers it in the
 * common error format (401 without an identity, 403 without the role or permission).</p>
 */
@Component
public class SiteSecurityAccessInterceptor implements HandlerInterceptor {

    public static final String ROLE_ATTRIBUTE = "siteSecurityRole";
    public static final String PRINCIPAL_ATTRIBUTE = "siteSecurityPrincipal";

    private static final Logger log = LoggerFactory.getLogger(SiteSecurityAccessInterceptor.class);
    private static final Set<String> READ_METHODS = Set.of("GET", "HEAD", "OPTIONS");

    private final ObjectProvider<SiteSecurityAuthorizationService> authorizationService;

    public SiteSecurityAccessInterceptor(ObjectProvider<SiteSecurityAuthorizationService> authorizationService) {
        this.authorizationService = authorizationService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (CorsUtils.isPreFlightRequest(request)) {
            return true;
        }
        SiteSecurityAuthorizationService service = authorizationService.getIfAvailable();
        Optional<SiteSecurityPrincipal> caller = service == null ? Optional.empty() : service.currentPrincipal();
        if (caller.isEmpty()) {
            log.warn("Site Security access denied (central identity unavailable): {} {}",
                    request.getMethod(), request.getRequestURI());
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                    "No platform identity is available for Site Security.");
        }
        SiteSecurityPrincipal principal = caller.get();
        if (!isAllowed(principal, request, handler)) {
            log.warn("Site Security access denied ({} role): {} {}",
                    principal.role(), request.getMethod(), request.getRequestURI());
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "This action requires the admin role or a permission you do not have.");
        }
        request.setAttribute(ROLE_ATTRIBUTE, principal.role());
        request.setAttribute(PRINCIPAL_ATTRIBUTE, principal);
        return true;
    }

    static boolean isAllowed(SiteSecurityPrincipal principal, HttpServletRequest request, Object handler) {
        if (principal.isAdmin()) {
            return true;
        }
        HandlerMethod method = handler instanceof HandlerMethod found ? found : null;
        if (method == null || method.getBeanType().isAnnotationPresent(AdminOnly.class)) {
            return false;
        }
        if (method.hasMethodAnnotation(AnyAccount.class) || method.getBeanType().isAnnotationPresent(AnyAccount.class)) {
            return true;
        }
        UserPermission permission = method.getMethodAnnotation(UserPermission.class);
        return permission != null && READ_METHODS.contains(request.getMethod()) && principal.can(permission.value());
    }
}
