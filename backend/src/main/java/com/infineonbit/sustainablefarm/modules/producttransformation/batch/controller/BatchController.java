package com.infineonbit.sustainablefarm.modules.producttransformation.batch.controller;

import com.infineonbit.sustainablefarm.core.security.RequiresModuleRole;
import com.infineonbit.sustainablefarm.core.security.SharedRead;
import com.infineonbit.sustainablefarm.modules.producttransformation.config.ProductTransformationRoleCatalog;
import com.infineonbit.sustainablefarm.modules.producttransformation.dashboard.service.DtoMapper;
import com.infineonbit.sustainablefarm.modules.producttransformation.batch.dto.request.BatchCreateRequest;
import com.infineonbit.sustainablefarm.modules.producttransformation.batch.dto.request.BatchStatusAdvanceRequest;
import com.infineonbit.sustainablefarm.modules.producttransformation.batch.dto.request.BatchUpdateRequest;
import com.infineonbit.sustainablefarm.modules.producttransformation.batch.dto.response.BatchResponse;
import com.infineonbit.sustainablefarm.modules.producttransformation.batch.model.Batch;
import com.infineonbit.sustainablefarm.modules.producttransformation.batch.model.BatchStatus;
import com.infineonbit.sustainablefarm.modules.producttransformation.batch.service.BatchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

/**
 * REST Controller for Batch operations
 * 
 * @author Abdoul Ben Fatao SANON
 * @version 1.0.0
 */
@RestController
@RequestMapping("/api/product-transformation/batches")
@Tag(name = "Batch Management", description = "APIs for managing mango processing batches")
public class BatchController {

    private final BatchService batchService;
    private final DtoMapper dtoMapper;

    @Autowired
    public BatchController(BatchService batchService, DtoMapper dtoMapper) {
        this.batchService = batchService;
        this.dtoMapper = dtoMapper;
    }

    @PostMapping
    @RequiresModuleRole(module = ProductTransformationRoleCatalog.MODULE,
            value = ProductTransformationRoleCatalog.SUPERVISOR)
    @Operation(summary = "Create a new batch", description = "Creates a new batch with the provided details")
    public ResponseEntity<BatchResponse> createBatch(@Valid @RequestBody BatchCreateRequest request) {
        Batch batch = dtoMapper.toEntity(request);
        Batch createdBatch = batchService.createBatch(batch);
        BatchResponse response = dtoMapper.toResponse(createdBatch);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{batchId}")
    @Transactional(readOnly = true)
    @Operation(summary = "Get batch by ID", description = "Retrieves a specific batch by its ID")
    public ResponseEntity<BatchResponse> getBatchById(
            @Parameter(description = "Batch ID") @PathVariable String batchId) {
        Batch batch = batchService.getBatchById(batchId);
        BatchResponse response = dtoMapper.toResponse(batch);
        return ResponseEntity.ok(response);
    }

    @SharedRead
    @GetMapping
    @Transactional(readOnly = true)
    @Operation(summary = "Get all batches", description = "Retrieves all batches")
    public ResponseEntity<List<BatchResponse>> getAllBatches() {
        List<Batch> batches = batchService.getAllBatches();
        List<BatchResponse> responses = dtoMapper.toBatchResponses(batches);
        return ResponseEntity.ok(responses);
    }

    @PutMapping("/{batchId}")
    @RequiresModuleRole(module = ProductTransformationRoleCatalog.MODULE,
            value = ProductTransformationRoleCatalog.SUPERVISOR)
    @Operation(summary = "Update batch", description = "Updates an existing batch")
    public ResponseEntity<BatchResponse> updateBatch(
            @Parameter(description = "Batch ID") @PathVariable String batchId,
            @Valid @RequestBody BatchUpdateRequest request) {
        Batch batch = new Batch();
        batch.setHarvestDate(request.getHarvestDate());
        batch.setVarietyKey(dtoMapper.varietyKey(request.getMangoVariety()));
        batch.setHarvestQuantityKg(request.getHarvestQuantityKg());
        batch.setFarmBlockId(dtoMapper.blockIdOrNull(request.getFarmId(), request.getBlockId()));
        batch.setCurrentStatus(request.getCurrentStatus());
        
        Batch updatedBatch = batchService.updateBatch(batchId, batch);
        BatchResponse response = dtoMapper.toResponse(updatedBatch);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{batchId}")
    @RequiresModuleRole(module = ProductTransformationRoleCatalog.MODULE,
            value = ProductTransformationRoleCatalog.SUPERVISOR)
    @Operation(summary = "Delete batch", description = "Deletes a batch by its ID")
    public ResponseEntity<Void> deleteBatch(
            @Parameter(description = "Batch ID") @PathVariable String batchId) {
        batchService.deleteBatch(batchId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{batchId}/advance-status")
    @RequiresModuleRole(module = ProductTransformationRoleCatalog.MODULE,
            value = ProductTransformationRoleCatalog.SUPERVISOR)
    @Operation(summary = "Advance batch status", description = "Advances batch status to next stage following business rules")
    public ResponseEntity<BatchResponse> advanceBatchStatus(
            @Parameter(description = "Batch ID") @PathVariable String batchId,
            @Valid @RequestBody BatchStatusAdvanceRequest request) {
        Batch batch = batchService.advanceBatchStatus(batchId);
        BatchResponse response = dtoMapper.toResponse(batch);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{batchId}/status")
    @RequiresModuleRole(module = ProductTransformationRoleCatalog.MODULE,
            value = ProductTransformationRoleCatalog.SUPERVISOR)
    @Operation(summary = "Set batch status", description = "Manually sets batch status (for operations like REJECTED)")
    public ResponseEntity<BatchResponse> setBatchStatus(
            @Parameter(description = "Batch ID") @PathVariable String batchId,
            @Parameter(description = "New status") @RequestParam BatchStatus status) {
        Batch batch = batchService.setBatchStatus(batchId, status);
        BatchResponse response = dtoMapper.toResponse(batch);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/status/{status}")
    @Transactional(readOnly = true)
    @Operation(summary = "Get batches by status", description = "Retrieves batches filtered by status")
    public ResponseEntity<List<BatchResponse>> getBatchesByStatus(
            @Parameter(description = "Batch status") @PathVariable BatchStatus status) {
        List<Batch> batches = batchService.getBatchesByStatus(status);
        List<BatchResponse> responses = dtoMapper.toBatchResponses(batches);
        return ResponseEntity.ok(responses);
    }

    @GetMapping("/farm/{farmId}")
    @Transactional(readOnly = true)
    @Operation(summary = "Get batches by farm", description = "Retrieves batches filtered by farm ID")
    public ResponseEntity<List<BatchResponse>> getBatchesByFarm(
            @Parameter(description = "Farm ID") @PathVariable String farmId) {
        List<Batch> batches = batchService.getBatchesByFarm(farmId);
        List<BatchResponse> responses = dtoMapper.toBatchResponses(batches);
        return ResponseEntity.ok(responses);
    }

    @GetMapping("/variety/{variety}")
    @Transactional(readOnly = true)
    @Operation(summary = "Get batches by variety", description = "Retrieves batches filtered by mango variety")
    public ResponseEntity<List<BatchResponse>> getBatchesByVariety(
            @Parameter(description = "Mango variety") @PathVariable String variety) {
        List<Batch> batches = batchService.getBatchesByVariety(dtoMapper.varietyKey(variety));
        List<BatchResponse> responses = dtoMapper.toBatchResponses(batches);
        return ResponseEntity.ok(responses);
    }

    @GetMapping("/ready-for-shipping")
    @Transactional(readOnly = true)
    @Operation(summary = "Get batches ready for shipping", description = "Retrieves batches that are ready for shipping")
    public ResponseEntity<List<BatchResponse>> getBatchesReadyForShipping() {
        List<Batch> batches = batchService.getBatchesReadyForShipping();
        List<BatchResponse> responses = dtoMapper.toBatchResponses(batches);
        return ResponseEntity.ok(responses);
    }

    @GetMapping("/farm/{farmId}/block/{blockId}")
    @Transactional(readOnly = true)
    @Operation(summary = "Get batches by farm and block", description = "Retrieves batches filtered by farm and block ID")
    public ResponseEntity<List<BatchResponse>> getBatchesByFarmAndBlock(
            @Parameter(description = "Farm ID") @PathVariable String farmId,
            @Parameter(description = "Block ID") @PathVariable String blockId) {
        List<Batch> batches = batchService.getBatchesByFarmAndBlock(farmId, blockId);
        List<BatchResponse> responses = dtoMapper.toBatchResponses(batches);
        return ResponseEntity.ok(responses);
    }

    @GetMapping("/date-range")
    @Transactional(readOnly = true)
    @Operation(summary = "Get batches by harvest date range", description = "Retrieves batches within a harvest date range")
    public ResponseEntity<List<BatchResponse>> getBatchesByHarvestDateRange(
            @Parameter(description = "Start date") @RequestParam LocalDate startDate,
            @Parameter(description = "End date") @RequestParam LocalDate endDate) {
        List<Batch> batches = batchService.getBatchesByHarvestDateRange(startDate, endDate);
        List<BatchResponse> responses = dtoMapper.toBatchResponses(batches);
        return ResponseEntity.ok(responses);
    }
}
