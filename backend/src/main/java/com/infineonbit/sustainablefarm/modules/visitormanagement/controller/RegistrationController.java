package com.infineonbit.sustainablefarm.modules.visitormanagement.controller;

import com.infineonbit.sustainablefarm.core.security.RequiresModuleRole;
import com.infineonbit.sustainablefarm.modules.visitormanagement.dto.RegistrationRequest;
import com.infineonbit.sustainablefarm.modules.visitormanagement.dto.RegistrationResponse;
import com.infineonbit.sustainablefarm.modules.visitormanagement.service.GuideScope;
import com.infineonbit.sustainablefarm.modules.visitormanagement.service.RegistrationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

import static com.infineonbit.sustainablefarm.modules.visitormanagement.config.VisitorManagementRoleCatalog.GUIDE;
import static com.infineonbit.sustainablefarm.modules.visitormanagement.config.VisitorManagementRoleCatalog.MANAGER;
import static com.infineonbit.sustainablefarm.modules.visitormanagement.config.VisitorManagementRoleCatalog.MODULE;
import static com.infineonbit.sustainablefarm.modules.visitormanagement.config.VisitorManagementRoleCatalog.RECEPTION;

@RestController
@RequestMapping("/api/visitor-management/registrations")
public class RegistrationController {

    private final RegistrationService registrationService;
    private final GuideScope guideScope;

    public RegistrationController(RegistrationService registrationService, GuideScope guideScope) {
        this.registrationService = registrationService;
        this.guideScope = guideScope;
    }

    @RequiresModuleRole(module = MODULE, value = {GUIDE, RECEPTION, MANAGER})
    @GetMapping
    public Object list(@RequestParam(required = false) Long timeSlotId,
                       @RequestParam(required = false) LocalDate date,
                       @RequestParam(required = false) Boolean prospect,
                       @RequestParam(required = false) Integer page,
                       @RequestParam(required = false) Integer size) {
        // A guide sees only the registrations of the slots it leads (GuideScope).
        if (Boolean.TRUE.equals(prospect)) {
            return guideScope.keepOwnBySlot(registrationService.getProspects(), RegistrationResponse::getTimeSlotId);
        }
        if (timeSlotId != null) {
            guideScope.checkSlot(timeSlotId);
            return registrationService.getRegistrationsBySlot(timeSlotId);
        }
        if (date != null) {
            return guideScope.keepOwnBySlot(registrationService.getRegistrationsByDate(date),
                    RegistrationResponse::getTimeSlotId);
        }
        if (page != null) {
            int pageSize = size == null ? 20 : size;
            return guideScope.restrictedGuideId()
                    .<Object>map(guideId -> registrationService.listRegistrationsOfGuide(guideId, page, pageSize))
                    .orElseGet(() -> registrationService.listRegistrations(page, pageSize));
        }
        return List.of();
    }

    @RequiresModuleRole(module = MODULE, value = {GUIDE, RECEPTION, MANAGER})
    @GetMapping("/{id}")
    public RegistrationResponse get(@PathVariable Long id) {
        guideScope.checkRegistration(id);
        return registrationService.getRegistration(id);
    }

    @RequiresModuleRole(module = MODULE, value = {RECEPTION, MANAGER})
    @PostMapping
    public ResponseEntity<RegistrationResponse> create(@Valid @RequestBody RegistrationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(registrationService.register(request));
    }

    @RequiresModuleRole(module = MODULE, value = {RECEPTION, MANAGER})
    @PatchMapping("/{id}/approve")
    public RegistrationResponse approve(@PathVariable Long id) {
        return registrationService.approve(id);
    }

    @RequiresModuleRole(module = MODULE, value = {RECEPTION, MANAGER})
    @PatchMapping("/{id}/reject")
    public RegistrationResponse reject(@PathVariable Long id) {
        return registrationService.reject(id);
    }

    @RequiresModuleRole(module = MODULE, value = {RECEPTION, MANAGER})
    @PatchMapping("/{id}/check-in")
    public RegistrationResponse checkIn(@PathVariable Long id) {
        return registrationService.checkIn(id);
    }

    @RequiresModuleRole(module = MODULE, value = {RECEPTION, MANAGER})
    @PatchMapping("/{id}/cancel")
    public RegistrationResponse cancel(@PathVariable Long id) {
        return registrationService.cancel(id);
    }
}