-- Run once on databases created before invoice soft-delete support.
ALTER TABLE hoadon
    ADD COLUMN isDeleted BOOLEAN NOT NULL DEFAULT FALSE;
