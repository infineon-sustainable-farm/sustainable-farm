package com.infineonbit.sustainablefarm.modules.sitesecurity.repository;

import com.infineonbit.sustainablefarm.modules.sitesecurity.entity.SiteSecurityOperatorEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface SiteSecurityOperatorRepository extends JpaRepository<SiteSecurityOperatorEntity, Long> {

    Optional<SiteSecurityOperatorEntity> findByPersonId(Long personId);
}
