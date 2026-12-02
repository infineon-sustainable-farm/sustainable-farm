package com.infineonbit.sustainablefarm.modules.identity;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.infineonbit.sustainablefarm.modules.identity.entity.GlobalRole;
import com.infineonbit.sustainablefarm.modules.identity.repository.UserAccountRepository;
import com.infineonbit.sustainablefarm.modules.identity.service.AccountService;
import com.infineonbit.sustainablefarm.modules.staff.api.PersonDetails;
import com.infineonbit.sustainablefarm.modules.staff.api.PersonDirectory;
import com.infineonbit.sustainablefarm.modules.staff.api.PersonDto;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Sign-in, sessions, CSRF, password links, the admin API and module roles, with identity enabled (ADR 0005). */
@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
@TestPropertySource(properties = "app.identity.enabled=true")
class IdentityApiTest {

    /** A password of the test accounts, random for each run. */
    private static final String PASSWORD = UUID.randomUUID() + "-Test";

    @Autowired private MockMvc mockMvc;
    @Autowired private PersonDirectory people;
    @Autowired private AccountService accounts;
    @Autowired private UserAccountRepository accountRepository;
    private final ObjectMapper json = new ObjectMapper();

    private PersonDto person(String name) {
        String email = name.toLowerCase().replace(' ', '.') + "." + UUID.randomUUID().toString().substring(0, 8) + "@example.test";
        return people.create(new PersonDetails(name, email, null, true));
    }

    private PersonDto account(String name, GlobalRole role) {
        PersonDto person = person(name);
        accounts.createDemoAccount(person, role, PASSWORD);
        return person;
    }

    @Test
    void theApiNeedsASession_andSignInOpensOne() throws Exception {
        PersonDto member = account("Awa Member", GlobalRole.MEMBER);
        TestBrowser browser = new TestBrowser(mockMvc);

        browser.get("/api/auth/status").andExpect(status().isOk()).andExpect(jsonPath("$.enabled").value(true));
        browser.get("/api/machinery/equipment").andExpect(status().isUnauthorized());
        browser.get("/api/me").andExpect(status().isUnauthorized());

        browser.signIn(member.email().toUpperCase(), PASSWORD).andExpect(status().isOk())
                .andExpect(jsonPath("$.personId").value(member.id()))
                .andExpect(jsonPath("$.fullName").value("Awa Member"))
                .andExpect(jsonPath("$.globalRole").value("MEMBER"));
        browser.get("/api/machinery/equipment").andExpect(status().isOk());
        browser.get("/api/me").andExpect(status().isOk()).andExpect(jsonPath("$.email").value(member.email()));

        browser.post("/api/auth/logout", null).andExpect(status().isNoContent());
        browser.get("/api/me").andExpect(status().isUnauthorized());
    }

    @Test
    void aWriteWithoutTheCsrfToken_isRefused() throws Exception {
        PersonDto member = account("Bintou Csrf", GlobalRole.MEMBER);
        TestBrowser browser = new TestBrowser(mockMvc);
        browser.signIn(member.email(), PASSWORD).andExpect(status().isOk());

        browser.postWithoutCsrf("/api/auth/logout", "{}").andExpect(status().isForbidden());
        browser.post("/api/auth/logout", null).andExpect(status().isNoContent());
    }

    @Test
    void aWrongPassword_isRefused_andFiveFailuresLockTheAccount() throws Exception {
        PersonDto member = account("Chantal Lock", GlobalRole.MEMBER);
        TestBrowser browser = new TestBrowser(mockMvc);

        browser.signIn("nobody@example.test", PASSWORD).andExpect(status().isUnauthorized());
        for (int i = 0; i < 5; i++) {
            browser.signIn(member.email(), "not-the-right-password").andExpect(status().isUnauthorized());
        }
        browser.signIn(member.email(), PASSWORD).andExpect(status().isUnauthorized());
        assertThat(accountRepository.findByPersonId(member.id()).orElseThrow().getLockedUntil()).isNotNull();
    }

    @Test
    void anInvitation_letsThePersonChooseAPassword_once() throws Exception {
        PersonDto admin = account("Daouda Admin", GlobalRole.PLATFORM_ADMIN);
        PersonDto invited = person("Esther Invited");
        TestBrowser adminBrowser = new TestBrowser(mockMvc);
        adminBrowser.signIn(admin.email(), PASSWORD).andExpect(status().isOk());

        String body = adminBrowser.post("/api/identity/accounts/invitations", "{\"personId\":" + invited.id() + "}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.account.status").value("INVITED"))
                .andExpect(jsonPath("$.emailSent").value(false))
                .andReturn().getResponse().getContentAsString();
        String token = json.readTree(body).get("linkPath").asText().replace("/accept-invitation?token=", "");

        TestBrowser invitedBrowser = new TestBrowser(mockMvc);
        invitedBrowser.signIn(invited.email(), PASSWORD).andExpect(status().isUnauthorized());
        invitedBrowser.post("/api/auth/invitations/accept", "{\"token\":\"" + token + "\",\"password\":\"short\"}")
                .andExpect(status().isBadRequest());
        invitedBrowser.post("/api/auth/invitations/accept", "{\"token\":\"" + token + "\",\"password\":\"" + PASSWORD + "\"}")
                .andExpect(status().isNoContent());
        invitedBrowser.post("/api/auth/invitations/accept", "{\"token\":\"" + token + "\",\"password\":\"" + PASSWORD + "\"}")
                .andExpect(status().isBadRequest());
        invitedBrowser.signIn(invited.email(), PASSWORD).andExpect(status().isOk());
    }

    @Test
    void aResetLink_changesThePassword_andTheOldOneStopsWorking() throws Exception {
        PersonDto admin = account("Fanta Admin", GlobalRole.PLATFORM_ADMIN);
        PersonDto member = account("Gaston Reset", GlobalRole.MEMBER);
        Long accountId = accountRepository.findByPersonId(member.id()).orElseThrow().getId();
        TestBrowser adminBrowser = new TestBrowser(mockMvc);
        adminBrowser.signIn(admin.email(), PASSWORD).andExpect(status().isOk());

        String body = adminBrowser.post("/api/identity/accounts/" + accountId + "/password-reset-link", null)
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String token = json.readTree(body).get("linkPath").asText().replace("/reset-password?token=", "");

        TestBrowser browser = new TestBrowser(mockMvc);
        browser.post("/api/auth/password-reset", "{\"email\":\"unknown@example.test\"}").andExpect(status().isAccepted());
        browser.post("/api/auth/password-reset/confirm", "{\"token\":\"" + token + "\",\"password\":\"another-long-pass-2026\"}")
                .andExpect(status().isNoContent());
        browser.signIn(member.email(), PASSWORD).andExpect(status().isUnauthorized());
        browser.signIn(member.email(), "another-long-pass-2026").andExpect(status().isOk());
    }

    @Test
    void theAdminApi_isForPlatformAdmins_andADisabledAccountIsSignedOutAtOnce() throws Exception {
        PersonDto admin = account("Hamidou Admin", GlobalRole.PLATFORM_ADMIN);
        PersonDto member = account("Idrissa Member", GlobalRole.MEMBER);
        TestBrowser memberBrowser = new TestBrowser(mockMvc);
        memberBrowser.signIn(member.email(), PASSWORD).andExpect(status().isOk());
        memberBrowser.get("/api/identity/accounts").andExpect(status().isForbidden());
        memberBrowser.get("/api/identity/module-roles").andExpect(status().isOk());

        TestBrowser adminBrowser = new TestBrowser(mockMvc);
        adminBrowser.signIn(admin.email(), PASSWORD).andExpect(status().isOk());
        adminBrowser.get("/api/identity/accounts").andExpect(status().isOk());
        Long memberAccount = accountRepository.findByPersonId(member.id()).orElseThrow().getId();
        Long adminAccount = accountRepository.findByPersonId(admin.id()).orElseThrow().getId();
        adminBrowser.write(HttpMethod.PATCH, "/api/identity/accounts/" + adminAccount, "{\"status\":\"DISABLED\"}")
                .andExpect(status().is(422));
        adminBrowser.write(HttpMethod.PATCH, "/api/identity/accounts/" + memberAccount, "{\"status\":\"DISABLED\"}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("DISABLED"));

        memberBrowser.get("/api/me").andExpect(status().isUnauthorized());
    }

    @Test
    void moduleRoles_areGrantedFromTheCatalogs_oneByModule_andReadInMe() throws Exception {
        PersonDto admin = account("Josiane Admin", GlobalRole.PLATFORM_ADMIN);
        PersonDto member = account("Karim Editor", GlobalRole.MEMBER);
        TestBrowser adminBrowser = new TestBrowser(mockMvc);
        adminBrowser.signIn(admin.email(), PASSWORD).andExpect(status().isOk())
                .andExpect(jsonPath("$.moduleAccess.machinery.writes").value(true));

        JsonNode catalogs = json.readTree(adminBrowser.get("/api/identity/module-roles").andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString());
        assertThat(catalogs.findValuesAsText("module")).contains("machinery", "cropstorage", "sitesecurity", "farm");

        adminBrowser.write(HttpMethod.PUT, "/api/identity/people/" + member.id() + "/module-roles/machinery",
                        "{\"role\":\"VIEWER\"}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.moduleRoles.machinery").value("VIEWER"));
        adminBrowser.write(HttpMethod.PUT, "/api/identity/people/" + member.id() + "/module-roles/machinery",
                        "{\"role\":\"EDITOR\"}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.moduleRoles.machinery").value("EDITOR"));
        adminBrowser.write(HttpMethod.PUT, "/api/identity/people/" + member.id() + "/module-roles/machinery",
                        "{\"role\":\"OWNER\"}")
                .andExpect(status().isBadRequest());
        adminBrowser.write(HttpMethod.PUT, "/api/identity/people/" + member.id() + "/module-roles/nomodule",
                        "{\"role\":\"EDITOR\"}")
                .andExpect(status().isBadRequest());
        adminBrowser.get("/api/identity/people?q=Karim Editor").andExpect(status().isOk())
                .andExpect(jsonPath("$[0].personId").value(member.id()))
                .andExpect(jsonPath("$[0].account.status").value("ACTIVE"))
                .andExpect(jsonPath("$[0].moduleRoles.machinery").value("EDITOR"));

        TestBrowser memberBrowser = new TestBrowser(mockMvc);
        memberBrowser.signIn(member.email(), PASSWORD).andExpect(status().isOk())
                .andExpect(jsonPath("$.moduleAccess.machinery.role").value("EDITOR"))
                .andExpect(jsonPath("$.moduleAccess.machinery.writes").value(true))
                .andExpect(jsonPath("$.moduleAccess.plants").doesNotExist());
        memberBrowser.get("/api/identity/people").andExpect(status().isForbidden());

        adminBrowser.write(HttpMethod.PUT, "/api/identity/people/" + member.id() + "/module-roles/machinery", "{\"role\":null}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.moduleRoles.machinery").doesNotExist());
        memberBrowser.get("/api/me").andExpect(status().isOk()).andExpect(jsonPath("$.moduleAccess.machinery").doesNotExist());
    }

    @Test
    void theModules_followTheRoles_readWithAnyRole_writeWithARoleThatWrites() throws Exception {
        PersonDto admin = account("Lamine Admin", GlobalRole.PLATFORM_ADMIN);
        PersonDto member = account("Mamadou Member", GlobalRole.MEMBER);
        TestBrowser adminBrowser = new TestBrowser(mockMvc);
        adminBrowser.signIn(admin.email(), PASSWORD).andExpect(status().isOk());
        TestBrowser browser = new TestBrowser(mockMvc);
        browser.signIn(member.email(), PASSWORD).andExpect(status().isOk());

        // No role: the module is closed, its shared lists and the shared referentials stay readable.
        browser.get("/api/machinery/spare-parts").andExpect(status().isForbidden());
        browser.get("/api/machinery/equipment").andExpect(status().isOk());
        browser.get("/api/plants/variety-references").andExpect(status().isOk());
        browser.get("/api/farm/farms").andExpect(status().isOk());
        browser.post("/api/farm/farms", "{}").andExpect(status().isForbidden());

        // VIEWER reads and does not write.
        adminBrowser.write(HttpMethod.PUT, "/api/identity/people/" + member.id() + "/module-roles/machinery", "{\"role\":\"VIEWER\"}")
                .andExpect(status().isOk());
        browser.get("/api/machinery/spare-parts").andExpect(status().isOk());
        browser.post("/api/machinery/equipment", "{}").andExpect(status().isForbidden());

        // EDITOR writes: the request reaches the controller (and fails its validation here).
        adminBrowser.write(HttpMethod.PUT, "/api/identity/people/" + member.id() + "/module-roles/machinery", "{\"role\":\"EDITOR\"}")
                .andExpect(status().isOk());
        browser.post("/api/machinery/equipment", "{}").andExpect(status().isBadRequest());

        // The platform admin enters every module.
        adminBrowser.get("/api/machinery/spare-parts").andExpect(status().isOk());
    }

    @Test
    void siteSecurity_takesItsRoleFromThePlatform() throws Exception {
        PersonDto admin = account("Nafissa Admin", GlobalRole.PLATFORM_ADMIN);
        PersonDto member = account("Oumar Guard", GlobalRole.MEMBER);
        TestBrowser adminBrowser = new TestBrowser(mockMvc);
        adminBrowser.signIn(admin.email(), PASSWORD).andExpect(status().isOk());
        adminBrowser.get("/api/site-security/authorization/current").andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("admin"));

        TestBrowser browser = new TestBrowser(mockMvc);
        browser.signIn(member.email(), PASSWORD).andExpect(status().isOk());
        browser.get("/api/site-security/authorization/current").andExpect(status().isForbidden());

        adminBrowser.write(HttpMethod.PUT, "/api/identity/people/" + member.id() + "/module-roles/sitesecurity", "{\"role\":\"USER\"}")
                .andExpect(status().isOk());
        browser.get("/api/site-security/authorization/current").andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("user"));
        browser.get("/api/site-security/zones").andExpect(status().isForbidden());

        adminBrowser.write(HttpMethod.PUT, "/api/identity/people/" + member.id() + "/module-roles/sitesecurity", "{\"role\":\"ADMIN\"}")
                .andExpect(status().isOk());
        browser.get("/api/site-security/zones").andExpect(status().isOk());
    }

    @Test
    void anAdminAddsAUser_createsThePerson_invitesIt_andGivesItsRoles_allOrNothing() throws Exception {
        PersonDto admin = account("Pauline Admin", GlobalRole.PLATFORM_ADMIN);
        TestBrowser adminBrowser = new TestBrowser(mockMvc);
        adminBrowser.signIn(admin.email(), PASSWORD).andExpect(status().isOk());
        String email = "quentin." + UUID.randomUUID().toString().substring(0, 8) + "@example.test";

        // An unknown role: nothing is created.
        adminBrowser.post("/api/identity/users", "{\"fullName\":\"Quentin New\",\"email\":\"" + email
                        + "\",\"moduleRoles\":{\"machinery\":\"OWNER\"}}")
                .andExpect(status().isBadRequest());
        assertThat(people.findByEmail(email)).isEmpty();

        String body = adminBrowser.post("/api/identity/users", "{\"fullName\":\"Quentin New\",\"email\":\"" + email.toUpperCase()
                        + "\",\"moduleRoles\":{\"machinery\":\"EDITOR\",\"plants\":\"VIEWER\"}}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.account.status").value("INVITED"))
                .andExpect(jsonPath("$.account.fullName").value("Quentin New"))
                .andReturn().getResponse().getContentAsString();
        assertThat(json.readTree(body).get("linkPath").asText()).startsWith("/accept-invitation?token=");
        PersonDto created = people.findByEmail(email).orElseThrow();
        adminBrowser.get("/api/identity/people/" + created.id()).andExpect(status().isOk())
                .andExpect(jsonPath("$.moduleRoles.machinery").value("EDITOR"))
                .andExpect(jsonPath("$.moduleRoles.plants").value("VIEWER"));

        // The same email again: the person already has an account.
        adminBrowser.post("/api/identity/users", "{\"fullName\":\"Quentin Again\",\"email\":\"" + email + "\"}")
                .andExpect(status().isConflict());
        adminBrowser.post("/api/identity/users", "{\"fullName\":\"\",\"email\":\"not-an-email\"}")
                .andExpect(status().isBadRequest());

        TestBrowser memberBrowser = new TestBrowser(mockMvc);
        PersonDto member = account("Rokia Member", GlobalRole.MEMBER);
        memberBrowser.signIn(member.email(), PASSWORD).andExpect(status().isOk());
        memberBrowser.post("/api/identity/users", "{\"fullName\":\"X\",\"email\":\"x@example.test\"}")
                .andExpect(status().isForbidden());
    }
}
