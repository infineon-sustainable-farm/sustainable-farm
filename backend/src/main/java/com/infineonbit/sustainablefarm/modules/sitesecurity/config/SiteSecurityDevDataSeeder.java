package com.infineonbit.sustainablefarm.modules.sitesecurity.config;

import com.infineonbit.sustainablefarm.modules.sitesecurity.repository.SiteSecurityOperatorRepository;
import com.infineonbit.sustainablefarm.modules.sitesecurity.entity.SiteSecurityOperatorEntity;
import com.infineonbit.sustainablefarm.modules.sitesecurity.entity.Permission;
import com.infineonbit.sustainablefarm.modules.sitesecurity.entity.AccessAction;
import com.infineonbit.sustainablefarm.modules.sitesecurity.entity.AccessMethod;
import com.infineonbit.sustainablefarm.modules.sitesecurity.entity.AccessOutcome;
import com.infineonbit.sustainablefarm.modules.sitesecurity.entity.CredentialStatus;
import com.infineonbit.sustainablefarm.modules.sitesecurity.entity.GateEntity;
import com.infineonbit.sustainablefarm.modules.sitesecurity.entity.GateStatus;
import com.infineonbit.sustainablefarm.modules.sitesecurity.entity.HolderType;
import com.infineonbit.sustainablefarm.modules.sitesecurity.entity.LogEntryEntity;
import com.infineonbit.sustainablefarm.modules.sitesecurity.entity.SiteSecurityCredential;
import com.infineonbit.sustainablefarm.modules.sitesecurity.entity.ZoneEntity;
import com.infineonbit.sustainablefarm.modules.sitesecurity.repository.GateRepository;
import com.infineonbit.sustainablefarm.modules.sitesecurity.repository.LogEntryRepository;
import com.infineonbit.sustainablefarm.modules.sitesecurity.repository.SiteSecurityCredentialRepository;
import com.infineonbit.sustainablefarm.modules.sitesecurity.repository.ZoneRepository;
import com.infineonbit.sustainablefarm.modules.staff.api.PersonDirectory;
import com.infineonbit.sustainablefarm.modules.staff.api.PersonDto;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Profile;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.HashSet;
import java.util.Set;

/**
 * Site Security demo data (gates, credentials, access log, the operator assignment of the demo
 * USER), {@code dev} profile only. The zones
 * are reference data ({@link SiteSecurityReferenceDataSeeder}).
 *
 * <p>Credentials and log entries reference people of the shared directory: the first active
 * people, as loaded by the platform demo data set ({@code core.config.DemoDataSeeder}). This
 * seeder never creates a person, so it runs once the application is ready, after every startup
 * runner. Each table is seeded only when it is empty, so a restart never duplicates rows. Times
 * are relative to the start, so the demo always looks recent.</p>
 */
@Component
@Profile("dev")
@RequiredArgsConstructor
public class SiteSecurityDevDataSeeder {

    /** Job title, type, zone, validity in days from today (null: permanent), status, last passage minutes ago. */
    private record DemoCredential(String jobTitle, HolderType type, String zone, Integer validDays,
            CredentialStatus status, long lastActiveMinutesAgo) {
    }

    private static final List<DemoCredential> DEMO_CREDENTIALS = List.of(
            new DemoCredential("Chief Agronomist", HolderType.STAFF, "restricted", null, CredentialStatus.ACTIVE, 10),
            new DemoCredential("Facilities Tech", HolderType.SERVICE, "controlled", 400, CredentialStatus.ACTIVE, 60),
            new DemoCredential("Security Lead", HolderType.SECURITY, "critical", null, CredentialStatus.ACTIVE, 0),
            new DemoCredential("Harvest Contractor", HolderType.VISITOR, "open", 210, CredentialStatus.AUTHORIZED, 180));

    private final ZoneRepository zoneRepository;
    private final GateRepository gateRepository;
    private final SiteSecurityCredentialRepository credentialRepository;
    private final LogEntryRepository logRepository;
    private final PersonDirectory personDirectory;
    private final SiteSecurityOperatorRepository operatorRepository;

    /** The demo USER of Site Security (docs/SETUP.md): two screens, two zones. */
    static final String DEMO_USER_EMAIL = "issouf.coulibaly@ferme-banfora.example";

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void onApplicationReady() {
        seed();
    }

    void seed() {
        Map<String, ZoneEntity> zones = zoneRepository.findAll().stream()
                .collect(Collectors.toMap(ZoneEntity::getCode, Function.identity()));
        if (zones.isEmpty()) {
            return;
        }
        if (gateRepository.count() == 0) {
            gateRepository.saveAll(List.of(
                    new GateEntity("g1", "Gate 1 · North Drive", "Gate 1", zones.get("open"), GateStatus.ACTIVE,
                            "Main visitor & vehicle intake"),
                    new GateEntity("g2", "Gate 2 · Barn Yard", "Gate 2", zones.get("controlled"), GateStatus.ACTIVE,
                            "Equipment & staff access"),
                    new GateEntity("g3", "Gate 3 · Processing Hub", "Gate 3", zones.get("restricted"), GateStatus.SECURE,
                            "Keycard & PIN required"),
                    new GateEntity("g4", "Gate 4 · Control Vault", "Gate 4", zones.get("critical"), GateStatus.LOCKED,
                            "Biometric + escort required")));
        }
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        List<Long> people = personDirectory.listActive().stream()
                .map(PersonDto::id)
                .limit(DEMO_CREDENTIALS.size())
                .toList();
        if (credentialRepository.count() == 0 && !people.isEmpty()) {
            List<SiteSecurityCredential> credentials = new ArrayList<>();
            for (int i = 0; i < people.size(); i++) {
                DemoCredential demo = DEMO_CREDENTIALS.get(i);
                SiteSecurityCredential credential = new SiteSecurityCredential();
                credential.setPersonId(people.get(i));
                credential.setJobTitle(demo.jobTitle());
                credential.setType(demo.type());
                credential.setZone(zones.get(demo.zone()));
                credential.setValidUntil(demo.validDays() == null ? null : LocalDate.now().plusDays(demo.validDays()));
                credential.setStatus(demo.status());
                credential.setLastActiveAt(now.minus(Duration.ofMinutes(demo.lastActiveMinutesAgo())));
                credentials.add(credential);
            }
            credentialRepository.saveAll(credentials);
        }
        if (operatorRepository.count() == 0) {
            personDirectory.findByEmail(DEMO_USER_EMAIL).ifPresent(person -> {
                SiteSecurityOperatorEntity operator = new SiteSecurityOperatorEntity();
                operator.setPersonId(person.id());
                operator.setRole(SiteSecurityRole.USER);
                operator.setPermissions(new HashSet<>(Set.of(Permission.VIEW_DASHBOARD, Permission.VIEW_ACCESS_LOG)));
                operator.setZones(new HashSet<>(Set.of(zones.get("open"), zones.get("controlled"))));
                operatorRepository.save(operator);
            });
        }
        if (logRepository.count() == 0) {
            Map<String, GateEntity> gates = gateRepository.findAll().stream()
                    .collect(Collectors.toMap(GateEntity::getCode, Function.identity()));
            logRepository.saveAll(List.of(
                    log("LOG-8821", now.minus(Duration.ofMinutes(5)), person(people, 2), HolderType.SECURITY,
                            zones.get("critical"), AccessAction.ENTRY, AccessOutcome.APPROVED, gates.get("g4"),
                            AccessMethod.BIOMETRIC_SCAN, "Routine perimeter sweep"),
                    log("LOG-8820", now.minus(Duration.ofMinutes(6)), null, HolderType.UNKNOWN,
                            zones.get("restricted"), AccessAction.ENTRY, AccessOutcome.DENIED, gates.get("g3"),
                            AccessMethod.KEYCARD_REJECT, "Invalid badge ID — escalated"),
                    log("LOG-8819", now.minus(Duration.ofMinutes(19)), person(people, 1), HolderType.SERVICE,
                            zones.get("controlled"), AccessAction.ENTRY, AccessOutcome.APPROVED, gates.get("g2"),
                            AccessMethod.RFID_PASS, "HVAC maintenance"),
                    log("LOG-8818", now.minus(Duration.ofMinutes(48)), person(people, 3), HolderType.VISITOR,
                            zones.get("open"), AccessAction.ENTRY, AccessOutcome.APPROVED, gates.get("g1"),
                            AccessMethod.QR_GUEST_CODE, "Temp visitor pass"),
                    log("LOG-8817", now.minus(Duration.ofMinutes(63)), person(people, 0), HolderType.STAFF,
                            zones.get("restricted"), AccessAction.ENTRY, AccessOutcome.APPROVED, gates.get("g3"),
                            AccessMethod.PIN_KEYCARD, "Crop analysis"),
                    log("LOG-8816", now.minus(Duration.ofMinutes(138)), person(people, 2), HolderType.SECURITY,
                            zones.get("open"), AccessAction.EXIT, AccessOutcome.APPROVED, gates.get("g1"),
                            AccessMethod.MANUAL_GATE_OPEN, "Perimeter check")));
        }
    }

    private static Long person(List<Long> people, int index) {
        return index < people.size() ? people.get(index) : null;
    }

    private static LogEntryEntity log(String ref, Instant occurredAt, Long personId, HolderType type, ZoneEntity zone,
            AccessAction action, AccessOutcome status, GateEntity gate, AccessMethod method, String note) {
        LogEntryEntity entry = new LogEntryEntity();
        entry.setRef(ref);
        entry.setOccurredAt(occurredAt);
        entry.setPersonId(personId);
        entry.setType(type);
        entry.setZone(zone);
        entry.setAction(action);
        entry.setStatus(status);
        entry.setGate(gate);
        entry.setMethod(method);
        entry.setNote(note);
        return entry;
    }
}
