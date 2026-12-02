package com.infineonbit.sustainablefarm.modules.identity.repository;

import com.infineonbit.sustainablefarm.modules.identity.entity.ModuleRoleAssignment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ModuleRoleAssignmentRepository extends JpaRepository<ModuleRoleAssignment, Long> {

    List<ModuleRoleAssignment> findByPersonId(Long personId);

    @Modifying
    void deleteByPersonIdAndModule(Long personId, String module);
}
