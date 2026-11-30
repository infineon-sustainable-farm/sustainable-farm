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

/** A passage at a gate: who, where, when, how, and whether it was approved. */
@Entity
@Table(name = "site_security_logs")
@Getter
@Setter
@NoArgsConstructor
public class LogEntryEntity extends BaseEntity {

    /** Business reference shown on screen ("LOG-8821"). */
    @Column(nullable = false, unique = true, length = 32)
    private String ref;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    /** The person, {@code null} when the gate could not identify anyone. */
    @Column(name = "person_id")
    private Long personId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private HolderType type;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "zone_id", nullable = false)
    private ZoneEntity zone;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private AccessAction action;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private AccessOutcome status;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "gate_id")
    private GateEntity gate;

    @Enumerated(EnumType.STRING)
    @Column(length = 32)
    private AccessMethod method;

    @Column(length = 200)
    private String note;
}
