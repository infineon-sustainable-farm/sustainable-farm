package com.infineonbit.sustainablefarm.modules.identity.repository;

import com.infineonbit.sustainablefarm.modules.identity.entity.ModuleRoleAssignment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface ModuleRoleAssignmentRepository extends JpaRepository<ModuleRoleAssignment, Long> {

    List<ModuleRoleAssignment> findByPersonId(Long personId);

    List<ModuleRoleAssignment> findByPersonIdIn(Collection<Long> personIds);

    @Modifying
    void deleteByPersonIdAndModule(Long personId, String module);
}
