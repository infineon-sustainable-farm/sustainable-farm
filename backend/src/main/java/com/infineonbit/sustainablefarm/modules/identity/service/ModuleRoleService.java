package com.infineonbit.sustainablefarm.modules.identity.service;

import com.infineonbit.sustainablefarm.core.exception.BadRequestException;
import com.infineonbit.sustainablefarm.core.security.ModuleRoleCatalog;
import com.infineonbit.sustainablefarm.modules.identity.config.IdentityEnabled;
import com.infineonbit.sustainablefarm.modules.identity.dto.IdentityDtos.Catalog;
import com.infineonbit.sustainablefarm.modules.identity.dto.IdentityDtos.ModuleAccess;
import com.infineonbit.sustainablefarm.modules.identity.entity.ModuleRoleAssignment;
import com.infineonbit.sustainablefarm.modules.identity.repository.ModuleRoleAssignmentRepository;
import com.infineonbit.sustainablefarm.modules.staff.api.PersonDirectory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * Who holds which module role: one role per person and module (ADR 0005). The roles offered come
 * from the catalogs the modules declare ({@link ModuleRoleCatalog} beans); a role that no catalog
 * offers cannot be granted, and a stored role a catalog no longer offers is ignored.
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
        return catalogs.stream().map(c -> new Catalog(c.module(), c.roles(), c.sharedReads())).toList();
    }

    /** The role of a person in each module, limited to the roles the catalogs still offer. */
    public Map<String, String> rolesOf(Long personId) {
        return toRoles(assignments.findByPersonId(personId));
    }

    /** The roles of several people, by person; people without a role are absent. */
    public Map<Long, Map<String, String>> rolesOf(Collection<Long> personIds) {
        Map<Long, List<ModuleRoleAssignment>> byPerson = new HashMap<>();
        if (!personIds.isEmpty()) {
            assignments.findByPersonIdIn(personIds)
                    .forEach(a -> byPerson.computeIfAbsent(a.getPersonId(), id -> new ArrayList<>()).add(a));
        }
        Map<Long, Map<String, String>> roles = new HashMap<>();
        byPerson.forEach((personId, held) -> roles.put(personId, toRoles(held)));
        return roles;
    }

    /** The modules a user may open, with its role and whether it writes; every module for an admin. */
    public Map<String, ModuleAccess> accessOf(Long personId, boolean platformAdmin) {
        Map<String, ModuleAccess> access = new TreeMap<>();
        if (platformAdmin) {
            catalogs.forEach(c -> {
                String strongest = c.roles().get(c.roles().size() - 1).code();
                access.put(c.module(), new ModuleAccess(strongest, true));
            });
            return access;
        }
        rolesOf(personId).forEach((module, role) ->
                catalog(module).ifPresent(c -> access.put(module, new ModuleAccess(role, c.writes(role)))));
        return access;
    }

    /** Sets the role of a person in one module; {@code null} removes its access to the module. */
    @Transactional
    public Map<String, String> set(Long personId, String module, String role) {
        personDirectory.requireExisting(personId);
        ModuleRoleCatalog catalog = catalog(module)
                .orElseThrow(() -> new BadRequestException("Unknown module " + module + ": it declares no roles."));
        if (role != null && !catalog.offers(role)) {
            throw new BadRequestException("The module " + module + " offers no role " + role + ".");
        }
        assignments.deleteByPersonIdAndModule(personId, module);
        assignments.flush();
        if (role != null) {
            assignments.save(new ModuleRoleAssignment(personId, module, role));
        }
        return rolesOf(personId);
    }

    private Map<String, String> toRoles(List<ModuleRoleAssignment> held) {
        Map<String, String> roles = new TreeMap<>();
        for (ModuleRoleAssignment a : held) {
            Optional<ModuleRoleCatalog> catalog = catalog(a.getModule());
            if (catalog.map(c -> c.offers(a.getRole())).orElse(false)) {
                roles.merge(a.getModule(), a.getRole(),
                        (kept, other) -> catalog.get().rank(other) > catalog.get().rank(kept) ? other : kept);
            }
        }
        return roles;
    }

    private Optional<ModuleRoleCatalog> catalog(String module) {
        return catalogs.stream().filter(c -> c.module().equals(module)).findFirst();
    }
}
