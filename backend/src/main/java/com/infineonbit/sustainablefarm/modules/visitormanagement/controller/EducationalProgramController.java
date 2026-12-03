package com.infineonbit.sustainablefarm.modules.visitormanagement.controller;

import com.infineonbit.sustainablefarm.core.security.RequiresModuleRole;
import com.infineonbit.sustainablefarm.modules.visitormanagement.dto.TourStopRequest;
import com.infineonbit.sustainablefarm.modules.visitormanagement.dto.TourStopResponse;
import com.infineonbit.sustainablefarm.modules.visitormanagement.dto.WorkshopRequest;
import com.infineonbit.sustainablefarm.modules.visitormanagement.dto.WorkshopResponse;
import com.infineonbit.sustainablefarm.modules.visitormanagement.entity.WorkshopStatus;
import com.infineonbit.sustainablefarm.modules.visitormanagement.service.EducationalProgramService;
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

import static com.infineonbit.sustainablefarm.modules.visitormanagement.config.VisitorManagementRoleCatalog.GUIDE;
import static com.infineonbit.sustainablefarm.modules.visitormanagement.config.VisitorManagementRoleCatalog.MANAGER;
import static com.infineonbit.sustainablefarm.modules.visitormanagement.config.VisitorManagementRoleCatalog.MODULE;
import static com.infineonbit.sustainablefarm.modules.visitormanagement.config.VisitorManagementRoleCatalog.RECEPTION;

@RestController
@RequestMapping("/api/visitor-management")
public class EducationalProgramController {

    private final EducationalProgramService programService;

    public EducationalProgramController(EducationalProgramService programService) {
        this.programService = programService;
    }

    @RequiresModuleRole(module = MODULE, value = {GUIDE, RECEPTION, MANAGER})
    @GetMapping("/tour-stops")
    public Object stops(@RequestParam(required = false) Integer page,
                        @RequestParam(required = false) Integer size) {
        if (page != null) {
            return programService.listStops(page, size == null ? 20 : size);
        }
        return programService.listStops();
    }

    @RequiresModuleRole(module = MODULE, value = {MANAGER})
    @PostMapping("/tour-stops")
    public ResponseEntity<TourStopResponse> createStop(@Valid @RequestBody TourStopRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(programService.createStop(request));
    }

    @RequiresModuleRole(module = MODULE, value = {MANAGER})
    @PutMapping("/tour-stops/{id}")
    public TourStopResponse updateStop(@PathVariable Long id, @Valid @RequestBody TourStopRequest request) {
        return programService.updateStop(id, request);
    }

    @RequiresModuleRole(module = MODULE, value = {MANAGER})
    @DeleteMapping("/tour-stops/{id}")
    public ResponseEntity<Void> deactivateStop(@PathVariable Long id) {
        programService.deactivateStop(id);
        return ResponseEntity.noContent().build();
    }

    @RequiresModuleRole(module = MODULE, value = {GUIDE, RECEPTION, MANAGER})
    @GetMapping("/workshops")
    public Object workshops(@RequestParam(required = false) WorkshopStatus status,
                            @RequestParam(required = false) Integer page,
                            @RequestParam(required = false) Integer size) {
        if (page != null) {
            return programService.listWorkshops(status, page, size == null ? 20 : size);
        }
        return programService.listWorkshops(status);
    }

    @RequiresModuleRole(module = MODULE, value = {MANAGER})
    @PostMapping("/workshops")
    public ResponseEntity<WorkshopResponse> createWorkshop(@Valid @RequestBody WorkshopRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(programService.createWorkshop(request));
    }

    @RequiresModuleRole(module = MODULE, value = {MANAGER})
    @PutMapping("/workshops/{id}")
    public WorkshopResponse updateWorkshop(@PathVariable Long id, @Valid @RequestBody WorkshopRequest request) {
        return programService.updateWorkshop(id, request);
    }

    @RequiresModuleRole(module = MODULE, value = {MANAGER})
    @PostMapping("/workshops/{id}/publish")
    public WorkshopResponse publishWorkshop(@PathVariable Long id) {
        return programService.publishWorkshop(id);
    }

    @RequiresModuleRole(module = MODULE, value = {MANAGER})
    @PostMapping("/workshops/{id}/deactivate")
    public WorkshopResponse deactivateWorkshop(@PathVariable Long id) {
        return programService.deactivateWorkshop(id);
    }
}