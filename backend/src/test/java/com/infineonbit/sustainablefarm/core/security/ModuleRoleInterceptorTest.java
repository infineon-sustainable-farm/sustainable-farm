package com.infineonbit.sustainablefarm.core.security;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** {@link RequiresModuleRole} is enforced with a current user provider, and skipped without one. */
class ModuleRoleInterceptorTest {

    static class Controller {
        @RequiresModuleRole(module = "machinery")
        public void write() {
        }

        public void read() {
        }
    }

    private static HandlerMethod handler(String name) throws NoSuchMethodException {
        return new HandlerMethod(new Controller(), Controller.class.getMethod(name));
    }

    @SuppressWarnings("unchecked")
    private static ModuleRoleInterceptor interceptor(CurrentUserProvider provider) {
        ObjectProvider<CurrentUserProvider> objectProvider = mock(ObjectProvider.class);
        when(objectProvider.getIfAvailable()).thenReturn(provider);
        return new ModuleRoleInterceptor(objectProvider);
    }

    private static boolean call(ModuleRoleInterceptor interceptor, String method) throws Exception {
        return interceptor.preHandle(new MockHttpServletRequest(), new MockHttpServletResponse(), handler(method));
    }

    private static CurrentUser user(boolean admin, Map<String, Set<String>> roles) {
        return new CurrentUser(1L, 2L, "Test", admin, roles);
    }

    @Test
    void withoutProvider_nothingIsEnforced() throws Exception {
        assertThat(call(interceptor(null), "write")).isTrue();
    }

    @Test
    void theRoleOfTheModule_isRequired_andAnAdminAlwaysPasses() throws Exception {
        assertThat(call(interceptor(() -> Optional.of(user(false, Map.of("machinery", Set.of("EDITOR"))))), "write")).isTrue();
        assertThat(call(interceptor(() -> Optional.of(user(true, Map.of()))), "write")).isTrue();
        assertThat(call(interceptor(() -> Optional.of(user(false, Map.of("plants", Set.of("EDITOR"))))), "read")).isTrue();

        assertThatThrownBy(() -> call(interceptor(() -> Optional.of(user(false, Map.of("plants", Set.of("EDITOR"))))), "write"))
                .isInstanceOf(ResponseStatusException.class).hasMessageContaining("403");
        assertThatThrownBy(() -> call(interceptor(Optional::empty), "write"))
                .isInstanceOf(ResponseStatusException.class).hasMessageContaining("401");
    }
}
