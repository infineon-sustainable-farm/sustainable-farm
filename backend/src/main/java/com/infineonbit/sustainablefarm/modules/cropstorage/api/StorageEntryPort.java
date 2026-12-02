package com.infineonbit.sustainablefarm.modules.cropstorage.api;

import java.math.BigDecimal;

/**
 * Entry point of Crop Storage for the other modules (docs/adr/0003-communication-entre-modules.md):
 * Product Transformation stores its packaged batches through it, in the same transaction, without
 * an HTTP call to the application itself.
 */
public interface StorageEntryPort {

    /**
     * Stores a batch: creates the stored batch and its IN movement, in a zone with enough room.
     *
     * @throws com.infineonbit.sustainablefarm.core.exception.ConflictException when the batch is
     *         already stored or no zone has room
     * @throws com.infineonbit.sustainablefarm.core.exception.ResourceNotFoundException when the
     *         target zone does not exist
     * @throws com.infineonbit.sustainablefarm.core.exception.BadRequestException when the harvest
     *         or the variety is unknown
     */
    StoredEntry store(StorageEntry entry);

    /**
     * Whether a zone has room for a quantity, without writing anything.
     *
     * @param targetZone id or code of the zone; {@code null} or blank asks whether any zone has room
     * @param quantityKg quantity to store, in kg
     */
    boolean hasRoom(String targetZone, BigDecimal quantityKg);
}
