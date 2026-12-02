package com.infineonbit.sustainablefarm.modules.sitesecurity.repository;

import com.infineonbit.sustainablefarm.modules.sitesecurity.entity.AccessOutcome;
import com.infineonbit.sustainablefarm.modules.sitesecurity.entity.HolderType;
import com.infineonbit.sustainablefarm.modules.sitesecurity.entity.LogEntryEntity;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface LogEntryRepository extends JpaRepository<LogEntryEntity, Long> {

    @Override
    @EntityGraph(attributePaths = {"zone", "gate"})
    List<LogEntryEntity> findAll(Sort sort);

    @EntityGraph(attributePaths = {"zone", "gate"})
    List<LogEntryEntity> findByStatus(AccessOutcome status, Sort sort);

    @EntityGraph(attributePaths = {"zone", "gate"})
    List<LogEntryEntity> findByType(HolderType type, Sort sort);

    long countByStatus(AccessOutcome status);
}
