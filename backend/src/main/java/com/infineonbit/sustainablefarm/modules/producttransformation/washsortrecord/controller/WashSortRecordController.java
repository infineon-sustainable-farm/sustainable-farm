package com.infineonbit.sustainablefarm.modules.producttransformation.washsortrecord.controller;

import com.infineonbit.sustainablefarm.core.security.RequiresModuleRole;
import com.infineonbit.sustainablefarm.modules.producttransformation.config.ProductTransformationRoleCatalog;
import com.infineonbit.sustainablefarm.modules.producttransformation.dashboard.service.DtoMapper;
import com.infineonbit.sustainablefarm.modules.producttransformation.operator.service.SignedInOperator;
import com.infineonbit.sustainablefarm.modules.producttransformation.washsortrecord.dto.request.WashSortRecordCompleteRequest;
import com.infineonbit.sustainablefarm.modules.producttransformation.washsortrecord.dto.request.WashSortRecordCreateRequest;
import com.infineonbit.sustainablefarm.modules.producttransformation.washsortrecord.dto.request.WashSortRecordUpdateRequest;
import com.infineonbit.sustainablefarm.modules.producttransformation.washsortrecord.dto.response.WashSortRecordResponse;
import com.infineonbit.sustainablefarm.modules.producttransformation.batch.model.Batch;
import com.infineonbit.sustainablefarm.modules.producttransformation.equipment.model.Equipment;
import com.infineonbit.sustainablefarm.modules.producttransformation.operator.model.Operator;
import com.infineonbit.sustainablefarm.modules.producttransformation.washsortrecord.model.WashSortRecord;
import com.infineonbit.sustainablefarm.modules.producttransformation.batch.repository.BatchRepository;
import com.infineonbit.sustainablefarm.modules.producttransformation.equipment.service.EquipmentService;
import com.infineonbit.sustainablefarm.modules.producttransformation.washsortrecord.service.WashSortRecordService;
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
 * REST Controller for WashSortRecord operations
 * 
 * @author Abdoul Ben Fatao SANON
 * @version 1.0.0
 */
@RestController
@RequestMapping("/api/product-transformation/wash-sort-records")
@Tag(name = "Wash & Sort Management", description = "APIs for managing washing and sorting records")
public class WashSortRecordController {

    private final WashSortRecordService washSortRecordService;
    private final BatchRepository batchRepository;
    private final EquipmentService equipmentService;
    private final SignedInOperator signedInOperator;
    private final DtoMapper dtoMapper;

    @Autowired
    public WashSortRecordController(WashSortRecordService washSortRecordService,
                                   BatchRepository batchRepository,
                                   EquipmentService equipmentService,
                                   SignedInOperator signedInOperator,
                                   DtoMapper dtoMapper) {
        this.washSortRecordService = washSortRecordService;
        this.batchRepository = batchRepository;
        this.equipmentService = equipmentService;
        this.signedInOperator = signedInOperator;
        this.dtoMapper = dtoMapper;
    }

    @PostMapping
    @RequiresModuleRole(module = ProductTransformationRoleCatalog.MODULE,
            value = {ProductTransformationRoleCatalog.OPERATOR, ProductTransformationRoleCatalog.SUPERVISOR})
    @Operation(summary = "Create a new wash sort record", description = "Creates a new washing and sorting record")
    public ResponseEntity<WashSortRecordResponse> createWashSortRecord(@Valid @RequestBody WashSortRecordCreateRequest request) {
        Batch batch = batchRepository.findByBatchId(request.getBatchId())
                .orElseThrow(() -> new IllegalArgumentException("Batch not found with ID: " + request.getBatchId()));
        
        Equipment equipment = null;
        if (request.getEquipmentId() != null) {
            equipment = equipmentService.findEquipmentById(request.getEquipmentId())
                    .orElseThrow(() -> new IllegalArgumentException("Equipment not found with ID: " + request.getEquipmentId()));
        }
        
        Operator operator = signedInOperator.forNewRecord(request.getOperatorId());

        WashSortRecord record = dtoMapper.toEntity(request, batch, equipment, operator);
        WashSortRecord createdRecord = washSortRecordService.createWashSortRecord(record);
        WashSortRecordResponse response = dtoMapper.toResponse(createdRecord);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{recordId}")
    @Transactional(readOnly = true)
    @Operation(summary = "Get wash sort record by ID", description = "Retrieves a specific wash sort record by its ID")
    public ResponseEntity<WashSortRecordResponse> getWashSortRecordById(
            @Parameter(description = "Record ID") @PathVariable String recordId) {
        WashSortRecord record = washSortRecordService.getWashSortRecordById(recordId);
        WashSortRecordResponse response = dtoMapper.toResponse(record);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/batch/{batchId}")
    @Transactional(readOnly = true)
    @Operation(summary = "Get wash sort records by batch", description = "Retrieves wash sort records for a specific batch")
    public ResponseEntity<List<WashSortRecordResponse>> getWashSortRecordsByBatch(
            @Parameter(description = "Batch ID") @PathVariable String batchId) {
        List<WashSortRecord> records = washSortRecordService.getWashSortRecordsByBatch(batchId);
        List<WashSortRecordResponse> responses = records.stream()
                .map(dtoMapper::toResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(responses);
    }

    @GetMapping
    @Transactional(readOnly = true)
    @Operation(summary = "Get all wash sort records", description = "Retrieves all wash sort records")
    public ResponseEntity<List<WashSortRecordResponse>> getAllWashSortRecords() {
        List<WashSortRecord> records = washSortRecordService.getAllWashSortRecords();
        List<WashSortRecordResponse> responses = records.stream()
                .map(dtoMapper::toResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(responses);
    }

    @PutMapping("/{recordId}")
    @RequiresModuleRole(module = ProductTransformationRoleCatalog.MODULE,
            value = {ProductTransformationRoleCatalog.OPERATOR, ProductTransformationRoleCatalog.SUPERVISOR})
    @Operation(summary = "Update wash sort record", description = "Updates an existing wash sort record")
    public ResponseEntity<WashSortRecordResponse> updateWashSortRecord(
            @Parameter(description = "Record ID") @PathVariable String recordId,
            @Valid @RequestBody WashSortRecordUpdateRequest request) {
        WashSortRecord existingRecord = washSortRecordService.getWashSortRecordById(recordId);
        
        if (request.getInputQuantityKg() != null) {
            existingRecord.setInputQuantityKg(request.getInputQuantityKg());
        }
        if (request.getOutputQuantityKg() != null) {
            existingRecord.setOutputQuantityKg(request.getOutputQuantityKg());
        }
        if (request.getWasteQuantityKg() != null) {
            existingRecord.setWasteQuantityKg(request.getWasteQuantityKg());
        }
        if (request.getWaterUsageLiters() != null) {
            existingRecord.setWaterUsageLiters(request.getWaterUsageLiters());
        }
        if (request.getStartTime() != null) {
            existingRecord.setStartTime(request.getStartTime());
        }
        if (request.getEndTime() != null) {
            existingRecord.setEndTime(request.getEndTime());
        }
        if (request.getEquipmentId() != null) {
            Equipment equipment = equipmentService.findEquipmentById(request.getEquipmentId())
                    .orElseThrow(() -> new IllegalArgumentException("Equipment not found with ID: " + request.getEquipmentId()));
            existingRecord.setEquipmentId(equipment.getId());
        }
        // The operator of a record is the person who recorded it: it is set on creation and never
        // reassigned by an edit (audit trail).
        WashSortRecord updatedRecord = washSortRecordService.updateWashSortRecord(recordId, existingRecord);
        WashSortRecordResponse response = dtoMapper.toResponse(updatedRecord);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{recordId}")
    @RequiresModuleRole(module = ProductTransformationRoleCatalog.MODULE,
            value = {ProductTransformationRoleCatalog.OPERATOR, ProductTransformationRoleCatalog.SUPERVISOR})
    @Operation(summary = "Delete wash sort record", description = "Deletes a wash sort record by its ID")
    public ResponseEntity<Void> deleteWashSortRecord(
            @Parameter(description = "Record ID") @PathVariable String recordId) {
        washSortRecordService.deleteWashSortRecord(recordId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{recordId}/complete")
    @RequiresModuleRole(module = ProductTransformationRoleCatalog.MODULE,
            value = {ProductTransformationRoleCatalog.OPERATOR, ProductTransformationRoleCatalog.SUPERVISOR})
    @Operation(summary = "Complete wash sort record", description = "Completes a wash sort record with final quantities")
    public ResponseEntity<WashSortRecordResponse> completeWashSortRecord(
            @Parameter(description = "Record ID") @PathVariable String recordId,
            @Valid @RequestBody WashSortRecordCompleteRequest request) {
        WashSortRecord record = washSortRecordService.completeWashSortRecord(
                recordId, request.getOutputQuantityKg(), request.getWasteQuantityKg());
        WashSortRecordResponse response = dtoMapper.toResponse(record);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/date-range")
    @Transactional(readOnly = true)
    @Operation(summary = "Get wash sort records by date range", description = "Retrieves wash sort records within a date range")
    public ResponseEntity<List<WashSortRecordResponse>> getWashSortRecordsByDateRange(
            @Parameter(description = "Start date") @RequestParam LocalDateTime startDate,
            @Parameter(description = "End date") @RequestParam LocalDateTime endDate) {
        List<WashSortRecord> records = washSortRecordService.getWashSortRecordsByDateRange(startDate, endDate);
        List<WashSortRecordResponse> responses = records.stream()
                .map(dtoMapper::toResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(responses);
    }

    @GetMapping("/equipment/{equipmentId}")
    @Transactional(readOnly = true)
    @Operation(summary = "Get wash sort records by equipment", description = "Retrieves wash sort records filtered by equipment")
    public ResponseEntity<List<WashSortRecordResponse>> getWashSortRecordsByEquipment(
            @Parameter(description = "Equipment ID") @PathVariable String equipmentId) {
        List<WashSortRecord> records = washSortRecordService.getWashSortRecordsByEquipment(equipmentId);
        List<WashSortRecordResponse> responses = records.stream()
                .map(dtoMapper::toResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(responses);
    }

    @GetMapping("/operator/{operatorId}")
    @Transactional(readOnly = true)
    @Operation(summary = "Get wash sort records by operator", description = "Retrieves wash sort records filtered by operator")
    public ResponseEntity<List<WashSortRecordResponse>> getWashSortRecordsByOperator(
            @Parameter(description = "Operator ID") @PathVariable String operatorId) {
        List<WashSortRecord> records = washSortRecordService.getWashSortRecordsByOperator(operatorId);
        List<WashSortRecordResponse> responses = records.stream()
                .map(dtoMapper::toResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(responses);
    }
}
