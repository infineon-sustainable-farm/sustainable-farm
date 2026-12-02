package com.infineonbit.sustainablefarm.modules.cropstorage.service;

import com.infineonbit.sustainablefarm.modules.cropstorage.entity.MovementType;
import com.infineonbit.sustainablefarm.modules.cropstorage.dto.AlertCreateRequest;
import com.infineonbit.sustainablefarm.modules.cropstorage.dto.EntityReferenceRequest;
import com.infineonbit.sustainablefarm.core.exception.ResourceNotFoundException;
import com.infineonbit.sustainablefarm.modules.notification.api.AlertBoard;
import com.infineonbit.sustainablefarm.modules.notification.api.AlertDetails;
import com.infineonbit.sustainablefarm.modules.notification.api.AlertDto;
import com.infineonbit.sustainablefarm.modules.notification.api.SourceModule;
import com.infineonbit.sustainablefarm.modules.cropstorage.entity.CropStorageBatch;
import com.infineonbit.sustainablefarm.modules.cropstorage.entity.Sensor;
import com.infineonbit.sustainablefarm.modules.cropstorage.entity.SensorReading;
import com.infineonbit.sustainablefarm.modules.cropstorage.entity.StockMovement;
import com.infineonbit.sustainablefarm.modules.cropstorage.entity.StorageZone;
import com.infineonbit.sustainablefarm.modules.cropstorage.entity.Supplier;
import com.infineonbit.sustainablefarm.modules.cropstorage.repository.CropStorageBatchRepository;
import com.infineonbit.sustainablefarm.modules.cropstorage.repository.SensorReadingRepository;
import com.infineonbit.sustainablefarm.modules.cropstorage.repository.SensorRepository;
import com.infineonbit.sustainablefarm.modules.cropstorage.repository.StorageZoneRepository;
import com.infineonbit.sustainablefarm.modules.cropstorage.repository.StockMovementRepository;
import com.infineonbit.sustainablefarm.modules.cropstorage.repository.SupplierRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CropStorageReferenceResolutionTest {

    @Test
    void batchCreateReplacesNestedReferenceShellsWithStoredReferences() {
        CropStorageBatchRepository batches = mock(CropStorageBatchRepository.class);
        SupplierRepository suppliers = mock(SupplierRepository.class);
        StorageZoneRepository zones = mock(StorageZoneRepository.class);
        Supplier storedSupplier = new Supplier();
        StorageZone storedZone = new StorageZone();
        storedSupplier.setId(5L);
        storedZone.setId(6L);
        when(suppliers.findById(5L)).thenReturn(Optional.of(storedSupplier));
        // The zone is read with a row lock before its capacity is checked.
        when(zones.findForUpdateById(6L)).thenReturn(Optional.of(storedZone));
        when(batches.save(any(CropStorageBatch.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CropStorageBatch request = new CropStorageBatch();
        Supplier supplierReference = new Supplier();
        supplierReference.setId(5L);
        StorageZone zoneReference = new StorageZone();
        zoneReference.setId(6L);
        request.setSupplier(supplierReference);
        request.setStorageZone(zoneReference);

        new CropStorageBatchService(batches, suppliers, zones, mock(SharedReferences.class),
                mock(com.infineonbit.sustainablefarm.core.money.CurrencyConversion.class)).create(request);

        assertSame(storedSupplier, request.getSupplier());
        assertSame(storedZone, request.getStorageZone());
        verify(suppliers).findById(5L);
        verify(zones).findForUpdateById(6L);
    }

    @Test
    void alertCreateChecksEveryReferenceAndRaisesTheAlertAboutTheSensor() {
        AlertBoard board = mock(AlertBoard.class);
        SensorRepository sensors = mock(SensorRepository.class);
        StorageZoneRepository zones = mock(StorageZoneRepository.class);
        CropStorageBatchRepository batches = mock(CropStorageBatchRepository.class);
        Sensor storedSensor = new Sensor();
        storedSensor.setId(5L);
        StorageZone storedZone = new StorageZone();
        storedZone.setId(6L);
        CropStorageBatch storedBatch = new CropStorageBatch();
        storedBatch.setId(7L);
        when(sensors.findById(5L)).thenReturn(Optional.of(storedSensor));
        when(zones.findById(6L)).thenReturn(Optional.of(storedZone));
        when(batches.findById(7L)).thenReturn(Optional.of(storedBatch));
        when(board.raise(any(), any())).thenAnswer(invocation -> {
            AlertDetails d = invocation.getArgument(1);
            return new AlertDto(11L, SourceModule.CROPSTORAGE, null, d.type(), d.severity(), d.status(), d.title(),
                    d.message(), d.relatedEntityType(), d.relatedEntityId(), null, null, null, false, null,
                    java.time.Instant.now(), null, java.time.Instant.now(), java.time.Instant.now());
        });

        new AlertService(board, sensors, zones, batches).create(new AlertCreateRequest("DAMAGE", "HIGH", "Observed",
                "ACTIVE", new EntityReferenceRequest(5L), new EntityReferenceRequest(6L), new EntityReferenceRequest(7L)));

        var details = org.mockito.ArgumentCaptor.forClass(AlertDetails.class);
        verify(board).raise(org.mockito.ArgumentMatchers.eq(SourceModule.CROPSTORAGE), details.capture());
        assertEquals("crop_storage_sensor", details.getValue().relatedEntityType());
        assertEquals("5", details.getValue().relatedEntityId());
        verify(zones).findById(6L);
        verify(batches).findById(7L);
    }

    @Test
    void alertCreateWithAnUnknownBatchRaisesNothing() {
        AlertBoard board = mock(AlertBoard.class);
        CropStorageBatchRepository batches = mock(CropStorageBatchRepository.class);
        when(batches.findById(7L)).thenReturn(Optional.empty());
        AlertService service = new AlertService(board, mock(SensorRepository.class), mock(StorageZoneRepository.class), batches);

        org.junit.jupiter.api.Assertions.assertThrows(ResourceNotFoundException.class, () -> service.create(
                new AlertCreateRequest("DAMAGE", "HIGH", "Observed", "ACTIVE", null, null, new EntityReferenceRequest(7L))));
        org.mockito.Mockito.verifyNoInteractions(board);
    }

    @Test
    void sensorCreateReplacesNestedZoneReferenceWithStoredZone() {
        SensorRepository sensors = mock(SensorRepository.class);
        StorageZoneRepository zones = mock(StorageZoneRepository.class);
        StorageZone storedZone = new StorageZone();
        storedZone.setId(6L);
        when(zones.findById(6L)).thenReturn(Optional.of(storedZone));
        when(sensors.save(any(Sensor.class))).thenAnswer(invocation -> invocation.getArgument(0));
        Sensor request = new Sensor();
        StorageZone zoneReference = new StorageZone();
        zoneReference.setId(6L);
        request.setStorageZone(zoneReference);

        new SensorService(sensors, zones).create(request);

        assertSame(storedZone, request.getStorageZone());
    }

    @Test
    void sensorReadingCreateAttachesStoredSensorInsteadOfRequestShell() {
        SensorReadingRepository readings = mock(SensorReadingRepository.class);
        SensorRepository sensors = mock(SensorRepository.class);
        AlertService alerts = mock(AlertService.class);
        Sensor storedSensor = new Sensor();
        storedSensor.setId(5L);
        when(sensors.findWithStorageZoneById(5L)).thenReturn(Optional.of(storedSensor));
        when(readings.save(any(SensorReading.class))).thenAnswer(invocation -> invocation.getArgument(0));
        SensorReading request = new SensorReading();
        Sensor sensorReference = new Sensor();
        sensorReference.setId(5L);
        request.setSensor(sensorReference);

        new SensorReadingService(readings, sensors, alerts).create(request);

        assertSame(storedSensor, request.getSensor());
        verify(sensors).findWithStorageZoneById(5L);
    }

    @Test
    void stockMovementCreateReplacesBatchAndBothZoneReferenceShells() {
        StockMovementRepository movements = mock(StockMovementRepository.class);
        CropStorageBatchRepository batches = mock(CropStorageBatchRepository.class);
        StorageZoneRepository zones = mock(StorageZoneRepository.class);
        CropStorageBatch storedBatch = new CropStorageBatch();
        storedBatch.setId(7L);
        storedBatch.setCurrentQuantityKg(new BigDecimal("2"));
        StorageZone storedFromZone = new StorageZone();
        storedFromZone.setId(6L);
        StorageZone storedToZone = new StorageZone();
        storedToZone.setId(8L);
        storedToZone.setCapacityKg(new BigDecimal("10"));
        when(batches.findWithRelationshipsById(7L)).thenReturn(Optional.of(storedBatch));
        when(zones.findById(6L)).thenReturn(Optional.of(storedFromZone));
        // The destination zone is read with a row lock to serialize capacity checks.
        when(zones.findForUpdateById(8L)).thenReturn(Optional.of(storedToZone));
        when(batches.findByStorageZoneId(8L)).thenReturn(List.of());
        when(batches.save(any(CropStorageBatch.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(movements.save(any(StockMovement.class))).thenAnswer(invocation -> invocation.getArgument(0));

        StockMovement request = new StockMovement();
        request.setType(MovementType.TRANSFER);
        request.setQuantityKg(BigDecimal.ONE);
        CropStorageBatch batchReference = new CropStorageBatch();
        batchReference.setId(7L);
        StorageZone fromReference = new StorageZone();
        fromReference.setId(6L);
        StorageZone toReference = new StorageZone();
        toReference.setId(8L);
        request.setBatch(batchReference);
        request.setFromZone(fromReference);
        request.setToZone(toReference);

        new StockMovementService(movements, batches, zones).create(request);

        assertSame(storedBatch, request.getBatch());
        assertSame(storedFromZone, request.getFromZone());
        assertSame(storedToZone, request.getToZone());
    }
}
