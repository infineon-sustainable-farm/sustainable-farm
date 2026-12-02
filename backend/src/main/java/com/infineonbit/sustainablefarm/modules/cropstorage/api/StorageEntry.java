package com.infineonbit.sustainablefarm.modules.cropstorage.api;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * A storage entry sent by another module, today Product Transformation once a batch is packaged.
 *
 * @param batchCode        code of the Product Transformation batch, unique among stored batches
 * @param packagedLotCode  lot code of the packaging record the stored goods come from, or {@code null}
 * @param driedQuantityKg  quantity to store, in kg, positive
 * @param packagingDate    date of packaging, or {@code null}
 * @param targetZone       id or code of the storage zone; {@code null} or blank lets Crop Storage
 *                         pick the zone with the most room
 * @param productGrade     quality grade (A, B, C), or {@code null}
 * @param harvestId        Plants harvest the goods come from, or {@code null}
 * @param variety          variety name or Plants catalogue key, or {@code null}
 */
public record StorageEntry(
        String batchCode,
        String packagedLotCode,
        BigDecimal driedQuantityKg,
        LocalDate packagingDate,
        String targetZone,
        String productGrade,
        Long harvestId,
        String variety) {
}
