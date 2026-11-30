package com.infineonbit.sustainablefarm.modules.sitesecurity.repository;

import com.infineonbit.sustainablefarm.modules.sitesecurity.entity.CredentialNotificationStatus;
import com.infineonbit.sustainablefarm.modules.sitesecurity.entity.CredentialStatus;
import com.infineonbit.sustainablefarm.modules.sitesecurity.entity.SiteSecurityCredential;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Repository
public interface SiteSecurityCredentialRepository extends JpaRepository<SiteSecurityCredential, Long> {

    boolean existsByPersonId(Long personId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from SiteSecurityCredential c where c.id = :id")
    Optional<SiteSecurityCredential> lockById(@Param("id") Long id);

    @Transactional
    @Modifying
    @Query("update SiteSecurityCredential c set c.notificationStatus = :status where c.id = :id")
    void updateNotificationStatus(@Param("id") Long id, @Param("status") CredentialNotificationStatus status);

    /** The result of the grant email, unless the credential was revoked in the meantime. */
    @Transactional
    @Modifying
    @Query("update SiteSecurityCredential c set c.notificationStatus = :status "
            + "where c.id = :id and c.status <> :revoked")
    void updateGrantNotificationStatus(@Param("id") Long id, @Param("status") CredentialNotificationStatus status,
            @Param("revoked") CredentialStatus revoked);
}
