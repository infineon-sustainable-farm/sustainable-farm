package com.infineonbit.sustainablefarm.modules.sitesecurity.entity;

import com.infineonbit.sustainablefarm.core.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.time.LocalDate;

/**
 * A site pass: the clearance zone a person of the shared directory may enter, until a date.
 * It is not an application account: it holds no password and opens no session. The holder's
 * name and email are read from the directory.
 */
@Entity
@Table(name = "site_security_credentials")
@Getter
@Setter
@NoArgsConstructor
public class SiteSecurityCredential extends BaseEntity {

    /** The holder, a person of the shared directory (staff.api.PersonDirectory). */
    @Column(name = "person_id", nullable = false, unique = true)
    private Long personId;

    /** Job title of the holder on the site ("Chief Agronomist"). */
    @Column(name = "job_title", nullable = false, length = 100)
    private String jobTitle;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private HolderType type;

    /** Highest clearance zone of the pass; it also covers the zones below. */
    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "zone_id", nullable = false)
    private ZoneEntity zone;

    /** Last day of validity, {@code null} for a permanent pass. */
    @Column(name = "valid_until")
    private LocalDate validUntil;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private CredentialStatus status;

    /** Last passage of the holder at a gate, {@code null} before the first one. */
    @Column(name = "last_active_at")
    private Instant lastActiveAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "notification_status", length = 16)
    private CredentialNotificationStatus notificationStatus;
}
