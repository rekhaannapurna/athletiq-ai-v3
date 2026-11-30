-- Additive object-storage metadata for cloud deployments (preserves all V1-V4 data)
ALTER TABLE videos ADD COLUMN storage_provider VARCHAR(20) NOT NULL DEFAULT 'LOCAL';
ALTER TABLE videos ADD COLUMN storage_bucket VARCHAR(120) NULL;
ALTER TABLE videos ADD COLUMN object_key VARCHAR(500) NULL;
ALTER TABLE videos ADD COLUMN annotated_object_key VARCHAR(500) NULL;
ALTER TABLE videos ADD COLUMN report_object_key VARCHAR(500) NULL;
