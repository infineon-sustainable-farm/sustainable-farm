package com.infineonbit.sustainablefarm.modules.identity.repository;

import com.infineonbit.sustainablefarm.modules.identity.entity.AccountToken;
import com.infineonbit.sustainablefarm.modules.identity.entity.TokenPurpose;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;

@Repository
public interface AccountTokenRepository extends JpaRepository<AccountToken, Long> {

    Optional<AccountToken> findByTokenHash(String tokenHash);

    /** Retires the open links of an account for a purpose, when a new one is issued or one is used. */
    @Modifying
    @Query("update AccountToken t set t.usedAt = :now where t.accountId = :accountId and t.purpose = :purpose and t.usedAt is null")
    void retire(@Param("accountId") Long accountId, @Param("purpose") TokenPurpose purpose, @Param("now") Instant now);
}
