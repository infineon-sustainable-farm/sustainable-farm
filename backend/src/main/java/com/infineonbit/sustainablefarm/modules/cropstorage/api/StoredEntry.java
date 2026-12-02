package com.infineonbit.sustainablefarm.modules.cropstorage.api;

import java.math.BigDecimal;

/**
 * The result of a storage entry.
 *
 * @param entryId              id of the stored batch in Crop Storage
 * @param batchCode            code of the stored batch (the Product Transformation batch code)
 * @param zoneId               id of the storage zone that received it
 * @param zoneCode             code of that zone
 * @param availableCapacityKg  room left in the zone after the entry, in kg
 */
public record StoredEntry(Long entryId, String batchCode, Long zoneId, String zoneCode, BigDecimal availableCapacityKg) {
}
