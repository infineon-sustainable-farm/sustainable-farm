package com.infineonbit.sustainablefarm.core.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Optional;

/**
 * Enforces {@link RequiresModuleRole} on controller methods. A refusal is a 401 (no user) or a
 * 403 (missing role), answered by the core error handler. Without a {@link CurrentUserProvider}
 * nothing is enforced: the identity module is detached.
 */
@Component
public class ModuleRoleInterceptor implements HandlerInterceptor {

    private final ObjectProvider<CurrentUserProvider> currentUserProvider;

    public ModuleRoleInterceptor(ObjectProvider<CurrentUserProvider> currentUserProvider) {
        this.currentUserProvider = currentUserProvider;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod method)) {
            return true;
        }
        RequiresModuleRole required = method.getMethodAnnotation(RequiresModuleRole.class);
        if (required == null) {
            required = method.getBeanType().getAnnotation(RequiresModuleRole.class);
        }
        CurrentUserProvider provider = currentUserProvider.getIfAvailable();
        if (required == null || provider == null) {
            return true;
        }
        Optional<CurrentUser> user = provider.current();
        if (user.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sign in to continue.");
        }
        if (!user.get().hasModuleRole(required.module(), required.value())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "This action needs the role " + String.join(" or ", required.value()) + " in " + required.module() + ".");
        }
        return true;
    }
}
