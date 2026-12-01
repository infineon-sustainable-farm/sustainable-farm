package com.infineonbit.sustainablefarm.modules.sitesecurity.service;

import com.infineonbit.sustainablefarm.core.exception.BadRequestException;
import com.infineonbit.sustainablefarm.core.exception.BusinessRuleException;
import com.infineonbit.sustainablefarm.core.exception.ConflictException;
import com.infineonbit.sustainablefarm.modules.sitesecurity.config.SiteSecurityPrincipal;
import com.infineonbit.sustainablefarm.modules.sitesecurity.config.SiteSecurityRole;
import com.infineonbit.sustainablefarm.modules.sitesecurity.dto.SiteSecurityDtos.CreateUserRequestDto;
import com.infineonbit.sustainablefarm.modules.sitesecurity.dto.SiteSecurityDtos.GateDto;
import com.infineonbit.sustainablefarm.modules.sitesecurity.dto.SiteSecurityDtos.LogEntryDto;
import com.infineonbit.sustainablefarm.modules.sitesecurity.dto.SiteSecurityDtos.OverviewResponseDto;
import com.infineonbit.sustainablefarm.modules.sitesecurity.dto.SiteSecurityDtos.UserDto;
import com.infineonbit.sustainablefarm.modules.sitesecurity.dto.SiteSecurityDtos.ZoneDto;
import com.infineonbit.sustainablefarm.modules.sitesecurity.entity.AccessAction;
import com.infineonbit.sustainablefarm.modules.sitesecurity.entity.AccessMethod;
import com.infineonbit.sustainablefarm.modules.sitesecurity.entity.AccessOutcome;
import com.infineonbit.sustainablefarm.modules.sitesecurity.entity.CredentialStatus;
import com.infineonbit.sustainablefarm.modules.sitesecurity.entity.GateStatus;
import com.infineonbit.sustainablefarm.modules.sitesecurity.entity.HolderType;
import com.infineonbit.sustainablefarm.modules.sitesecurity.entity.Permission;
import com.infineonbit.sustainablefarm.modules.sitesecurity.entity.CredentialNotificationStatus;
import com.infineonbit.sustainablefarm.modules.sitesecurity.entity.SiteSecurityCredential;
import com.infineonbit.sustainablefarm.modules.sitesecurity.entity.GateEntity;
import com.infineonbit.sustainablefarm.modules.sitesecurity.entity.LogEntryEntity;
import com.infineonbit.sustainablefarm.modules.sitesecurity.entity.SiteSecurityAuditAction;
import com.infineonbit.sustainablefarm.modules.sitesecurity.entity.ZoneEntity;
import com.infineonbit.sustainablefarm.modules.sitesecurity.repository.SiteSecurityCredentialRepository;
import com.infineonbit.sustainablefarm.modules.sitesecurity.repository.GateRepository;
import com.infineonbit.sustainablefarm.modules.sitesecurity.repository.LogEntryRepository;
import com.infineonbit.sustainablefarm.modules.sitesecurity.repository.ZoneRepository;
import com.infineonbit.sustainablefarm.modules.staff.api.InMemoryPersonDirectory;
import com.infineonbit.sustainablefarm.modules.staff.api.PersonDetails;
import java.time.LocalDate;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SiteSecurityServiceTest {

    @Mock
    private GateRepository gateRepository;

    @Mock
    private ZoneRepository zoneRepository;

    @Mock
    private SiteSecurityCredentialRepository userRepository;

    @Mock
    private LogEntryRepository logRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Mock
    private SiteSecurityAuditService audit;

    private static final SiteSecurityPrincipal ADMIN =
            new SiteSecurityPrincipal(1L, SiteSecurityRole.ADMIN, Set.of(), Set.of());

    private InMemoryPersonDirectory people;
    private SiteSecurityService siteSecurityService;
    private Long johnId;

    @BeforeEach
    void setUp() {
        people = new InMemoryPersonDirectory();
        johnId = people.create(new PersonDetails("John Doe", "john.doe@example.test", null, null)).id();
        siteSecurityService = new SiteSecurityService(gateRepository, zoneRepository, userRepository, logRepository,
                eventPublisher, audit, people);
    }

    private CreateUserRequestDto validRequest() {
        return CreateUserRequestDto.builder()
                .personId(johnId)
                .role("Technician")
                .type("Staff")
                .level("restricted")
                .validUntil(LocalDate.now().plusYears(1).toString())
                .build();
    }

    // --- createCredential: the holder is a person of the shared directory ---

    @Test
    void createCredential_shouldStoreThePersonId_andCopyNoPersonalData() {
        when(zoneRepository.findByCode("restricted")).thenReturn(Optional.of(zone("restricted")));
        when(userRepository.saveAndFlush(any(SiteSecurityCredential.class))).thenAnswer(inv -> withId(inv.getArgument(0)));

        UserDto result = siteSecurityService.createCredential(validRequest(), ADMIN);

        assertEquals(johnId, result.getPersonId());
        assertEquals("John Doe", result.getName());
        assertEquals("JD", result.getInitials());
        assertEquals("john.doe@example.test", result.getEmail());
        assertEquals("restricted", result.getLevel());
        assertEquals("Active", result.getStatus());
        assertEquals("pending", result.getNotificationStatus());
        assertNotNull(result.getId());

        ArgumentCaptor<SiteSecurityCredential> captor = ArgumentCaptor.forClass(SiteSecurityCredential.class);
        verify(userRepository).saveAndFlush(captor.capture());
        assertEquals(johnId, captor.getValue().getPersonId());
        verify(audit).record(eq(ADMIN), eq(SiteSecurityAuditAction.CREDENTIAL_CREATED), any(), eq("restricted"));
        verify(eventPublisher).publishEvent(any(CredentialNotificationEvent.class));
    }

    @Test
    void createCredential_forAPersonWithoutEmail_sendsNoEmail() {
        Long noEmail = people.add("Mariam Ouédraogo").id();
        when(zoneRepository.findByCode("restricted")).thenReturn(Optional.of(zone("restricted")));
        when(userRepository.saveAndFlush(any(SiteSecurityCredential.class))).thenAnswer(inv -> withId(inv.getArgument(0)));

        UserDto result = siteSecurityService.createCredential(validRequest().toBuilder().personId(noEmail).build(), ADMIN);

        assertNull(result.getNotificationStatus());
        assertNull(result.getEmail());
        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    void createCredential_shouldRejectAnUnknownPerson() {
        CreateUserRequestDto req = validRequest().toBuilder().personId(999L).build();

        assertThrows(BadRequestException.class, () -> siteSecurityService.createCredential(req, ADMIN));
        verify(userRepository, never()).saveAndFlush(any());
    }

    @Test
    void createCredential_shouldRejectADeactivatedPerson() {
        people.update(johnId, new PersonDetails(null, null, null, false));

        assertThrows(BusinessRuleException.class, () -> siteSecurityService.createCredential(validRequest(), ADMIN));
        verify(userRepository, never()).saveAndFlush(any());
    }

    @Test
    void createCredential_shouldThrow_whenThePersonAlreadyHasACredential() {
        when(userRepository.existsByPersonId(johnId)).thenReturn(true);

        ConflictException ex = assertThrows(ConflictException.class,
                () -> siteSecurityService.createCredential(validRequest(), ADMIN));

        assertEquals("A credential for 'John Doe' already exists.", ex.getMessage());
        verify(userRepository, never()).saveAndFlush(any());
    }

    @Test
    void createCredential_shouldReportConflict_whenConcurrentDuplicateHitsTheConstraint() {
        when(zoneRepository.findByCode("restricted")).thenReturn(Optional.of(zone("restricted")));
        when(userRepository.saveAndFlush(any(SiteSecurityCredential.class)))
                .thenThrow(new DataIntegrityViolationException("uk_site_security_users_person_id"));

        assertThrows(ConflictException.class, () -> siteSecurityService.createCredential(validRequest(), ADMIN));
    }

    @Test
    void createCredential_shouldGenerateADifferentIdForEachCredential() {
        when(zoneRepository.findByCode("restricted")).thenReturn(Optional.of(zone("restricted")));
        when(userRepository.saveAndFlush(any(SiteSecurityCredential.class))).thenAnswer(inv -> withId(inv.getArgument(0)));
        Long other = people.add("Jane Roe").id();

        Long first = siteSecurityService.createCredential(validRequest(), ADMIN).getId();
        Long second = siteSecurityService.createCredential(validRequest().toBuilder().personId(other).build(), ADMIN).getId();

        assertNotEquals(first, second);
    }

    @Test
    void createCredential_shouldRejectVisitorAboveControlledZone() {
        CreateUserRequestDto req = validRequest().toBuilder().type("Visitor").build();
        when(zoneRepository.findByCode("restricted")).thenReturn(Optional.of(zone("restricted")));

        assertThrows(BusinessRuleException.class, () -> siteSecurityService.createCredential(req, ADMIN));
        verify(userRepository, never()).saveAndFlush(any());
    }

    @Test
    void createCredential_shouldRejectPermanentVisitor_whateverTheCase() {
        CreateUserRequestDto req = validRequest().toBuilder()
                .type("Visitor").level("open").validUntil("permanent").build();
        when(zoneRepository.findByCode("open")).thenReturn(Optional.of(zone("open")));

        assertThrows(BusinessRuleException.class, () -> siteSecurityService.createCredential(req, ADMIN));
        verify(userRepository, never()).saveAndFlush(any());
    }

    @Test
    void createCredential_shouldAcceptDatedVisitorInControlledZone() {
        CreateUserRequestDto req = validRequest().toBuilder().type("Visitor").level("controlled").build();
        when(zoneRepository.findByCode("controlled")).thenReturn(Optional.of(zone("controlled")));
        when(userRepository.saveAndFlush(any(SiteSecurityCredential.class))).thenAnswer(inv -> withId(inv.getArgument(0)));

        assertEquals("controlled", siteSecurityService.createCredential(req, ADMIN).getLevel());
    }

    @Test
    void createCredential_shouldThrow_whenLevelIsNotAKnownZone() {
        when(zoneRepository.findByCode("restricted")).thenReturn(Optional.empty());

        BusinessRuleException ex = assertThrows(BusinessRuleException.class,
                () -> siteSecurityService.createCredential(validRequest(), ADMIN));

        assertTrue(ex.getMessage().contains("Unknown access level 'restricted'"));
        verify(userRepository, never()).saveAndFlush(any());
    }

    @Test
    void createCredential_shouldThrow_whenValidUntilIsInPast() {
        CreateUserRequestDto req = validRequest().toBuilder().validUntil("2020-01-01").build();
        when(zoneRepository.findByCode("restricted")).thenReturn(Optional.of(zone("restricted")));

        BusinessRuleException ex = assertThrows(BusinessRuleException.class,
                () -> siteSecurityService.createCredential(req, ADMIN));

        assertTrue(ex.getMessage().contains("in the past"));
    }

    @Test
    void createCredential_shouldThrow_whenValidUntilIsMalformed() {
        CreateUserRequestDto req = validRequest().toBuilder().validUntil("tomorrow-ish").build();
        when(zoneRepository.findByCode("restricted")).thenReturn(Optional.of(zone("restricted")));

        BusinessRuleException ex = assertThrows(BusinessRuleException.class,
                () -> siteSecurityService.createCredential(req, ADMIN));

        assertTrue(ex.getMessage().contains("Invalid validUntil"));
    }

    @Test
    void createCredential_shouldAcceptPermanentValidUntil() {
        CreateUserRequestDto req = validRequest().toBuilder().validUntil("Permanent").build();
        when(zoneRepository.findByCode("restricted")).thenReturn(Optional.of(zone("restricted")));
        when(userRepository.saveAndFlush(any(SiteSecurityCredential.class))).thenAnswer(inv -> withId(inv.getArgument(0)));

        assertEquals("Permanent", siteSecurityService.createCredential(req, ADMIN).getValidUntil());
    }

    // --- revokeCredential ---

    @Test
    void revokeCredential_shouldRevokeOnce_andNotifyThePerson() {
        SiteSecurityCredential credential = credential(1L, johnId, "restricted");
        when(userRepository.lockById(1L)).thenReturn(Optional.of(credential));

        UserDto revoked = siteSecurityService.revokeCredential(1L, ADMIN);

        assertEquals("Revoked", revoked.getStatus());
        assertEquals(CredentialNotificationStatus.PENDING, credential.getNotificationStatus());
        verify(audit).record(ADMIN, SiteSecurityAuditAction.CREDENTIAL_REVOKED, 1L, null);
        verify(eventPublisher).publishEvent(any(CredentialNotificationEvent.class));
    }

    // --- reads: names come from the shared directory, zones restrict users ---

    @Test
    void getCredentials_shouldReadNamesFromTheDirectory_andHideEmailsFromUsers() {
        when(userRepository.findAll()).thenReturn(List.of(
                credential(1L, johnId, "restricted"), credential(2L, johnId + 100, "critical")));
        SiteSecurityPrincipal user = new SiteSecurityPrincipal(2L, SiteSecurityRole.USER,
                Set.of(Permission.VIEW_ACCESS_REGISTER), Set.of("restricted"));

        List<UserDto> asAdmin = siteSecurityService.getCredentials(ADMIN);
        List<UserDto> asUser = siteSecurityService.getCredentials(user);

        assertEquals(2, asAdmin.size());
        assertEquals("John Doe", asAdmin.get(0).getName());
        assertEquals("john.doe@example.test", asAdmin.get(0).getEmail());
        assertNull(asAdmin.get(1).getName(), "an unknown person has no name");
        assertEquals(1, asUser.size(), "a user only sees the credentials of its zones");
        assertNull(asUser.get(0).getEmail());
    }

    @Test
    void getAccessLogs_shouldReturnAll_whenFilterIsAll() {
        when(logRepository.findAll(any(Sort.class))).thenReturn(Arrays.asList(logEntry(1L, AccessOutcome.APPROVED, HolderType.STAFF, johnId)));

        List<LogEntryDto> result = siteSecurityService.getAccessLogs(LogFilter.ALL);

        assertEquals(1, result.size());
        assertEquals(1L, result.get(0).getId());
        assertEquals("Open Zone", result.get(0).getZoneName());
        assertEquals("Gate 1", result.get(0).getGate());
        assertEquals("RFID Pass", result.get(0).getMethod());
        assertEquals("John Doe", result.get(0).getUser());
        assertEquals("JD", result.get(0).getInitials());
    }

    @Test
    void getAccessLogs_shouldKeepAnUnidentifiedSubjectAnonymous() {
        when(logRepository.findByStatus(eq(AccessOutcome.DENIED), any(Sort.class)))
                .thenReturn(Arrays.asList(logEntry(2L, AccessOutcome.DENIED, HolderType.UNKNOWN, null)));

        LogEntryDto entry = siteSecurityService.getAccessLogs(LogFilter.DENIED).get(0);

        assertEquals("Denied", entry.getStatus());
        assertNull(entry.getPersonId());
        assertNull(entry.getUser());
        assertNull(entry.getInitials());
    }

    @Test
    void getAccessLogs_shouldFilterByType() {
        when(logRepository.findByType(eq(HolderType.VISITOR), any(Sort.class)))
                .thenReturn(Arrays.asList(logEntry(3L, AccessOutcome.APPROVED, HolderType.VISITOR, johnId)));

        List<LogEntryDto> result = siteSecurityService.getAccessLogs(LogFilter.VISITORS);

        assertEquals(1, result.size());
        assertEquals("Visitor", result.get(0).getType());
    }

    @Test
    void getZones_shouldMapEntitiesToDtos() {
        ZoneEntity zone = new ZoneEntity("critical", "Critical Zone", "Infrastructure", "Locked Down", "desc",
                List.of("Level 4 clearance"));
        when(zoneRepository.findAll()).thenReturn(Arrays.asList(zone));

        List<ZoneDto> result = siteSecurityService.getZones();

        assertEquals(1, result.size());
        ZoneDto dto = result.get(0);
        assertEquals("critical", dto.getId());
        assertEquals("Critical Zone", dto.getName());
        assertEquals(0, dto.getAuthorizedUsers());
        assertEquals(1, dto.getRequirements().size());
    }

    @Test
    void getZones_shouldDefaultRequirementsToEmptyList() {
        when(zoneRepository.findAll()).thenReturn(List.of(zone("open")));

        List<ZoneDto> result = siteSecurityService.getZones();

        assertNotNull(result.get(0).getRequirements());
        assertTrue(result.get(0).getRequirements().isEmpty());
    }

    @Test
    void getOverview_shouldMapGatesAndStats() {
        GateEntity gate = new GateEntity("g1", "Gate 1 · North Drive", "Gate 1", zone("open"), GateStatus.ACTIVE,
                "Main intake");
        when(gateRepository.findAll()).thenReturn(Arrays.asList(gate));

        OverviewResponseDto result = siteSecurityService.getOverview();

        assertEquals(1, result.getGates().size());
        GateDto gateDto = result.getGates().get(0);
        assertEquals("g1", gateDto.getId());
        assertEquals("Gate 1", gateDto.getShortName());
        assertNotNull(result.getStats());
    }

    private static final AtomicLong IDS = new AtomicLong(100);

    private static SiteSecurityCredential withId(SiteSecurityCredential credential) {
        if (credential.getId() == null) {
            credential.setId(IDS.incrementAndGet());
        }
        return credential;
    }

    private static ZoneEntity zone(String code) {
        ZoneEntity zone = new ZoneEntity(code, code.substring(0, 1).toUpperCase() + code.substring(1) + " Zone",
                null, null, null, List.of());
        zone.setId((long) code.hashCode());
        return zone;
    }

    private static SiteSecurityCredential credential(Long id, Long personId, String level) {
        SiteSecurityCredential credential = new SiteSecurityCredential();
        credential.setId(id);
        credential.setPersonId(personId);
        credential.setJobTitle("Security Lead");
        credential.setType(HolderType.SECURITY);
        credential.setZone(zone(level));
        credential.setStatus(CredentialStatus.ACTIVE);
        credential.setLastActiveAt(Instant.now());
        return credential;
    }

    private static LogEntryEntity logEntry(Long id, AccessOutcome status, HolderType type, Long personId) {
        LogEntryEntity entry = new LogEntryEntity();
        entry.setId(id);
        entry.setRef("LOG-" + id);
        entry.setOccurredAt(Instant.parse("2026-09-05T10:00:00Z"));
        entry.setPersonId(personId);
        entry.setType(type);
        entry.setZone(zone("open"));
        entry.setAction(AccessAction.ENTRY);
        entry.setStatus(status);
        entry.setGate(new GateEntity("g1", "Gate 1 · North Drive", "Gate 1", zone("open"), GateStatus.ACTIVE, null));
        entry.setMethod(AccessMethod.RFID_PASS);
        entry.setNote("note");
        return entry;
    }
}
