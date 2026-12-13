ALTER TABLE companion_request
    ADD COLUMN expiration_reason VARCHAR(32) NULL;

UPDATE companion_request SET expiration_reason = 'UNKNOWN' WHERE status = 'EXPIRED';
