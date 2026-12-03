package com.infineonbit.sustainablefarm.modules.producttransformation.dryingrun.controller;

import com.infineonbit.sustainablefarm.core.security.RequiresModuleRole;
import com.infineonbit.sustainablefarm.modules.producttransformation.config.ProductTransformationRoleCatalog;
import com.infineonbit.sustainablefarm.modules.producttransformation.dashboard.service.DtoMapper;
import com.infineonbit.sustainablefarm.modules.producttransformation.operator.service.SignedInOperator;
import com.infineonbit.sustainablefarm.modules.producttransformation.dryingrun.dto.request.DryingRunCreateRequest;
import com.infineonbit.sustainablefarm.modules.producttransformation.dryingrun.dto.request.DryingRunUpdateRequest;
import com.infineonbit.sustainablefarm.modules.producttransformation.dryingrun.dto.response.DryingRunResponse;
import com.infineonbit.sustainablefarm.modules.producttransformation.batch.model.Batch;
import com.infineonbit.sustainablefarm.modules.producttransformation.dryingrun.model.DryingRun;
import com.infineonbit.sustainablefarm.modules.producttransformation.equipment.model.Equipment;
import com.infineonbit.sustainablefarm.modules.producttransformation.operator.model.Operator;
import com.infineonbit.sustainablefarm.modules.producttransformation.batch.repository.BatchRepository;
import com.infineonbit.sustainablefarm.modules.producttransformation.equipment.service.EquipmentService;
import com.infineonbit.sustainablefarm.modules.producttransformation.dryingrun.service.DryingRunService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * REST Controller for DryingRun operations
 * 
 * @author Abdoul Ben Fatao SANON
 * @version 1.0.0
 */
@RestController
@RequestMapping("/api/product-transformation/drying-runs")
@Tag(name = "Drying Management", description = "APIs for managing drying process records")
public class DryingRunController {

    private final DryingRunService dryingRunService;
    private final BatchRepository batchRepository;
    private final EquipmentService equipmentService;
    private final SignedInOperator signedInOperator;
    private final DtoMapper dtoMapper;

    @Autowired
    public DryingRunController(DryingRunService dryingRunService,
                             BatchRepository batchRepository,
                             EquipmentService equipmentService,
                             SignedInOperator signedInOperator,
                             DtoMapper dtoMapper) {
        this.dryingRunService = dryingRunService;
        this.batchRepository = batchRepository;
        this.equipmentService = equipmentService;
        this.signedInOperator = signedInOperator;
        this.dtoMapper = dtoMapper;
    }

    @PostMapping
    @RequiresModuleRole(module = ProductTransformationRoleCatalog.MODULE,
            value = {ProductTransformationRoleCatalog.OPERATOR, ProductTransformationRoleCatalog.SUPERVISOR})
    @Operation(summary = "Create a new drying run", description = "Creates a new drying process record")
    public ResponseEntity<DryingRunResponse> createDryingRun(@Valid @RequestBody DryingRunCreateRequest request) {
        Batch batch = batchRepository.findByBatchId(request.getBatchId())
                .orElseThrow(() -> new IllegalArgumentException("Batch not found with ID: " + request.getBatchId()));
        
        Equipment equipment = null;
        if (request.getEquipmentId() != null) {
            equipment = equipmentService.findEquipmentById(request.getEquipmentId())
                    .orElseThrow(() -> new IllegalArgumentException("Equipment not found with ID: " + request.getEquipmentId()));
        }
        
        Operator operator = signedInOperator.forNewRecord(request.getOperatorId());

        DryingRun run = dtoMapper.toEntity(request, batch, equipment, operator);
        DryingRun createdRun = dryingRunService.createDryingRun(run);
        DryingRunResponse response = dtoMapper.toResponse(createdRun);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{runId}")
    @Transactional(readOnly = true)
    @Operation(summary = "Get drying run by ID", description = "Retrieves a specific drying run by its ID")
    public ResponseEntity<DryingRunResponse> getDryingRunById(
            @Parameter(description = "Run ID") @PathVariable String runId) {
        DryingRun run = dryingRunService.getDryingRunById(runId);
        DryingRunResponse response = dtoMapper.toResponse(run);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/batch/{batchId}")
    @Transactional(readOnly = true)
    @Operation(summary = "Get drying runs by batch", description = "Retrieves drying runs for a specific batch")
    public ResponseEntity<List<DryingRunResponse>> getDryingRunsByBatch(
            @Parameter(description = "Batch ID") @PathVariable String batchId) {
        List<DryingRun> runs = dryingRunService.getDryingRunsByBatch(batchId);
        List<DryingRunResponse> responses = runs.stream()
                .map(dtoMapper::toResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(responses);
    }

    @GetMapping
    @Transactional(readOnly = true)
    @Operation(summary = "Get all drying runs", description = "Retrieves all drying run records")
    public ResponseEntity<List<DryingRunResponse>> getAllDryingRuns() {
        List<DryingRun> runs = dryingRunService.getAllDryingRuns();
        List<DryingRunResponse> responses = runs.stream()
                .map(dtoMapper::toResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(responses);
    }

    @PutMapping("/{runId}")
    @RequiresModuleRole(module = ProductTransformationRoleCatalog.MODULE,
            value = {ProductTransformationRoleCatalog.OPERATOR, ProductTransformationRoleCatalog.SUPERVISOR})
    @Operation(summary = "Update drying run", description = "Updates an existing drying run")
    public ResponseEntity<DryingRunResponse> updateDryingRun(
            @Parameter(description = "Run ID") @PathVariable String runId,
            @Valid @RequestBody DryingRunUpdateRequest request) {
        DryingRun existingRun = dryingRunService.getDryingRunById(runId);
        
        if (request.getDurationHours() != null) {
            existingRun.setDurationHours(request.getDurationHours());
        }
        if (request.getTargetTemperatureC() != null) {
            existingRun.setTargetTemperatureC(request.getTargetTemperatureC());
        }
        if (request.getActualTemperatureC() != null) {
            existingRun.setActualTemperatureC(request.getActualTemperatureC());
        }
        if (request.getStartMoisturePct() != null) {
            existingRun.setStartMoisturePct(request.getStartMoisturePct());
        }
        if (request.getEndMoisturePct() != null) {
            existingRun.setEndMoisturePct(request.getEndMoisturePct());
        }
        if (request.getEnergyUsageKwh() != null) {
            existingRun.setEnergyUsageKwh(request.getEnergyUsageKwh());
        }
        if (request.getStartTime() != null) {
            existingRun.setStartTime(request.getStartTime());
        }
        if (request.getEndTime() != null) {
            existingRun.setEndTime(request.getEndTime());
        }
        if (request.getEquipmentId() != null) {
            Equipment equipment = equipmentService.findEquipmentById(request.getEquipmentId())
                    .orElseThrow(() -> new IllegalArgumentException("Equipment not found with ID: " + request.getEquipmentId()));
            existingRun.setEquipmentId(equipment.getId());
        }
        // The operator of a record is the person who recorded it: it is set on creation and never
        // reassigned by an edit (audit trail).
        DryingRun updatedRun = dryingRunService.updateDryingRun(runId, existingRun);
        DryingRunResponse response = dtoMapper.toResponse(updatedRun);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{runId}")
    @RequiresModuleRole(module = ProductTransformationRoleCatalog.MODULE,
            value = {ProductTransformationRoleCatalog.OPERATOR, ProductTransformationRoleCatalog.SUPERVISOR})
    @Operation(summary = "Delete drying run", description = "Deletes a drying run by its ID")
    public ResponseEntity<Void> deleteDryingRun(
            @Parameter(description = "Run ID") @PathVariable String runId) {
        dryingRunService.deleteDryingRun(runId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/date-range")
    @Transactional(readOnly = true)
    @Operation(summary = "Get drying runs by date range", description = "Retrieves drying runs within a date range")
    public ResponseEntity<List<DryingRunResponse>> getDryingRunsByDateRange(
            @Parameter(description = "Start date") @RequestParam LocalDateTime startDate,
            @Parameter(description = "End date") @RequestParam LocalDateTime endDate) {
        List<DryingRun> runs = dryingRunService.getDryingRunsByDateRange(startDate, endDate);
        List<DryingRunResponse> responses = runs.stream()
                .map(dtoMapper::toResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(responses);
    }

    @GetMapping("/equipment/{equipmentId}")
    @Transactional(readOnly = true)
    @Operation(summary = "Get drying runs by equipment", description = "Retrieves drying runs filtered by equipment")
    public ResponseEntity<List<DryingRunResponse>> getDryingRunsByEquipment(
            @Parameter(description = "Equipment ID") @PathVariable String equipmentId) {
        List<DryingRun> runs = dryingRunService.getDryingRunsByEquipment(equipmentId);
        List<DryingRunResponse> responses = runs.stream()
                .map(dtoMapper::toResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(responses);
    }

    @GetMapping("/operator/{operatorId}")
    @Transactional(readOnly = true)
    @Operation(summary = "Get drying runs by operator", description = "Retrieves drying runs filtered by operator")
    public ResponseEntity<List<DryingRunResponse>> getDryingRunsByOperator(
            @Parameter(description = "Operator ID") @PathVariable String operatorId) {
        List<DryingRun> runs = dryingRunService.getDryingRunsByOperator(operatorId);
        List<DryingRunResponse> responses = runs.stream()
                .map(dtoMapper::toResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(responses);
    }
}
