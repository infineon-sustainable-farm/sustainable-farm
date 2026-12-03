package com.infineonbit.sustainablefarm.modules.visitormanagement.controller;

import com.infineonbit.sustainablefarm.core.security.RequiresModuleRole;
import com.infineonbit.sustainablefarm.modules.visitormanagement.dto.VisitorRequest;
import com.infineonbit.sustainablefarm.modules.visitormanagement.dto.VisitorResponse;
import com.infineonbit.sustainablefarm.modules.visitormanagement.service.RegistrationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

import static com.infineonbit.sustainablefarm.modules.visitormanagement.config.VisitorManagementRoleCatalog.MANAGER;
import static com.infineonbit.sustainablefarm.modules.visitormanagement.config.VisitorManagementRoleCatalog.MODULE;
import static com.infineonbit.sustainablefarm.modules.visitormanagement.config.VisitorManagementRoleCatalog.RECEPTION;

@RestController
@RequestMapping("/api/visitor-management/visitors")
public class VisitorController {

    private final RegistrationService registrationService;

    public VisitorController(RegistrationService registrationService) {
        this.registrationService = registrationService;
    }

    @RequiresModuleRole(module = MODULE, value = {RECEPTION, MANAGER})
    @GetMapping
    public Object list(@RequestParam(required = false) Integer page,
                       @RequestParam(required = false) Integer size) {
        if (page != null) {
            return registrationService.listVisitors(page, size == null ? 20 : size);
        }
        return registrationService.listVisitors();
    }

    @RequiresModuleRole(module = MODULE, value = {RECEPTION, MANAGER})
    @GetMapping("/{id}")
    public VisitorResponse get(@PathVariable Long id) {
        return registrationService.getVisitor(id);
    }

    @RequiresModuleRole(module = MODULE, value = {RECEPTION, MANAGER})
    @PostMapping
    public ResponseEntity<VisitorResponse> create(@Valid @RequestBody VisitorRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(registrationService.createVisitor(request));
    }

    @RequiresModuleRole(module = MODULE, value = {RECEPTION, MANAGER})
    @PutMapping("/{id}")
    public VisitorResponse update(@PathVariable Long id, @Valid @RequestBody VisitorRequest request) {
        return registrationService.updateVisitor(id, request);
    }

    @RequiresModuleRole(module = MODULE, value = {RECEPTION, MANAGER})
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        registrationService.deleteVisitor(id);
        return ResponseEntity.noContent().build();
    }

}
