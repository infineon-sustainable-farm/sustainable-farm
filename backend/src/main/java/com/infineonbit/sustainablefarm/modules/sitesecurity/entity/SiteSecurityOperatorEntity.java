package com.infineonbit.sustainablefarm.modules.sitesecurity.entity;

import com.infineonbit.sustainablefarm.core.entity.BaseEntity;
import com.infineonbit.sustainablefarm.modules.sitesecurity.config.SiteSecurityPrincipal;
import com.infineonbit.sustainablefarm.modules.sitesecurity.config.SiteSecurityRole;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * A person of the shared directory who works in Site Security, with its module role, its read
 * permissions and the zones it covers. The identity itself comes from the platform.
 */
@Entity
@Table(name = "site_security_operators")
@Getter
@Setter
@NoArgsConstructor
public class SiteSecurityOperatorEntity extends BaseEntity {

    @Column(name = "person_id", nullable = false, unique = true)
    private Long personId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private SiteSecurityRole role;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "site_security_operator_permissions", joinColumns = @JoinColumn(name = "operator_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "permission", nullable = false, length = 32)
    private Set<Permission> permissions = new HashSet<>();

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(name = "site_security_operator_zones",
            joinColumns = @JoinColumn(name = "operator_id"),
            inverseJoinColumns = @JoinColumn(name = "zone_id"))
    private Set<ZoneEntity> zones = new HashSet<>();

    public SiteSecurityPrincipal toPrincipal() {
        return new SiteSecurityPrincipal(getId(), role, permissions,
                zones.stream().map(ZoneEntity::getCode).collect(Collectors.toSet()));
    }
}
