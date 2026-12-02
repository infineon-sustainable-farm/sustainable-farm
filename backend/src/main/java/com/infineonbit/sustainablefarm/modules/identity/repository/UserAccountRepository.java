package com.infineonbit.sustainablefarm.modules.identity.repository;

import com.infineonbit.sustainablefarm.modules.identity.entity.AccountStatus;
import com.infineonbit.sustainablefarm.modules.identity.entity.GlobalRole;
import com.infineonbit.sustainablefarm.modules.identity.entity.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface UserAccountRepository extends JpaRepository<UserAccount, Long> {

    Optional<UserAccount> findByEmail(String email);

    Optional<UserAccount> findByPersonId(Long personId);

    List<UserAccount> findByPersonIdIn(Collection<Long> personIds);

    boolean existsByEmail(String email);

    long countByGlobalRoleAndStatus(GlobalRole globalRole, AccountStatus status);
}
