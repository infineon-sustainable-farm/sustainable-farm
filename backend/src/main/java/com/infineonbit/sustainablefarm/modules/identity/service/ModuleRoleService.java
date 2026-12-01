package com.infineonbit.sustainablefarm.modules.identity.service;

import com.infineonbit.sustainablefarm.modules.identity.config.IdentityEnabled;
import com.infineonbit.sustainablefarm.modules.identity.dto.IdentityDtos.Catalog;
import com.infineonbit.sustainablefarm.modules.identity.entity.ModuleRoleAssignment;
import com.infineonbit.sustainablefarm.modules.identity.repository.ModuleRoleAssignmentRepository;
import com.infineonbit.sustainablefarm.core.exception.BadRequestException;
import com.infineonbit.sustainablefarm.core.security.ModuleRoleCatalog;
import com.infineonbit.sustainablefarm.modules.staff.api.PersonDirectory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Who holds which module role. The roles offered come from the catalogs the modules declare
 * ({@link ModuleRoleCatalog} beans); a role that no catalog offers cannot be granted.
 */
@Service
@IdentityEnabled
@Transactional(readOnly = true)
public class ModuleRoleService {

    private final List<ModuleRoleCatalog> catalogs;
    private final ModuleRoleAssignmentRepository assignments;
    private final PersonDirectory personDirectory;

    public ModuleRoleService(ObjectProvider<ModuleRoleCatalog> catalogs, ModuleRoleAssignmentRepository assignments,
            PersonDirectory personDirectory) {
        this.catalogs = catalogs.orderedStream().sorted(Comparator.comparing(ModuleRoleCatalog::module)).toList();
        this.assignments = assignments;
        this.personDirectory = personDirectory;
    }

    public List<Catalog> catalogs() {
        return catalogs.stream().map(c -> new Catalog(c.module(), c.roles())).toList();
    }

    /** The roles of a person by module, limited to the roles the catalogs still offer. */
    public Map<String, Set<String>> rolesOf(Long personId) {
        Map<String, Set<String>> roles = new TreeMap<>();
        for (ModuleRoleAssignment a : assignments.findByPersonId(personId)) {
            if (catalog(a.getModule()).map(c -> c.offers(a.getRole())).orElse(false)) {
                roles.computeIfAbsent(a.getModule(), m -> new TreeSet<>()).add(a.getRole());
            }
        }
        return roles;
    }

    /** Replaces the roles of a person in one module. */
    @Transactional
    public Map<String, Set<String>> replace(Long personId, String module, Set<String> roles) {
        personDirectory.requireExisting(personId);
        ModuleRoleCatalog catalog = catalog(module)
                .orElseThrow(() -> new BadRequestException("Unknown module " + module + ": it declares no roles."));
        for (String role : roles) {
            if (!catalog.offers(role)) {
                throw new BadRequestException("The module " + module + " offers no role " + role + ".");
            }
        }
        assignments.deleteByPersonIdAndModule(personId, module);
        assignments.flush();
        roles.forEach(role -> assignments.save(new ModuleRoleAssignment(personId, module, role)));
        return rolesOf(personId);
    }

    private Optional<ModuleRoleCatalog> catalog(String module) {
        return catalogs.stream().filter(c -> c.module().equals(module)).findFirst();
    }
}
