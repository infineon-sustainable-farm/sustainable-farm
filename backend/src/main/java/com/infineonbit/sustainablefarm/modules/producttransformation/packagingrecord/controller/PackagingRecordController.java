package com.infineonbit.sustainablefarm.modules.producttransformation.packagingrecord.controller;

import com.infineonbit.sustainablefarm.core.security.RequiresModuleRole;
import com.infineonbit.sustainablefarm.modules.producttransformation.config.ProductTransformationRoleCatalog;
import com.infineonbit.sustainablefarm.modules.producttransformation.dashboard.service.DtoMapper;
import com.infineonbit.sustainablefarm.modules.producttransformation.operator.service.SignedInOperator;
import com.infineonbit.sustainablefarm.modules.producttransformation.packagingrecord.dto.request.PackagingRecordCreateRequest;
import com.infineonbit.sustainablefarm.modules.producttransformation.packagingrecord.dto.request.PackagingRecordExportReadyRequest;
import com.infineonbit.sustainablefarm.modules.producttransformation.packagingrecord.dto.request.PackagingRecordUpdateRequest;
import com.infineonbit.sustainablefarm.modules.producttransformation.packagingrecord.dto.response.PackagingRecordResponse;
import com.infineonbit.sustainablefarm.modules.producttransformation.batch.model.Batch;
import com.infineonbit.sustainablefarm.modules.producttransformation.equipment.model.Equipment;
import com.infineonbit.sustainablefarm.modules.producttransformation.operator.model.Operator;
import com.infineonbit.sustainablefarm.modules.producttransformation.packagingrecord.model.PackagingRecord;
import com.infineonbit.sustainablefarm.modules.producttransformation.batch.repository.BatchRepository;
import com.infineonbit.sustainablefarm.modules.producttransformation.equipment.service.EquipmentService;
import com.infineonbit.sustainablefarm.modules.producttransformation.packagingrecord.service.PackagingRecordService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

/**
 * REST Controller for PackagingRecord operations
 * 
 * @author Abdoul Ben Fatao SANON
 * @version 1.0.0
 */
@RestController
@RequestMapping("/api/product-transformation/packaging-records")
@Tag(name = "Packaging Management", description = "APIs for managing packaging records")
public class PackagingRecordController {

    private final PackagingRecordService packagingRecordService;
    private final BatchRepository batchRepository;
    private final EquipmentService equipmentService;
    private final SignedInOperator signedInOperator;
    private final DtoMapper dtoMapper;

    @Autowired
    public PackagingRecordController(PackagingRecordService packagingRecordService,
                                    BatchRepository batchRepository,
                                    EquipmentService equipmentService,
                                    SignedInOperator signedInOperator,
                                    DtoMapper dtoMapper) {
        this.packagingRecordService = packagingRecordService;
        this.batchRepository = batchRepository;
        this.equipmentService = equipmentService;
        this.signedInOperator = signedInOperator;
        this.dtoMapper = dtoMapper;
    }

    @PostMapping
    @RequiresModuleRole(module = ProductTransformationRoleCatalog.MODULE,
            value = {ProductTransformationRoleCatalog.OPERATOR, ProductTransformationRoleCatalog.SUPERVISOR})
    @Operation(summary = "Create a new packaging record", description = "Creates a new packaging record")
    public ResponseEntity<PackagingRecordResponse> createPackagingRecord(@Valid @RequestBody PackagingRecordCreateRequest request) {
        Batch batch = batchRepository.findByBatchId(request.getBatchId())
                .orElseThrow(() -> new IllegalArgumentException("Batch not found with ID: " + request.getBatchId()));
        
        Equipment equipment = null;
        if (request.getEquipmentId() != null) {
            equipment = equipmentService.findEquipmentById(request.getEquipmentId())
                    .orElseThrow(() -> new IllegalArgumentException("Equipment not found with ID: " + request.getEquipmentId()));
        }
        
        Operator operator = signedInOperator.forNewRecord(request.getOperatorId());

        PackagingRecord record = dtoMapper.toEntity(request, batch, equipment, operator);
        PackagingRecord createdRecord = packagingRecordService.createPackagingRecord(record);
        PackagingRecordResponse response = dtoMapper.toResponse(createdRecord);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{recordId}")
    @Transactional(readOnly = true)
    @Operation(summary = "Get packaging record by ID", description = "Retrieves a specific packaging record by its ID")
    public ResponseEntity<PackagingRecordResponse> getPackagingRecordById(
            @Parameter(description = "Record ID") @PathVariable String recordId) {
        PackagingRecord record = packagingRecordService.getPackagingRecordById(recordId);
        PackagingRecordResponse response = dtoMapper.toResponse(record);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/batch/{batchId}")
    @Transactional(readOnly = true)
    @Operation(summary = "Get packaging records by batch", description = "Retrieves packaging records for a specific batch")
    public ResponseEntity<List<PackagingRecordResponse>> getPackagingRecordsByBatch(
            @Parameter(description = "Batch ID") @PathVariable String batchId) {
        List<PackagingRecord> records = packagingRecordService.getPackagingRecordsByBatch(batchId);
        List<PackagingRecordResponse> responses = records.stream()
                .map(dtoMapper::toResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(responses);
    }

    @GetMapping
    @Transactional(readOnly = true)
    @Operation(summary = "Get all packaging records", description = "Retrieves all packaging records")
    public ResponseEntity<List<PackagingRecordResponse>> getAllPackagingRecords() {
        List<PackagingRecord> records = packagingRecordService.getAllPackagingRecords();
        List<PackagingRecordResponse> responses = records.stream()
                .map(dtoMapper::toResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(responses);
    }

    @PutMapping("/{recordId}")
    @RequiresModuleRole(module = ProductTransformationRoleCatalog.MODULE,
            value = {ProductTransformationRoleCatalog.OPERATOR, ProductTransformationRoleCatalog.SUPERVISOR})
    @Operation(summary = "Update packaging record", description = "Updates an existing packaging record")
    public ResponseEntity<PackagingRecordResponse> updatePackagingRecord(
            @Parameter(description = "Record ID") @PathVariable String recordId,
            @Valid @RequestBody PackagingRecordUpdateRequest request) {
        PackagingRecord existingRecord = packagingRecordService.getPackagingRecordById(recordId);
        
        if (request.getPackageType() != null) {
            existingRecord.setPackageType(request.getPackageType());
        }
        if (request.getPackageQuantityKg() != null) {
            existingRecord.setPackageQuantityKg(request.getPackageQuantityKg());
        }
        if (request.getExportReady() != null) {
            existingRecord.setExportReady(request.getExportReady());
        }
        if (request.getPackagingDate() != null) {
            existingRecord.setPackagingDate(request.getPackagingDate());
        }
        if (request.getEquipmentId() != null) {
            Equipment equipment = equipmentService.findEquipmentById(request.getEquipmentId())
                    .orElseThrow(() -> new IllegalArgumentException("Equipment not found with ID: " + request.getEquipmentId()));
            existingRecord.setEquipmentId(equipment.getId());
        }
        // The operator of a record is the person who recorded it: it is set on creation and never
        // reassigned by an edit (audit trail).
        PackagingRecord updatedRecord = packagingRecordService.updatePackagingRecord(recordId, existingRecord);
        PackagingRecordResponse response = dtoMapper.toResponse(updatedRecord);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{recordId}")
    @RequiresModuleRole(module = ProductTransformationRoleCatalog.MODULE,
            value = {ProductTransformationRoleCatalog.OPERATOR, ProductTransformationRoleCatalog.SUPERVISOR})
    @Operation(summary = "Delete packaging record", description = "Deletes a packaging record by its ID")
    public ResponseEntity<Void> deletePackagingRecord(
            @Parameter(description = "Record ID") @PathVariable String recordId) {
        packagingRecordService.deletePackagingRecord(recordId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{recordId}/mark-export-ready")
    @RequiresModuleRole(module = ProductTransformationRoleCatalog.MODULE,
            value = {ProductTransformationRoleCatalog.OPERATOR, ProductTransformationRoleCatalog.SUPERVISOR})
    @Operation(summary = "Mark packaging record as export ready", description = "Marks a packaging record as ready for export")
    public ResponseEntity<PackagingRecordResponse> markExportReady(
            @Parameter(description = "Record ID") @PathVariable String recordId,
            @Valid @RequestBody PackagingRecordExportReadyRequest request) {
        PackagingRecord record = packagingRecordService.getPackagingRecordById(recordId);
        record.markAsExportReady();
        PackagingRecord updatedRecord = packagingRecordService.updatePackagingRecord(recordId, record);
        PackagingRecordResponse response = dtoMapper.toResponse(updatedRecord);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/export-ready")
    @Transactional(readOnly = true)
    @Operation(summary = "Get export ready packaging records", description = "Retrieves packaging records marked as export ready")
    public ResponseEntity<List<PackagingRecordResponse>> getExportReadyPackagingRecords() {
        List<PackagingRecord> records = packagingRecordService.getExportReadyPackagingRecords();
        List<PackagingRecordResponse> responses = records.stream()
                .map(dtoMapper::toResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(responses);
    }
}
