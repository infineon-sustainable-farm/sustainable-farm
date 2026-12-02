package com.infineonbit.sustainablefarm.modules.sitesecurity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.infineonbit.sustainablefarm.core.schema.CrossModuleForeignKey;
import com.infineonbit.sustainablefarm.modules.sitesecurity.controller.SiteSecurityController;
import com.infineonbit.sustainablefarm.modules.sitesecurity.entity.AccessAction;
import com.infineonbit.sustainablefarm.modules.sitesecurity.entity.AccessOutcome;
import com.infineonbit.sustainablefarm.modules.sitesecurity.entity.CredentialStatus;
import com.infineonbit.sustainablefarm.modules.sitesecurity.entity.HolderType;
import com.infineonbit.sustainablefarm.modules.sitesecurity.entity.Permission;
import com.infineonbit.sustainablefarm.modules.sitesecurity.entity.SiteSecurityCredential;
import com.infineonbit.sustainablefarm.modules.sitesecurity.entity.ZoneEntity;
import com.infineonbit.sustainablefarm.modules.sitesecurity.entity.LogEntryEntity;
import com.infineonbit.sustainablefarm.modules.sitesecurity.entity.SiteSecurityOperatorEntity;
import com.infineonbit.sustainablefarm.modules.sitesecurity.config.SiteSecurityRole;
import com.infineonbit.sustainablefarm.modules.sitesecurity.repository.SiteSecurityCredentialRepository;
import com.infineonbit.sustainablefarm.modules.sitesecurity.repository.ZoneRepository;
import com.infineonbit.sustainablefarm.modules.sitesecurity.repository.LogEntryRepository;
import com.infineonbit.sustainablefarm.modules.sitesecurity.repository.SiteSecurityOperatorRepository;
import com.infineonbit.sustainablefarm.modules.staff.api.PersonDetails;
import com.infineonbit.sustainablefarm.modules.staff.api.PersonDirectory;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Site Security in the whole application: it starts next to Product Transformation (which has
 * its own operators) without bean name collisions, stores people as references to the shared
 * {@code person} table, and keeps no copy of their names or emails.
 */
@SpringBootTest
@ActiveProfiles("test")
class SiteSecurityIntegrationContextTest {

    @Autowired private ApplicationContext context;
    @Autowired private PersonDirectory people;
    @Autowired private SiteSecurityOperatorRepository operators;
    @Autowired private SiteSecurityCredentialRepository credentials;
    @Autowired private ZoneRepository zones;
    @Autowired private LogEntryRepository logs;
    @Autowired private JdbcTemplate jdbc;

    @Test
    void startsWithProductTransformation_withModuleScopedBeanNames() {
        // Bean definition overriding is off by default: a duplicate bean name fails this startup.
        assertTrue(context.containsBean("siteSecurityOperatorRepository"));
        assertFalse(context.getBeansOfType(SiteSecurityController.class).isEmpty());
        assertTrue(java.util.Arrays.stream(context.getBeanDefinitionNames())
                .filter(name -> context.getType(name) != null
                        && context.getType(name).getPackageName().contains(".sitesecurity"))
                .noneMatch(name -> name.equals("operatorRepository") || name.equals("operatorService")),
                "Site Security beans carry module-scoped names");
        assertTrue(java.util.Arrays.stream(context.getBeanDefinitionNames())
                .anyMatch(name -> context.getType(name) != null
                        && context.getType(name).getPackageName().contains(".producttransformation")),
                "Product Transformation is loaded in the same context");
    }

    @Test
    void declaresItsForeignKeysToThePeopleDirectory() {
        List<String> names = context.getBeansOfType(CrossModuleForeignKey.class).values().stream()
                .filter(key -> key.table().startsWith("site_security_"))
                .map(CrossModuleForeignKey::name).sorted().toList();

        assertEquals(List.of("fk_site_security_credentials_person", "fk_site_security_logs_person",
                "fk_site_security_operators_person"), names);
    }

    @Test
    void theTablesHoldNoCopyOfPersonalData() {
        // H2 (local) and PostgreSQL (CI) differ in identifier case: compare in lower case, current schema only.
        for (String table : List.of("site_security_credentials", "site_security_logs", "site_security_operators")) {
            List<String> columns = jdbc.queryForList(
                    "SELECT lower(column_name) FROM information_schema.columns"
                            + " WHERE lower(table_name) = ? AND table_schema = current_schema()", String.class, table);
            assertTrue(columns.contains("person_id"), table + " references person");
            for (String copied : List.of("name", "email", "initials", "user_name", "full_name", "central_user_id")) {
                assertFalse(columns.contains(copied), table + " must not copy " + copied);
            }
        }
    }

    @Test
    @Transactional
    void referencesAnExistingPerson_andRefusesAnUnknownOne() {
        Long personId = people.create(new PersonDetails("Site Security Tester", "ss.tester@example.test", null, null)).id();

        ZoneEntity open = zones.findByCode("open").orElseThrow();

        SiteSecurityOperatorEntity operator = new SiteSecurityOperatorEntity();
        operator.setPersonId(personId);
        operator.setRole(SiteSecurityRole.USER);
        operator.setPermissions(Set.of(Permission.VIEW_ZONES));
        operator.setZones(Set.of(open));
        operator = operators.saveAndFlush(operator);
        credentials.saveAndFlush(credential(personId, open));
        LogEntryEntity denied = new LogEntryEntity();
        denied.setRef("IT-LOG-1");
        denied.setOccurredAt(Instant.now());
        denied.setType(HolderType.UNKNOWN);
        denied.setZone(open);
        denied.setAction(AccessAction.ENTRY);
        denied.setStatus(AccessOutcome.DENIED);
        logs.saveAndFlush(denied);

        assertEquals(personId, operators.findByPersonId(personId).orElseThrow().getPersonId());
        assertEquals(Set.of("open"), operators.findById(operator.getId()).orElseThrow().toPrincipal().zoneCodes());
        assertThrows(DataIntegrityViolationException.class, () -> credentials.saveAndFlush(credential(987654L, open)));
    }

    private static SiteSecurityCredential credential(Long personId, ZoneEntity zone) {
        SiteSecurityCredential credential = new SiteSecurityCredential();
        credential.setPersonId(personId);
        credential.setJobTitle("Tester");
        credential.setType(HolderType.STAFF);
        credential.setZone(zone);
        credential.setStatus(CredentialStatus.ACTIVE);
        return credential;
    }
}
