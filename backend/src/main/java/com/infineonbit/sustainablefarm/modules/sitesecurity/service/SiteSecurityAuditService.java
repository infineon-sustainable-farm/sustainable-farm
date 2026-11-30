package com.infineonbit.sustainablefarm.modules.sitesecurity.service;

import com.infineonbit.sustainablefarm.modules.sitesecurity.config.SiteSecurityPrincipal;
import com.infineonbit.sustainablefarm.modules.sitesecurity.entity.SiteSecurityAuditAction;
import com.infineonbit.sustainablefarm.modules.sitesecurity.entity.SiteSecurityAuditEventEntity;
import com.infineonbit.sustainablefarm.modules.sitesecurity.repository.SiteSecurityAuditEventRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/** Records every administrative change of a credential, in the transaction of the change. */
@Service
@RequiredArgsConstructor
public class SiteSecurityAuditService {

    private static final Logger log = LoggerFactory.getLogger(SiteSecurityAuditService.class);

    private final SiteSecurityAuditEventRepository repository;

    /**
     * Records a change made by an admin.
     *
     * @throws IllegalStateException when the actor is not an admin: only admins change credentials
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void record(SiteSecurityPrincipal actor, SiteSecurityAuditAction action, Long credentialId, String detail) {
        if (actor == null || !actor.isAdmin()) {
            throw new IllegalStateException("An administrative change needs an admin.");
        }
        repository.save(new SiteSecurityAuditEventEntity(Instant.now(), actor.operatorId(), action, credentialId,
                detail == null || detail.length() <= 64 ? detail : detail.substring(0, 64)));
        log.info("Site Security audit: {} on credential {} by {}", action, credentialId,
                actor.operatorId() == null ? "the development identity" : "operator " + actor.operatorId());
    }
}
