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

/** A gate of the site, opening on one clearance zone. The API designates it by its {@code code}. */
@Entity
@Table(name = "site_security_gates")
@Getter
@Setter
@NoArgsConstructor
public class GateEntity extends BaseEntity {

    @Column(nullable = false, unique = true, length = 32)
    private String code;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(name = "short_name", nullable = false, length = 50)
    private String shortName;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "zone_id", nullable = false)
    private ZoneEntity zone;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private GateStatus status;

    @Column(length = 200)
    private String detail;

    public GateEntity(String code, String name, String shortName, ZoneEntity zone, GateStatus status, String detail) {
        this.code = code;
        this.name = name;
        this.shortName = shortName;
        this.zone = zone;
        this.status = status;
        this.detail = detail;
    }
}
