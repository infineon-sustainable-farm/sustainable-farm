package com.infineonbit.sustainablefarm.core.security;

import com.infineonbit.sustainablefarm.modules.accesstest.AccessTestController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * The default rule of {@link ModuleRoleInterceptor} (ADR 0005): a role to read a module, a role that
 * writes to write, {@link SharedRead} and shared referentials open to every signed-in user,
 * {@link RequiresModuleRole} first, an admin everywhere, and nothing without a provider.
 */
class ModuleRoleInterceptorTest {

    private static final String MODULE = "accesstest";

    private static ModuleRoleCatalog standard() {
        return ModuleRoleCatalog.standard(MODULE);
    }

    private static ModuleRoleCatalog withApprover() {
        return ModuleRoleCatalog.of(MODULE,
                ModuleRole.reader(ModuleRoleCatalog.VIEWER, "read"),
                ModuleRole.writer(ModuleRoleCatalog.EDITOR, "write"),
                ModuleRole.writer("APPROVER", "approve"));
    }

    @SuppressWarnings("unchecked")
    private static ModuleRoleInterceptor interceptor(CurrentUserProvider provider, ModuleRoleCatalog... catalogs) {
        ObjectProvider<CurrentUserProvider> users = mock(ObjectProvider.class);
        when(users.getIfAvailable()).thenReturn(provider);
        ObjectProvider<ModuleRoleCatalog> catalogProvider = mock(ObjectProvider.class);
        when(catalogProvider.orderedStream()).thenAnswer(invocation -> Stream.of(catalogs));
        return new ModuleRoleInterceptor(users, catalogProvider);
    }

    private static boolean call(ModuleRoleInterceptor interceptor, String httpMethod, String handler) throws Exception {
        HandlerMethod method = new HandlerMethod(new AccessTestController(), AccessTestController.class.getMethod(handler));
        return interceptor.preHandle(new MockHttpServletRequest(httpMethod, "/api/accesstest"),
                new MockHttpServletResponse(), method);
    }

    private static CurrentUserProvider signedIn(boolean admin, Map<String, String> roles) {
        return () -> Optional.of(new CurrentUser(1L, 2L, "Test", admin, roles));
    }

    private static void refused(ModuleRoleInterceptor interceptor, String httpMethod, String handler, String status) {
        assertThatThrownBy(() -> call(interceptor, httpMethod, handler))
                .isInstanceOf(ResponseStatusException.class).hasMessageContaining(status);
    }

    @Test
    void withoutProvider_nothingIsEnforced() throws Exception {
        ModuleRoleInterceptor open = interceptor(null, standard());
        assertThat(call(open, "GET", "list")).isTrue();
        assertThat(call(open, "POST", "create")).isTrue();
        assertThat(call(open, "POST", "approve")).isTrue();
    }

    @Test
    void readingNeedsARoleOfTheModule() throws Exception {
        refused(interceptor(signedIn(false, Map.of()), standard()), "GET", "list", "403");
        refused(interceptor(signedIn(false, Map.of("plants", "EDITOR")), standard()), "GET", "list", "403");
        assertThat(call(interceptor(signedIn(false, Map.of(MODULE, "VIEWER")), standard()), "GET", "list")).isTrue();
        refused(interceptor(Optional::empty, standard()), "GET", "list", "401");
    }

    @Test
    void writingNeedsARoleThatWrites() throws Exception {
        refused(interceptor(signedIn(false, Map.of(MODULE, "VIEWER")), standard()), "POST", "create", "403");
        refused(interceptor(signedIn(false, Map.of(MODULE, "VIEWER")), standard()), "DELETE", "create", "403");
        assertThat(call(interceptor(signedIn(false, Map.of(MODULE, "EDITOR")), standard()), "POST", "create")).isTrue();
        assertThat(call(interceptor(signedIn(false, Map.of(MODULE, "EDITOR")), standard()), "PATCH", "create")).isTrue();
    }

    @Test
    void sharedReads_areOpenToEverySignedInUser_butOnlyForReading() throws Exception {
        assertThat(call(interceptor(signedIn(false, Map.of()), standard()), "GET", "pickList")).isTrue();
        refused(interceptor(Optional::empty, standard()), "GET", "pickList", "401");

        ModuleRoleCatalog referential = ModuleRoleCatalog.sharedReferential(MODULE);
        assertThat(call(interceptor(signedIn(false, Map.of()), referential), "GET", "list")).isTrue();
        refused(interceptor(signedIn(false, Map.of()), referential), "POST", "create", "403");
        refused(interceptor(signedIn(false, Map.of(MODULE, "VIEWER")), referential), "POST", "create", "403");
        assertThat(call(interceptor(signedIn(false, Map.of(MODULE, "EDITOR")), referential), "POST", "create")).isTrue();
    }

    @Test
    void anExplicitRole_replacesTheDefaultRule() throws Exception {
        refused(interceptor(signedIn(false, Map.of(MODULE, "EDITOR")), withApprover()), "POST", "approve", "403");
        assertThat(call(interceptor(signedIn(false, Map.of(MODULE, "APPROVER")), withApprover()), "POST", "approve")).isTrue();
    }

    @Test
    void aPlatformAdmin_passesEverywhere() throws Exception {
        ModuleRoleInterceptor admin = interceptor(signedIn(true, Map.of()), withApprover());
        assertThat(call(admin, "GET", "list")).isTrue();
        assertThat(call(admin, "POST", "create")).isTrue();
        assertThat(call(admin, "POST", "approve")).isTrue();
    }

    @Test
    void aModuleWithoutCatalog_isNotConcerned() throws Exception {
        assertThat(call(interceptor(signedIn(false, Map.of())), "POST", "create")).isTrue();
    }

    @Test
    void theModuleOfAController_isItsPackageUnderModules() {
        assertThat(ModuleRoleInterceptor.moduleOf(AccessTestController.class)).contains(MODULE);
        assertThat(ModuleRoleInterceptor.moduleOf(ModuleRoleInterceptorTest.class)).isEmpty();
    }
}
