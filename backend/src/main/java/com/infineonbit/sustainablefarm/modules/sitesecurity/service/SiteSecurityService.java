package com.infineonbit.sustainablefarm.modules.sitesecurity.service;

import com.infineonbit.sustainablefarm.core.exception.BadRequestException;
import com.infineonbit.sustainablefarm.core.exception.BusinessRuleException;
import com.infineonbit.sustainablefarm.core.exception.ConflictException;
import com.infineonbit.sustainablefarm.core.exception.ResourceNotFoundException;
import com.infineonbit.sustainablefarm.modules.sitesecurity.config.SiteSecurityPrincipal;
import com.infineonbit.sustainablefarm.modules.sitesecurity.config.SiteSecurityRole;
import com.infineonbit.sustainablefarm.modules.sitesecurity.dto.SiteSecurityDtos.CreateUserRequestDto;
import com.infineonbit.sustainablefarm.modules.sitesecurity.dto.SiteSecurityDtos.GateDto;
import com.infineonbit.sustainablefarm.modules.sitesecurity.dto.SiteSecurityDtos.LogEntryDto;
import com.infineonbit.sustainablefarm.modules.sitesecurity.dto.SiteSecurityDtos.OverviewResponseDto;
import com.infineonbit.sustainablefarm.modules.sitesecurity.dto.SiteSecurityDtos.OverviewStatsDto;
import com.infineonbit.sustainablefarm.modules.sitesecurity.dto.SiteSecurityDtos.UserDto;
import com.infineonbit.sustainablefarm.modules.sitesecurity.dto.SiteSecurityDtos.ZoneDto;
import com.infineonbit.sustainablefarm.modules.sitesecurity.entity.AccessOutcome;
import com.infineonbit.sustainablefarm.modules.sitesecurity.entity.CredentialNotificationStatus;
import com.infineonbit.sustainablefarm.modules.sitesecurity.entity.CredentialStatus;
import com.infineonbit.sustainablefarm.modules.sitesecurity.entity.GateEntity;
import com.infineonbit.sustainablefarm.modules.sitesecurity.entity.GateStatus;
import com.infineonbit.sustainablefarm.modules.sitesecurity.entity.HolderType;
import com.infineonbit.sustainablefarm.modules.sitesecurity.entity.LogEntryEntity;
import com.infineonbit.sustainablefarm.modules.sitesecurity.entity.SiteSecurityAuditAction;
import com.infineonbit.sustainablefarm.modules.sitesecurity.entity.SiteSecurityCredential;
import com.infineonbit.sustainablefarm.modules.sitesecurity.entity.ZoneEntity;
import com.infineonbit.sustainablefarm.modules.sitesecurity.repository.GateRepository;
import com.infineonbit.sustainablefarm.modules.sitesecurity.repository.LogEntryRepository;
import com.infineonbit.sustainablefarm.modules.sitesecurity.repository.SiteSecurityCredentialRepository;
import com.infineonbit.sustainablefarm.modules.sitesecurity.repository.ZoneRepository;
import com.infineonbit.sustainablefarm.modules.staff.api.PersonDirectory;
import com.infineonbit.sustainablefarm.modules.staff.api.PersonDto;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Site Security data: gates, zones, the access register (credentials) and the access log.
 * People come from the shared directory ({@link PersonDirectory}, ADR 0004): a credential or a
 * log entry stores the id of a person, and the name and email are read from the directory.
 *
 * <p>The API keeps its labels ("Active", "Visitor", "Approved", "Permanent"); the database stores
 * enums, dates and foreign keys. Zones and gates are designated by their code.</p>
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SiteSecurityService {

    private static final Logger log = LoggerFactory.getLogger(SiteSecurityService.class);

    /** From the least to the most sensitive: a level also covers the zones below it. */
    private static final List<String> LEVEL_ORDER = List.of("open", "controlled", "restricted", "critical");
    private static final String OPEN_ZONE = "open";
    private static final Set<String> VISITOR_ALLOWED_LEVELS = Set.of("open", "controlled");
    private static final String PERMANENT = "Permanent";
    private static final String EXPIRED = "Expired";
    private static final Set<CredentialStatus> VALID_STATUSES = Set.of(CredentialStatus.ACTIVE, CredentialStatus.AUTHORIZED);
    private static final Set<GateStatus> OPERATIONAL_GATE_STATUSES = Set.of(GateStatus.ACTIVE, GateStatus.SECURE);
    private static final Sort NEWEST_FIRST = Sort.by(Sort.Direction.DESC, "occurredAt");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final GateRepository gateRepository;
    private final ZoneRepository zoneRepository;
    private final SiteSecurityCredentialRepository credentialRepository;
    private final LogEntryRepository logRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final SiteSecurityAuditService audit;
    private final PersonDirectory personDirectory;

    /** The whole site, as an admin sees it. */
    private static final SiteSecurityPrincipal WHOLE_SITE = SiteSecurityPrincipal.development();

    public OverviewResponseDto getOverview() {
        return getOverview(WHOLE_SITE);
    }

    /** Admins see the whole site; a user only the gates, zones, credentials and denials of their zones. */
    public OverviewResponseDto getOverview(SiteSecurityPrincipal viewer) {
        List<GateEntity> gates = gateRepository.findAll().stream()
                .filter(gate -> viewer.seesZone(gate.getZone().getCode())).toList();
        List<ZoneEntity> zones = zoneRepository.findAll().stream()
                .filter(zone -> viewer.seesZone(zone.getCode())).toList();
        long alerts = viewer.seesAllZones()
                ? logRepository.countByStatus(AccessOutcome.DENIED)
                : logRepository.findByStatus(AccessOutcome.DENIED, NEWEST_FIRST).stream()
                        .filter(entry -> viewer.seesZone(entry.getZone().getCode())).count();
        OverviewStatsDto stats = OverviewStatsDto.builder()
                .activePoints((int) gates.stream()
                        .filter(gate -> OPERATIONAL_GATE_STATUSES.contains(gate.getStatus()))
                        .count())
                .controlledZones((int) zones.stream().filter(zone -> !OPEN_ZONE.equals(zone.getCode())).count())
                .totalZones(zones.size())
                .visitors((int) credentialRepository.findAll().stream()
                        .filter(credential -> viewer.seesZone(credential.getZone().getCode()))
                        .filter(credential -> credential.getType() == HolderType.VISITOR && isValid(credential))
                        .count())
                .alerts((int) alerts)
                .build();
        return OverviewResponseDto.builder()
                .gates(gates.stream().map(SiteSecurityService::mapGateToDto).collect(Collectors.toList()))
                .stats(stats)
                .build();
    }

    public List<ZoneDto> getZones() {
        return getZones(WHOLE_SITE);
    }

    public List<ZoneDto> getZones(SiteSecurityPrincipal viewer) {
        List<SiteSecurityCredential> credentials = credentialRepository.findAll();
        List<GateEntity> gates = gateRepository.findAll();
        return zoneRepository.findAll().stream()
                .filter(zone -> viewer.seesZone(zone.getCode()))
                .map(zone -> mapZoneToDto(zone, credentials, gates))
                .collect(Collectors.toList());
    }

    public List<UserDto> getCredentials(SiteSecurityRole role) {
        return getCredentials(new SiteSecurityPrincipal(null, role, Set.of(), Set.of()));
    }

    /** Emails only for admins; a user only sees credentials whose level is one of their zones. */
    public List<UserDto> getCredentials(SiteSecurityPrincipal viewer) {
        List<SiteSecurityCredential> visible = credentialRepository.findAll().stream()
                .filter(credential -> viewer.seesZone(credential.getZone().getCode()))
                .toList();
        Map<Long, PersonDto> people = peopleOf(visible.stream().map(SiteSecurityCredential::getPersonId).toList());
        List<UserDto> credentials = visible.stream()
                .map(credential -> mapCredentialToDto(credential, personOf(people, credential.getPersonId())))
                .collect(Collectors.toList());
        if (!viewer.isAdmin()) {
            credentials.forEach(credential -> credential.setEmail(null));
        }
        return credentials;
    }

    @Transactional
    public UserDto createCredential(CreateUserRequestDto req, SiteSecurityPrincipal actor) {
        PersonDto person = requireActivePerson(req.getPersonId());
        if (credentialRepository.existsByPersonId(person.id())) {
            throw duplicateCredential(person);
        }
        ZoneEntity zone = zoneRepository.findByCode(req.getLevel()).orElseThrow(() -> new BusinessRuleException(
                "Unknown access level '" + req.getLevel() + "': no zone with this id is defined."));
        HolderType type = HolderType.fromLabel(req.getType())
                .filter(found -> found != HolderType.UNKNOWN)
                .orElseThrow(() -> new BadRequestException("Unknown credential type " + req.getType()));
        LocalDate validUntil = parseValidUntil(req.getValidUntil());
        validateVisitorRules(type, zone, validUntil);

        SiteSecurityCredential credential = new SiteSecurityCredential();
        credential.setPersonId(person.id());
        credential.setNotificationStatus(hasEmail(person) ? CredentialNotificationStatus.PENDING : null);
        credential.setJobTitle(req.getRole().trim());
        credential.setType(type);
        credential.setZone(zone);
        credential.setValidUntil(validUntil);
        credential.setStatus(CredentialStatus.ACTIVE);
        try {
            // Flush here so a concurrent duplicate fails inside this method, as a 409.
            SiteSecurityCredential saved = credentialRepository.saveAndFlush(credential);
            audit.record(actor, SiteSecurityAuditAction.CREDENTIAL_CREATED, saved.getId(), zone.getCode());
            if (saved.getNotificationStatus() != null) {
                eventPublisher.publishEvent(new CredentialNotificationEvent(
                        saved.getId(), CredentialNotificationEvent.Type.GRANTED));
            }
            return mapCredentialToDto(saved, person);
        } catch (DataIntegrityViolationException e) {
            throw duplicateCredential(person);
        }
    }

    /** Idempotent: revoking a credential that is already revoked changes nothing and records nothing. */
    @Transactional
    public UserDto revokeCredential(Long id, SiteSecurityPrincipal actor) {
        SiteSecurityCredential credential = credentialRepository.lockById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No credential with id '" + id + "'."));
        PersonDto person = personDirectory.findById(credential.getPersonId()).orElse(null);
        if (credential.getStatus() != CredentialStatus.REVOKED) {
            credential.setStatus(CredentialStatus.REVOKED);
            if (hasEmail(person)) {
                credential.setNotificationStatus(CredentialNotificationStatus.PENDING);
                eventPublisher.publishEvent(new CredentialNotificationEvent(
                        credential.getId(), CredentialNotificationEvent.Type.REVOKED));
            }
            credentialRepository.save(credential);
            audit.record(actor, SiteSecurityAuditAction.CREDENTIAL_REVOKED, credential.getId(), null);
            log.info("Site Security credential revoked: {}", credential.getId());
        }
        return mapCredentialToDto(credential, person);
    }

    public List<LogEntryDto> getAccessLogs(LogFilter filter, SiteSecurityPrincipal viewer) {
        return mapLogsToDtos(logsOf(filter).stream()
                .filter(entry -> viewer.seesZone(entry.getZone().getCode()))
                .toList());
    }

    public List<LogEntryDto> getAccessLogs(LogFilter filter) {
        return mapLogsToDtos(logsOf(filter));
    }

    private List<LogEntryEntity> logsOf(LogFilter filter) {
        return switch (filter) {
            case ALL -> logRepository.findAll(NEWEST_FIRST);
            case APPROVED -> logRepository.findByStatus(AccessOutcome.APPROVED, NEWEST_FIRST);
            case DENIED -> logRepository.findByStatus(AccessOutcome.DENIED, NEWEST_FIRST);
            case VISITORS -> logRepository.findByType(HolderType.VISITOR, NEWEST_FIRST);
            case STAFF -> logRepository.findByType(HolderType.STAFF, NEWEST_FIRST);
            case SERVICE -> logRepository.findByType(HolderType.SERVICE, NEWEST_FIRST);
        };
    }

    private List<LogEntryDto> mapLogsToDtos(List<LogEntryEntity> logs) {
        Map<Long, PersonDto> people = peopleOf(logs.stream().map(LogEntryEntity::getPersonId).toList());
        return logs.stream()
                .map(entry -> mapLogToDto(entry, personOf(people, entry.getPersonId())))
                .collect(Collectors.toList());
    }

    private ConflictException duplicateCredential(PersonDto person) {
        return new ConflictException("A credential for '" + person.fullName() + "' already exists.");
    }

    /** The holder of a new credential: an active person of the shared directory, never created here. */
    private PersonDto requireActivePerson(Long personId) {
        PersonDto person = personDirectory.findById(personId).orElseThrow(() ->
                new BadRequestException("Person " + personId + " not found in the people directory"));
        if (!person.active()) {
            throw new BusinessRuleException("Person " + personId + " is deactivated in the people directory.");
        }
        return person;
    }

    private Map<Long, PersonDto> peopleOf(Collection<Long> personIds) {
        List<Long> ids = personIds.stream().filter(Objects::nonNull).distinct().toList();
        return ids.isEmpty() ? Map.of() : personDirectory.findAllById(ids);
    }

    private static PersonDto personOf(Map<Long, PersonDto> people, Long personId) {
        return personId == null ? null : people.get(personId);
    }

    private static boolean hasEmail(PersonDto person) {
        return person != null && person.email() != null && !person.email().isBlank();
    }

    private static void validateVisitorRules(HolderType type, ZoneEntity zone, LocalDate validUntil) {
        if (type != HolderType.VISITOR) {
            return;
        }
        if (!VISITOR_ALLOWED_LEVELS.contains(zone.getCode())) {
            throw new BusinessRuleException("A visitor credential is limited to the open and controlled zones.");
        }
        if (validUntil == null) {
            throw new BusinessRuleException("A visitor credential must have an end date.");
        }
    }

    /** {@code null} for "Permanent", otherwise an ISO date that is not in the past. */
    private static LocalDate parseValidUntil(String validUntil) {
        if (PERMANENT.equalsIgnoreCase(validUntil)) {
            return null;
        }
        LocalDate parsed;
        try {
            parsed = LocalDate.parse(validUntil);
        } catch (DateTimeParseException e) {
            throw new BusinessRuleException(
                    "Invalid validUntil '" + validUntil + "': expected an ISO date (yyyy-MM-dd) or 'Permanent'.");
        }
        if (parsed.isBefore(LocalDate.now())) {
            throw new BusinessRuleException("validUntil '" + validUntil + "' is in the past.");
        }
        return parsed;
    }

    /** The status to show: a revocation or an end date overrides the stored status. */
    private static String effectiveStatus(SiteSecurityCredential credential) {
        if (credential.getStatus() == CredentialStatus.REVOKED) {
            return CredentialStatus.REVOKED.label();
        }
        return hasExpired(credential) ? EXPIRED : credential.getStatus().label();
    }

    private static boolean hasExpired(SiteSecurityCredential credential) {
        return credential.getValidUntil() != null && credential.getValidUntil().isBefore(LocalDate.now());
    }

    private static boolean isValid(SiteSecurityCredential credential) {
        return VALID_STATUSES.contains(credential.getStatus()) && !hasExpired(credential);
    }

    private static int authorizedUsers(String zoneCode, List<SiteSecurityCredential> credentials) {
        int zoneRank = LEVEL_ORDER.indexOf(zoneCode);
        return (int) credentials.stream()
                .filter(SiteSecurityService::isValid)
                .filter(credential -> zoneRank >= 0 && LEVEL_ORDER.indexOf(credential.getZone().getCode()) >= zoneRank)
                .count();
    }

    private static GateDto mapGateToDto(GateEntity gate) {
        return GateDto.builder()
                .id(gate.getCode())
                .name(gate.getName())
                .shortName(gate.getShortName())
                .zone(gate.getZone().getCode())
                .status(gate.getStatus().label())
                .detail(gate.getDetail())
                .build();
    }

    private static ZoneDto mapZoneToDto(ZoneEntity zone, List<SiteSecurityCredential> credentials,
            List<GateEntity> gates) {
        return ZoneDto.builder()
                .id(zone.getCode())
                .name(zone.getName())
                .tagline(zone.getTagline())
                .authorizedUsers(authorizedUsers(zone.getCode(), credentials))
                .entryPoints((int) gates.stream().filter(gate -> gate.getZone().getId().equals(zone.getId())).count())
                .status(zone.getStatus())
                .description(zone.getDescription())
                // Copied here: this lazy collection cannot be read once the transaction ends.
                .requirements(new ArrayList<>(zone.getRequirements()))
                .build();
    }

    private static UserDto mapCredentialToDto(SiteSecurityCredential credential, PersonDto person) {
        String name = person == null ? null : person.fullName();
        return UserDto.builder()
                .id(credential.getId())
                .personId(credential.getPersonId())
                .name(name)
                .role(credential.getJobTitle())
                .type(credential.getType().label())
                .level(credential.getZone().getCode())
                .validUntil(credential.getValidUntil() == null ? PERMANENT : credential.getValidUntil().toString())
                .status(effectiveStatus(credential))
                .initials(initialsOf(name))
                .lastActiveAt(credential.getLastActiveAt())
                .email(person == null ? null : person.email())
                .notificationStatus(credential.getNotificationStatus() == null
                        ? null : credential.getNotificationStatus().name().toLowerCase(Locale.ROOT))
                .build();
    }

    private static LogEntryDto mapLogToDto(LogEntryEntity entry, PersonDto person) {
        String name = person == null ? null : person.fullName();
        var occurred = entry.getOccurredAt().atOffset(ZoneOffset.UTC);
        return LogEntryDto.builder()
                .id(entry.getId())
                .ref(entry.getRef())
                .occurredAt(entry.getOccurredAt())
                .date(occurred.toLocalDate().toString())
                .time(occurred.toLocalTime().format(TIME))
                .personId(entry.getPersonId())
                .user(name)
                .initials(initialsOf(name))
                .type(entry.getType().label())
                .zone(entry.getZone().getCode())
                .zoneName(entry.getZone().getName())
                .action(entry.getAction().label())
                .status(entry.getStatus().label())
                .gate(entry.getGate() == null ? null : entry.getGate().getShortName())
                .method(entry.getMethod() == null ? null : entry.getMethod().label())
                .note(entry.getNote())
                .build();
    }

    /** Empty for an unknown person: the screen shows its own placeholder. */
    private static String initialsOf(String name) {
        if (name == null || name.trim().isEmpty()) {
            return null;
        }
        String[] parts = name.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase(Locale.ROOT);
        }
        return (parts[0].substring(0, 1) + parts[parts.length - 1].substring(0, 1)).toUpperCase(Locale.ROOT);
    }
}
