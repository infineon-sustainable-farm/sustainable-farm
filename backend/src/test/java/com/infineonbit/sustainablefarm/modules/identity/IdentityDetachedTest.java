package com.infineonbit.sustainablefarm.modules.identity;

import com.infineonbit.sustainablefarm.core.security.CurrentUserProvider;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * With {@code app.identity.enabled=false} (the test profile default) the identity module is
 * detached: no sign-in route, no current user, and the API is open as before authentication.
 */
@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
class IdentityDetachedTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ApplicationContext context;

    @Test
    void theApplicationRunsWithOpenAccess() throws Exception {
        assertThat(context.getBeanNamesForType(CurrentUserProvider.class)).isEmpty();
        mockMvc.perform(get("/api/auth/status")).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/machinery/equipment")).andExpect(status().isOk());
        mockMvc.perform(post("/api/auth/login").contentType("application/json").content("{}"))
                .andExpect(status().isNotFound());
    }
}
