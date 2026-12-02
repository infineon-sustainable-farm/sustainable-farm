package com.infineonbit.sustainablefarm.modules.sitesecurity.entity;

import com.infineonbit.sustainablefarm.core.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

import java.time.Instant;

/**
 * One administrative change of Site Security, never updated: who did what to which credential.
 * The actor is an operator, or nobody ({@code null}) for the development identity.
 */
@Entity
@Immutable
@Table(name = "site_security_audit_events")
@Getter
@NoArgsConstructor
public class SiteSecurityAuditEventEntity extends BaseEntity {

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    /** The operator who made the change, {@code null} for the development identity. */
    @Column(name = "actor_operator_id")
    private Long actorOperatorId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private SiteSecurityAuditAction action;

    @Column(name = "credential_id", nullable = false)
    private Long credentialId;

    @Column(length = 64)
    private String detail;

    public SiteSecurityAuditEventEntity(Instant occurredAt, Long actorOperatorId, SiteSecurityAuditAction action,
            Long credentialId, String detail) {
        this.occurredAt = occurredAt;
        this.actorOperatorId = actorOperatorId;
        this.action = action;
        this.credentialId = credentialId;
        this.detail = detail;
    }
}
