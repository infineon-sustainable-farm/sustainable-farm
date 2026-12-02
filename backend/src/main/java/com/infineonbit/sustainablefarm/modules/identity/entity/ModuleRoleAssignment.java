package com.infineonbit.sustainablefarm.modules.identity.entity;

import com.infineonbit.sustainablefarm.core.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * A person holds a role in a module ("machinery", "EDITOR"). The roles a module offers are declared
 * by the module ({@code core.security.ModuleRoleCatalog}); identity only stores who holds them.
 */
@Entity
@Table(name = "module_role_assignment")
@Getter
@Setter
@NoArgsConstructor
public class ModuleRoleAssignment extends BaseEntity {

    @Column(name = "person_id", nullable = false)
    private Long personId;

    @Column(nullable = false, length = 40)
    private String module;

    @Column(nullable = false, length = 40)
    private String role;

    public ModuleRoleAssignment(Long personId, String module, String role) {
        this.personId = personId;
        this.module = module;
        this.role = role;
    }
}
