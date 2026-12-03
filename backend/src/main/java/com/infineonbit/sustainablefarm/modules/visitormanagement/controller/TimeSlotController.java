package com.infineonbit.sustainablefarm.modules.visitormanagement.controller;

import com.infineonbit.sustainablefarm.core.security.RequiresModuleRole;
import com.infineonbit.sustainablefarm.modules.visitormanagement.dto.AvailabilityResponse;
import com.infineonbit.sustainablefarm.modules.visitormanagement.dto.StaffResponse;
import com.infineonbit.sustainablefarm.modules.visitormanagement.dto.TimeSlotRequest;
import com.infineonbit.sustainablefarm.modules.visitormanagement.dto.TimeSlotResponse;
import com.infineonbit.sustainablefarm.modules.visitormanagement.entity.StaffRole;
import com.infineonbit.sustainablefarm.modules.visitormanagement.service.GuideScope;
import com.infineonbit.sustainablefarm.modules.visitormanagement.service.SchedulingService;
import com.infineonbit.sustainablefarm.modules.visitormanagement.service.StaffService;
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

import java.time.LocalDate;
import java.util.List;

import static com.infineonbit.sustainablefarm.modules.visitormanagement.config.VisitorManagementRoleCatalog.GUIDE;
import static com.infineonbit.sustainablefarm.modules.visitormanagement.config.VisitorManagementRoleCatalog.MANAGER;
import static com.infineonbit.sustainablefarm.modules.visitormanagement.config.VisitorManagementRoleCatalog.MODULE;
import static com.infineonbit.sustainablefarm.modules.visitormanagement.config.VisitorManagementRoleCatalog.RECEPTION;

@RestController
@RequestMapping("/api/visitor-management/time-slots")
public class TimeSlotController {

    private final SchedulingService schedulingService;
    private final StaffService staffService;
    private final GuideScope guideScope;

    public TimeSlotController(SchedulingService schedulingService, StaffService staffService, GuideScope guideScope) {
        this.schedulingService = schedulingService;
        this.staffService = staffService;
        this.guideScope = guideScope;
    }

    @RequiresModuleRole(module = MODULE, value = {GUIDE, RECEPTION, MANAGER})
    @GetMapping
    public Object list(@RequestParam(required = false) LocalDate date,
                       @RequestParam(required = false) Integer page,
                       @RequestParam(required = false) Integer size) {
        // A guide sees only the slots it leads (GuideScope).
        if (date != null) {
            return guideScope.keepOwn(schedulingService.findByDate(date), TimeSlotResponse::getGuideId);
        }
        if (page != null) {
            int pageSize = size == null ? 20 : size;
            return guideScope.restrictedGuideId()
                    .<Object>map(guideId -> schedulingService.findAllOfGuide(guideId, page, pageSize))
                    .orElseGet(() -> schedulingService.findAll(page, pageSize));
        }
        return guideScope.keepOwn(schedulingService.findAll(), TimeSlotResponse::getGuideId);
    }

    /**
     * The active guides, for the guide filter and the slot form: the screens of the slots need them
     * while the staff directory is for MANAGER only.
     */
    @RequiresModuleRole(module = MODULE, value = {GUIDE, RECEPTION, MANAGER})
    @GetMapping("/guides")
    public List<StaffResponse> guides() {
        return staffService.list().stream()
                .filter(member -> member.getRole() == StaffRole.GUIDE && member.isActive())
                .toList();
    }

    @RequiresModuleRole(module = MODULE, value = {GUIDE, RECEPTION, MANAGER})
    @GetMapping("/{id:\\d+}")
    public TimeSlotResponse get(@PathVariable Long id) {
        guideScope.checkSlot(id);
        return schedulingService.findById(id);
    }

    @RequiresModuleRole(module = MODULE, value = {RECEPTION, MANAGER})
    @PostMapping
    public ResponseEntity<TimeSlotResponse> create(@Valid @RequestBody TimeSlotRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(schedulingService.create(request));
    }

    @RequiresModuleRole(module = MODULE, value = {RECEPTION, MANAGER})
    @PutMapping("/{id}")
    public TimeSlotResponse update(@PathVariable Long id,
                                   @Valid @RequestBody TimeSlotRequest request) {
        return schedulingService.update(id, request);
    }

    @RequiresModuleRole(module = MODULE, value = {RECEPTION, MANAGER})
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> cancel(@PathVariable Long id) {
        schedulingService.cancel(id);
        return ResponseEntity.noContent().build();
    }

    @RequiresModuleRole(module = MODULE, value = {RECEPTION, MANAGER})
    @PostMapping("/{id}/assign-guide")
    public TimeSlotResponse assignGuide(@PathVariable Long id,
                                        @RequestParam Long guideId) {
        return schedulingService.assignGuide(id, guideId);
    }

    @RequiresModuleRole(module = MODULE, value = {GUIDE, RECEPTION, MANAGER})
    @GetMapping("/availability")
    public List<AvailabilityResponse> availability(@RequestParam LocalDate date) {
        return guideScope.keepOwn(schedulingService.getAvailability(date), AvailabilityResponse::getGuideId);
    }
}
