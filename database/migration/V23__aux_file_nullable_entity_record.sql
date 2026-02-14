-- V23: Make entity_id and record_id nullable in aux_file
-- Allows standalone document uploads not attached to any record

ALTER TABLE aux_file ALTER COLUMN entity_id DROP NOT NULL;
ALTER TABLE aux_file ALTER COLUMN record_id DROP NOT NULL;
