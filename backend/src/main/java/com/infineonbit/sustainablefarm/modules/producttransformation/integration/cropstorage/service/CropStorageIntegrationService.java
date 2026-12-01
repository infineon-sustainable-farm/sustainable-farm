package com.infineonbit.sustainablefarm.modules.producttransformation.integration.cropstorage.service;

import com.infineonbit.sustainablefarm.core.exception.BadRequestException;
import com.infineonbit.sustainablefarm.core.exception.ResourceNotFoundException;
import com.infineonbit.sustainablefarm.modules.cropstorage.api.StorageEntry;
import com.infineonbit.sustainablefarm.modules.cropstorage.api.StorageEntryPort;
import com.infineonbit.sustainablefarm.modules.cropstorage.api.StoredEntry;
import com.infineonbit.sustainablefarm.modules.producttransformation.batch.model.Batch;
import com.infineonbit.sustainablefarm.modules.producttransformation.batch.repository.BatchRepository;
import com.infineonbit.sustainablefarm.modules.producttransformation.integration.cropstorage.dto.CropStorageEntryRequest;
import com.infineonbit.sustainablefarm.modules.producttransformation.integration.cropstorage.dto.CropStorageEntryResponse;
import com.infineonbit.sustainablefarm.modules.producttransformation.packagingrecord.model.PackagingRecord;
import com.infineonbit.sustainablefarm.modules.producttransformation.packagingrecord.repository.PackagingRecordRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Storage entry handoff from Product Transformation to Crop Storage, in process, through the
 * Crop Storage entry point ({@code cropstorage.api.StorageEntryPort}, ADR 0003).
 *
 * <p>The batch is read from Product Transformation (its variety), the packaging record when one
 * is given (its lot code and packaging date). Crop Storage refuses an already stored batch or a
 * zone without room (409), an unknown zone (404).
 *
 * @author Abdoul Ben Fatao SANON
 * @version 2.0.0
 */
@Service
@RequiredArgsConstructor
public class CropStorageIntegrationService {

    private final StorageEntryPort storageEntryPort;
    private final BatchRepository batchRepository;
    private final PackagingRecordRepository packagingRecordRepository;

    /**
     * Stores a Product Transformation batch in Crop Storage.
     *
     * @param request the batch, its packaging record, the dried quantity and the target zone
     * @return the storage entry
     * @throws ResourceNotFoundException when the batch or the packaging record is unknown
     */
    @Transactional
    public CropStorageEntryResponse createStorageEntry(CropStorageEntryRequest request) {
        Batch batch = batch(request);
        Optional<PackagingRecord> packaging = packaging(request);
        StoredEntry stored = storageEntryPort.store(new StorageEntry(
                batch.getBatchId(),
                packaging.map(PackagingRecord::getLotCode).orElse(null),
                quantity(request),
                packaging.map(PackagingRecord::getPackagingDate).orElse(null),
                request.getStorageLocationId(),
                null,
                null,
                batch.getVarietyKey()));
        return CropStorageEntryResponse.builder()
                .entryId(stored.entryId())
                .batchCode(stored.batchCode())
                .batchId(batch.getBatchId())
                .packagingId(request.getPackagingId())
                .driedQuantityKg(request.getDriedQuantityKg())
                .wasteQuantityKg(request.getWasteQuantityKg())
                .productStage(request.getProductStage())
                .storageLocationId(stored.zoneCode())
                .availableCapacityKg(stored.availableCapacityKg())
                .build();
    }

    /**
     * Whether Crop Storage has room for the entry, without writing anything.
     *
     * @param request the dried quantity and the target zone (any zone when empty)
     * @return whether the entry fits
     */
    @Transactional(readOnly = true)
    public Optional<Boolean> checkStorageCapacity(CropStorageEntryRequest request) {
        return Optional.of(storageEntryPort.hasRoom(request.getStorageLocationId(), quantity(request)));
    }

    private Batch batch(CropStorageEntryRequest request) {
        if (request.getBatchId() == null || request.getBatchId().isBlank()) {
            throw new BadRequestException("batch_id is required");
        }
        return batchRepository.findByBatchId(request.getBatchId().trim())
                .orElseThrow(() -> new ResourceNotFoundException("Batch not found: " + request.getBatchId()));
    }

    private Optional<PackagingRecord> packaging(CropStorageEntryRequest request) {
        if (request.getPackagingId() == null || request.getPackagingId().isBlank()) {
            return Optional.empty();
        }
        return Optional.of(packagingRecordRepository.findByRecordId(request.getPackagingId().trim())
                .orElseThrow(() -> new ResourceNotFoundException("Packaging record not found: " + request.getPackagingId())));
    }

    private static BigDecimal quantity(CropStorageEntryRequest request) {
        BigDecimal quantity = request.getDriedQuantityKg();
        if (quantity == null || quantity.signum() <= 0) {
            throw new BadRequestException("dried_quantity_kg must be positive");
        }
        return quantity;
    }
}
