package com.infineonbit.sustainablefarm.modules.cropstorage.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

/**
 * A manual alert: type, severity (HIGH, MEDIUM, LOW), message, status (ACTIVE, ACKNOWLEDGED,
 * RESOLVED) and the sensor, zone or batch it is about. Only reference ids are read.
 */
public record AlertCreateRequest(
        @NotBlank String type,
        String severity,
        String message,
        @NotBlank String status,
        @Valid EntityReferenceRequest sensor,
        @Valid EntityReferenceRequest storageZone,
        @Valid EntityReferenceRequest batch) {
}
