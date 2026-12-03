package com.infineonbit.sustainablefarm.core.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.cors.CorsUtils;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Access to the modules (ADR 0005, revision of 2026-12-02). For a controller of a module that
 * declares a {@link ModuleRoleCatalog} (its package {@code modules.<module>}):
 *
 * <ul>
 *   <li>{@link PublicEndpoint} on the method: anyone, even without an account;</li>
 *   <li>{@link RequiresModuleRole} on the method or the controller: one of the roles named;</li>
 *   <li>a read (GET, HEAD) marked {@link SharedRead}, or of a shared referential: any signed-in user;</li>
 *   <li>any other read: a role of the module;</li>
 *   <li>a write (POST, PUT, PATCH, DELETE): a role of the module that writes.</li>
 * </ul>
 *
 * <p>A platform admin passes everywhere. A refusal is a 401 (no user) or a 403, answered by the
 * core error handler. Without a {@link CurrentUserProvider} nothing is enforced: the identity
 * module is detached and the application runs with open access.</p>
 */
@Component
public class ModuleRoleInterceptor implements HandlerInterceptor {

    private static final String MODULES_PACKAGE = "com.infineonbit.sustainablefarm.modules.";
    private static final Set<String> READ_METHODS = Set.of("GET", "HEAD");

    private final ObjectProvider<CurrentUserProvider> currentUserProvider;
    private final ObjectProvider<ModuleRoleCatalog> catalogProvider;
    private volatile Map<String, ModuleRoleCatalog> catalogs;

    public ModuleRoleInterceptor(ObjectProvider<CurrentUserProvider> currentUserProvider,
            ObjectProvider<ModuleRoleCatalog> catalogProvider) {
        this.currentUserProvider = currentUserProvider;
        this.catalogProvider = catalogProvider;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod method) || CorsUtils.isPreFlightRequest(request)) {
            return true;
        }
        CurrentUserProvider provider = currentUserProvider.getIfAvailable();
        if (provider == null || method.hasMethodAnnotation(PublicEndpoint.class)) {
            return true;
        }
        RequiresModuleRole required = method.getMethodAnnotation(RequiresModuleRole.class);
        if (required == null) {
            required = method.getBeanType().getAnnotation(RequiresModuleRole.class);
        }
        ModuleRoleCatalog catalog = moduleOf(method.getBeanType()).map(catalogs()::get).orElse(null);
        if (required == null && catalog == null) {
            return true;
        }
        CurrentUser user = provider.current()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sign in to continue."));
        if (user.platformAdmin()) {
            return true;
        }
        if (required != null) {
            if (!user.hasModuleRole(required.module(), required.value())) {
                throw forbidden("This action needs the role " + String.join(" or ", required.value())
                        + " in " + required.module() + ".");
            }
            return true;
        }
        String module = catalog.module();
        boolean read = READ_METHODS.contains(request.getMethod());
        if (read && (catalog.sharedReads() || method.hasMethodAnnotation(SharedRead.class))) {
            return true;
        }
        Optional<String> role = user.roleIn(module);
        if (role.isEmpty()) {
            throw forbidden("You have no access to the module " + module + ".");
        }
        if (!read && !catalog.writes(role.get())) {
            throw forbidden("Your role in " + module + " only reads its data.");
        }
        return true;
    }

    /** The module of a controller: the package right under {@code modules}, if any. */
    static Optional<String> moduleOf(Class<?> controller) {
        String name = controller.getName();
        if (!name.startsWith(MODULES_PACKAGE)) {
            return Optional.empty();
        }
        String rest = name.substring(MODULES_PACKAGE.length());
        int dot = rest.indexOf('.');
        return dot <= 0 ? Optional.empty() : Optional.of(rest.substring(0, dot));
    }

    private Map<String, ModuleRoleCatalog> catalogs() {
        Map<String, ModuleRoleCatalog> found = catalogs;
        if (found == null) {
            found = catalogProvider.orderedStream()
                    .collect(Collectors.toUnmodifiableMap(ModuleRoleCatalog::module, Function.identity()));
            catalogs = found;
        }
        return found;
    }

    private static ResponseStatusException forbidden(String message) {
        return new ResponseStatusException(HttpStatus.FORBIDDEN, message);
    }
}
