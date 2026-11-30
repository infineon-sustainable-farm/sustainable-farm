package com.infineonbit.sustainablefarm.modules.sitesecurity.repository;

import com.infineonbit.sustainablefarm.modules.sitesecurity.entity.SiteSecurityAuditEventEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SiteSecurityAuditEventRepository extends JpaRepository<SiteSecurityAuditEventEntity, Long> {

    List<SiteSecurityAuditEventEntity> findByCredentialIdOrderByOccurredAtAsc(Long credentialId);
}
