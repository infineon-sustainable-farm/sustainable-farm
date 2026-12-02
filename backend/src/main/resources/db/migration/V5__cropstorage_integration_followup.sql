-- Crop Storage integration follow-up (issue #108).
--
-- 1. The alerts move to the shared alert table of the notification module (source CROPSTORAGE,
--    allowed by V4): the module table crop_storage_alert is dropped. The demo data is the only
--    data at this stage (the database is rebuilt from the migrations and the seeds).
-- 2. A stored batch links to the Product Transformation batch and packaged lot it comes from.
-- 3. Free-text values become fixed lists, stored as the enum names.
-- 4. Indexes on the foreign key columns, as in V1.

-- 1. Alerts --------------------------------------------------------------------------------

DROP TABLE crop_storage_alert;

-- 2. Product Transformation links ------------------------------------------------------------

ALTER TABLE crop_storage_batch ADD COLUMN processing_batch_id bigint;
ALTER TABLE crop_storage_batch ADD COLUMN packaging_record_id bigint;

-- producttransformation: the processing batch (producttransformation.api.ProcessingBatchLookup).
ALTER TABLE ONLY crop_storage_batch
    ADD CONSTRAINT fk_crop_storage_batch_processing_batch FOREIGN KEY (processing_batch_id) REFERENCES batch(id);
-- producttransformation: the packaged lot (producttransformation.api.PackagedLotLookup).
ALTER TABLE ONLY crop_storage_batch
    ADD CONSTRAINT fk_crop_storage_batch_packaging_record FOREIGN KEY (packaging_record_id) REFERENCES packaging_record(id);

-- Existing entries: the batch code of an entry is the Product Transformation batch code.
UPDATE crop_storage_batch c SET processing_batch_id = b.id FROM batch b WHERE b.code = c.batch_code;

-- 3. Fixed lists -----------------------------------------------------------------------------

UPDATE crop_storage_batch SET origin = upper(trim(origin)) WHERE origin IS NOT NULL;
UPDATE crop_storage_batch SET origin = NULL WHERE origin NOT IN ('FARM', 'SUPPLIER');
UPDATE crop_storage_batch SET quality_grade = upper(trim(quality_grade)) WHERE quality_grade IS NOT NULL;
UPDATE crop_storage_batch SET quality_grade = NULL WHERE quality_grade NOT IN ('A', 'B', 'C');
UPDATE quality_check SET quality_grade = upper(trim(quality_grade)) WHERE quality_grade IS NOT NULL;
UPDATE quality_check SET quality_grade = NULL WHERE quality_grade NOT IN ('A', 'B', 'C');
UPDATE sensor SET sensor_type = upper(trim(sensor_type)) WHERE sensor_type IS NOT NULL;
UPDATE sensor SET sensor_type = NULL WHERE sensor_type NOT IN ('TEMPERATURE', 'HUMIDITY', 'TEMPERATURE_HUMIDITY');
UPDATE loss_record SET cause = CASE
        WHEN cause IS NULL THEN NULL
        WHEN lower(cause) LIKE '%overrip%' THEN 'OVERRIPE'
        WHEN lower(cause) LIKE '%mould%' OR lower(cause) LIKE '%mold%' OR lower(cause) LIKE '%moist%' THEN 'MOULD_OR_MOISTURE'
        WHEN lower(cause) LIKE '%damage%' THEN 'PHYSICAL_DAMAGE'
        ELSE 'OTHER' END;

ALTER TABLE crop_storage_batch ALTER COLUMN origin TYPE character varying(20);
ALTER TABLE crop_storage_batch ALTER COLUMN quality_grade TYPE character varying(2);
ALTER TABLE quality_check ALTER COLUMN quality_grade TYPE character varying(2);
ALTER TABLE sensor ALTER COLUMN sensor_type TYPE character varying(30);
ALTER TABLE loss_record ALTER COLUMN cause TYPE character varying(30);

ALTER TABLE crop_storage_batch
    ADD CONSTRAINT crop_storage_batch_origin_check CHECK (origin IN ('FARM', 'SUPPLIER'));
ALTER TABLE crop_storage_batch
    ADD CONSTRAINT crop_storage_batch_quality_grade_check CHECK (quality_grade IN ('A', 'B', 'C'));
ALTER TABLE quality_check
    ADD CONSTRAINT quality_check_quality_grade_check CHECK (quality_grade IN ('A', 'B', 'C'));
ALTER TABLE sensor
    ADD CONSTRAINT sensor_sensor_type_check CHECK (sensor_type IN ('TEMPERATURE', 'HUMIDITY', 'TEMPERATURE_HUMIDITY'));
ALTER TABLE loss_record
    ADD CONSTRAINT loss_record_cause_check CHECK (cause IN ('OVERRIPE', 'MOULD_OR_MOISTURE', 'PHYSICAL_DAMAGE', 'OTHER'));

-- 4. Indexes on foreign key columns ------------------------------------------------------------

CREATE INDEX idx_crop_storage_batch_storage_zone_id ON crop_storage_batch (storage_zone_id);
CREATE INDEX idx_crop_storage_batch_supplier_id ON crop_storage_batch (supplier_id);
CREATE INDEX idx_crop_storage_batch_harvest_id ON crop_storage_batch (harvest_id);
CREATE INDEX idx_crop_storage_batch_variety_key ON crop_storage_batch (variety_key);
CREATE INDEX idx_crop_storage_batch_processing_batch_id ON crop_storage_batch (processing_batch_id);
CREATE INDEX idx_crop_storage_batch_packaging_record_id ON crop_storage_batch (packaging_record_id);
CREATE INDEX idx_stock_movement_batch_id ON stock_movement (batch_id);
CREATE INDEX idx_stock_movement_from_zone_id ON stock_movement (from_zone_id);
CREATE INDEX idx_stock_movement_to_zone_id ON stock_movement (to_zone_id);
CREATE INDEX idx_quality_check_batch_id ON quality_check (batch_id);
CREATE INDEX idx_quality_check_inspector_person_id ON quality_check (inspector_person_id);
CREATE INDEX idx_loss_record_batch_id ON loss_record (batch_id);
CREATE INDEX idx_sensor_storage_zone_id ON sensor (storage_zone_id);
CREATE INDEX idx_sensor_reading_sensor_id_measured_at ON sensor_reading (sensor_id, measured_at);
