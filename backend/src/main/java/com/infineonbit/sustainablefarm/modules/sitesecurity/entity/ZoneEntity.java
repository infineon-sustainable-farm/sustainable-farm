package com.infineonbit.sustainablefarm.modules.sitesecurity.entity;

import com.infineonbit.sustainablefarm.core.entity.BaseEntity;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * A clearance zone of the site: open, controlled, restricted or critical. A level covers the
 * zones below it. It is not a zone of the farm referential (irrigation areas): it is a security
 * clearance. The API designates a zone by its {@code code}.
 */
@Entity
@Table(name = "site_security_zones")
@Getter
@Setter
@NoArgsConstructor
public class ZoneEntity extends BaseEntity {

    @Column(nullable = false, unique = true, length = 32)
    private String code;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(length = 150)
    private String tagline;

    /** Descriptive state shown on the zone card ("Monitored", "Locked Down"). */
    @Column(length = 50)
    private String status;

    @Column(length = 500)
    private String description;

    @ElementCollection
    @CollectionTable(name = "site_security_zone_requirements", joinColumns = @JoinColumn(name = "zone_id"))
    @OrderColumn(name = "position")
    @Column(name = "requirement", nullable = false, length = 200)
    private List<String> requirements = new ArrayList<>();

    public ZoneEntity(String code, String name, String tagline, String status, String description,
            List<String> requirements) {
        this.code = code;
        this.name = name;
        this.tagline = tagline;
        this.status = status;
        this.description = description;
        this.requirements = new ArrayList<>(requirements);
    }
}
