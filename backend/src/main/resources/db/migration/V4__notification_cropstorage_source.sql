-- Crop Storage raises its alerts through the notification module (ADR 0004): it becomes an
-- alert source next to Energy Supply, Sales and Marketing and Water Supply.
ALTER TABLE alert DROP CONSTRAINT alert_source_module_check;
ALTER TABLE alert ADD CONSTRAINT alert_source_module_check
    CHECK (source_module IN ('CROPSTORAGE', 'ENERGYSUPPLY', 'SALESMARKETING', 'WATERSUPPLY'));
