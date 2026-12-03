package com.infineonbit.sustainablefarm.modules.visitormanagement.controller;

import com.infineonbit.sustainablefarm.core.security.RequiresModuleRole;
import com.infineonbit.sustainablefarm.modules.visitormanagement.dto.BriefingDeliverRequest;
import com.infineonbit.sustainablefarm.modules.visitormanagement.dto.BriefingResponse;
import com.infineonbit.sustainablefarm.modules.visitormanagement.service.GuideScope;
import com.infineonbit.sustainablefarm.modules.visitormanagement.service.RegistrationService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static com.infineonbit.sustainablefarm.modules.visitormanagement.config.VisitorManagementRoleCatalog.GUIDE;
import static com.infineonbit.sustainablefarm.modules.visitormanagement.config.VisitorManagementRoleCatalog.MANAGER;
import static com.infineonbit.sustainablefarm.modules.visitormanagement.config.VisitorManagementRoleCatalog.MODULE;
import static com.infineonbit.sustainablefarm.modules.visitormanagement.config.VisitorManagementRoleCatalog.RECEPTION;

@RestController
@RequestMapping("/api/visitor-management")
public class BriefingController {

    private final RegistrationService registrationService;
    private final GuideScope guideScope;

    public BriefingController(RegistrationService registrationService, GuideScope guideScope) {
        this.registrationService = registrationService;
        this.guideScope = guideScope;
    }

    @RequiresModuleRole(module = MODULE, value = {GUIDE, RECEPTION, MANAGER})
    @GetMapping("/registrations/{registrationId}/briefing")
    public BriefingResponse get(@PathVariable Long registrationId) {
        guideScope.checkRegistration(registrationId);
        return registrationService.getBriefingForRegistration(registrationId);
    }

    @RequiresModuleRole(module = MODULE, value = {GUIDE, RECEPTION, MANAGER})
    @PatchMapping("/registrations/{registrationId}/briefing/deliver")
    public BriefingResponse deliver(@PathVariable Long registrationId,
                                    @Valid @RequestBody BriefingDeliverRequest request) {
        guideScope.checkRegistration(registrationId);
        return registrationService.deliverBriefing(registrationId, request);
    }
}