package com.infineonbit.sustainablefarm.modules.cropstorage.service;

import com.infineonbit.sustainablefarm.core.exception.BadRequestException;
import com.infineonbit.sustainablefarm.core.exception.BusinessRuleException;
import com.infineonbit.sustainablefarm.core.exception.ResourceNotFoundException;
import com.infineonbit.sustainablefarm.modules.cropstorage.dto.AlertCreateRequest;
import com.infineonbit.sustainablefarm.modules.cropstorage.dto.CropStorageResponses.AlertResponse;
import com.infineonbit.sustainablefarm.modules.cropstorage.dto.CropStorageResponses.BatchRef;
import com.infineonbit.sustainablefarm.modules.cropstorage.dto.CropStorageResponses.SensorRef;
import com.infineonbit.sustainablefarm.modules.cropstorage.dto.CropStorageResponses.ZoneRef;
import com.infineonbit.sustainablefarm.modules.cropstorage.dto.EntityReferenceRequest;
import com.infineonbit.sustainablefarm.modules.cropstorage.entity.CropStorageBatch;
import com.infineonbit.sustainablefarm.modules.cropstorage.entity.Sensor;
import com.infineonbit.sustainablefarm.modules.cropstorage.entity.StorageZone;
import com.infineonbit.sustainablefarm.modules.cropstorage.repository.CropStorageBatchRepository;
import com.infineonbit.sustainablefarm.modules.cropstorage.repository.SensorRepository;
import com.infineonbit.sustainablefarm.modules.cropstorage.repository.StorageZoneRepository;
import com.infineonbit.sustainablefarm.modules.notification.api.AlertBoard;
import com.infineonbit.sustainablefarm.modules.notification.api.AlertDetails;
import com.infineonbit.sustainablefarm.modules.notification.api.AlertDto;
import com.infineonbit.sustainablefarm.modules.notification.api.AlertSeverity;
import com.infineonbit.sustainablefarm.modules.notification.api.AlertStatus;
import com.infineonbit.sustainablefarm.modules.notification.api.SourceModule;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * The Crop Storage alerts, kept in the shared alert store of the notification module (ADR 0004,
 * source {@link SourceModule#CROPSTORAGE}). The module keeps its endpoints and its JSON: statuses
 * ACTIVE, ACKNOWLEDGED, RESOLVED and severities HIGH, MEDIUM, LOW, mapped to the shared ones.
 *
 * <p>An alert is about one entity of the module, the most specific one given: a sensor, else a
 * batch, else a storage zone. Its zone is read from that entity (the sensor's or the batch's).</p>
 *
 * <p>The explicit bean name avoids a clash with the AlertService of other modules.</p>
 */
@Service("cropStorageAlertService")
@RequiredArgsConstructor
public class AlertService {

    static final SourceModule SOURCE = SourceModule.CROPSTORAGE;
    static final String ABOUT_SENSOR = "crop_storage_sensor";
    static final String ABOUT_ZONE = "storage_zone";
    static final String ABOUT_BATCH = "crop_storage_batch";

    private static final Map<String, AlertStatus> STATUS_IN = Map.of(
            "ACTIVE", AlertStatus.OPEN,
            "ACKNOWLEDGED", AlertStatus.ACKNOWLEDGED,
            "RESOLVED", AlertStatus.RESOLVED);
    private static final Map<String, AlertSeverity> SEVERITY_IN = Map.of(
            "HIGH", AlertSeverity.CRITICAL,
            "MEDIUM", AlertSeverity.WARNING,
            "LOW", AlertSeverity.INFO);

    private final AlertBoard alertBoard;
    private final SensorRepository sensorRepository;
    private final StorageZoneRepository storageZoneRepository;
    private final CropStorageBatchRepository batchRepository;

    /**
     * Saves a manually created alert, for issues an operator observes and the sensors did not
     * detect (smell, visual damage, door left open...). Every reference must exist.
     */
    @Transactional
    public AlertResponse create(AlertCreateRequest request) {
        AlertDetails.Builder details = AlertDetails.builder()
                .type(request.type())
                .severity(severity(request.severity()))
                .status(status(request.status()))
                .title(request.type())
                .message(request.message());
        if (request.sensor() != null) {
            Sensor sensor = sensorRepository.findById(requireId(request.sensor(), "sensor"))
                    .orElseThrow(() -> new ResourceNotFoundException("Sensor not found with id " + request.sensor().id()));
            details.relatedEntity(ABOUT_SENSOR, String.valueOf(sensor.getId()));
        }
        if (request.batch() != null) {
            CropStorageBatch batch = batchRepository.findById(requireId(request.batch(), "batch"))
                    .orElseThrow(() -> new ResourceNotFoundException("Batch not found with id " + request.batch().id()));
            if (request.sensor() == null) {
                details.relatedEntity(ABOUT_BATCH, String.valueOf(batch.getId()));
            }
        }
        if (request.storageZone() != null) {
            StorageZone zone = storageZoneRepository.findById(requireId(request.storageZone(), "zone"))
                    .orElseThrow(() -> new ResourceNotFoundException("Zone not found with id " + request.storageZone().id()));
            if (request.sensor() == null && request.batch() == null) {
                details.relatedEntity(ABOUT_ZONE, String.valueOf(zone.getId()));
            }
        }
        return responses(List.of(alertBoard.raise(SOURCE, details.build()))).get(0);
    }

    /**
     * Raises the threshold alert of a sensor reading, unless the same sensor already has an
     * ACTIVE alert of the same type: one active alert per sensor and type, raised again only
     * after it is acknowledged or resolved.
     */
    @Transactional
    public void raiseThresholdAlert(Sensor sensor, String type, String message) {
        String sensorId = String.valueOf(sensor.getId());
        boolean alreadyActive = alertBoard.list(SOURCE, AlertStatus.OPEN).stream()
                .anyMatch(a -> ABOUT_SENSOR.equals(a.relatedEntityType())
                        && sensorId.equals(a.relatedEntityId())
                        && type.equalsIgnoreCase(a.type()));
        if (alreadyActive) {
            return;
        }
        alertBoard.raise(SOURCE, AlertDetails.builder()
                .type(type)
                .severity(AlertSeverity.CRITICAL)
                .status(AlertStatus.OPEN)
                .title(type)
                .message(message)
                .relatedEntity(ABOUT_SENSOR, sensorId)
                .build());
    }

    /** Every alert of the module, whatever its status. */
    @Transactional(readOnly = true)
    public List<AlertResponse> findAll() {
        return responses(alertBoard.list(SOURCE, null));
    }

    /** The alerts in one status: ACTIVE, ACKNOWLEDGED or RESOLVED. */
    @Transactional(readOnly = true)
    public List<AlertResponse> findByStatus(String status) {
        return responses(alertBoard.list(SOURCE, status(status)));
    }

    /** Moves an alert to ACKNOWLEDGED or RESOLVED. */
    @Transactional
    public AlertResponse updateStatus(Long id, AlertStatus status) {
        AlertDto changed = alertBoard.changeStatus(SOURCE, id, status)
                .orElseThrow(() -> new ResourceNotFoundException("Alert not found with id " + id));
        return responses(List.of(changed)).get(0);
    }

    /** Builds the responses, loading the referenced sensors, zones and batches once per list. */
    private List<AlertResponse> responses(List<AlertDto> alerts) {
        Map<Long, Sensor> sensors = byId(sensorRepository.findByIdIn(ids(alerts, ABOUT_SENSOR)), Sensor::getId);
        Map<Long, StorageZone> zones = byId(storageZoneRepository.findAllById(ids(alerts, ABOUT_ZONE)), StorageZone::getId);
        Map<Long, CropStorageBatch> batches = byId(batchRepository.findByIdIn(ids(alerts, ABOUT_BATCH)), CropStorageBatch::getId);
        return alerts.stream().map(a -> {
            Long about = parseId(a.relatedEntityId());
            Sensor sensor = ABOUT_SENSOR.equals(a.relatedEntityType()) ? sensors.get(about) : null;
            CropStorageBatch batch = ABOUT_BATCH.equals(a.relatedEntityType()) ? batches.get(about) : null;
            StorageZone zone = sensor != null ? sensor.getStorageZone()
                    : batch != null ? batch.getStorageZone()
                    : ABOUT_ZONE.equals(a.relatedEntityType()) ? zones.get(about) : null;
            return new AlertResponse(a.id(), a.type(), severityOut(a.severity()), a.message(), statusOut(a.status()),
                    sensor == null ? null : new SensorRef(sensor.getId(), sensor.getSensorCode(), sensor.getName()),
                    zone == null ? null : new ZoneRef(zone.getId(), zone.getZoneCode(), zone.getName()),
                    batch == null ? null : new BatchRef(batch.getId(), batch.getBatchCode()),
                    a.raisedAt());
        }).toList();
    }

    private static List<Long> ids(List<AlertDto> alerts, String about) {
        return alerts.stream().filter(a -> about.equals(a.relatedEntityType()))
                .map(a -> parseId(a.relatedEntityId())).filter(Objects::nonNull).distinct().toList();
    }

    private static <T> Map<Long, T> byId(Iterable<T> rows, Function<T, Long> id) {
        return java.util.stream.StreamSupport.stream(rows.spliterator(), false)
                .collect(Collectors.toMap(id, Function.identity()));
    }

    private static Long parseId(String id) {
        try {
            return id == null ? null : Long.valueOf(id);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Long requireId(EntityReferenceRequest reference, String name) {
        if (reference.id() == null) {
            throw new BusinessRuleException("A " + name + " reference requires an id");
        }
        return reference.id();
    }

    private static AlertStatus status(String value) {
        if (value == null || value.isBlank()) {
            return AlertStatus.OPEN;
        }
        AlertStatus status = STATUS_IN.get(value.trim().toUpperCase(Locale.ROOT));
        if (status == null) {
            throw new BadRequestException("Unknown alert status " + value + ": expected ACTIVE, ACKNOWLEDGED or RESOLVED");
        }
        return status;
    }

    private static AlertSeverity severity(String value) {
        if (value == null || value.isBlank()) {
            return AlertSeverity.CRITICAL;
        }
        AlertSeverity severity = SEVERITY_IN.get(value.trim().toUpperCase(Locale.ROOT));
        if (severity == null) {
            throw new BadRequestException("Unknown alert severity " + value + ": expected HIGH, MEDIUM or LOW");
        }
        return severity;
    }

    private static String statusOut(AlertStatus status) {
        return status == AlertStatus.OPEN ? "ACTIVE" : status.name();
    }

    private static String severityOut(AlertSeverity severity) {
        if (severity == null) {
            return null;
        }
        return switch (severity) {
            case CRITICAL -> "HIGH";
            case WARNING -> "MEDIUM";
            case INFO -> "LOW";
        };
    }
}
