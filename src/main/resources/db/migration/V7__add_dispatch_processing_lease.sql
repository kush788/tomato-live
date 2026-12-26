ALTER TABLE dispatch_outbox
ADD COLUMN processing_started_at TIMESTAMPTZ;

CREATE INDEX idx_dispatch_outbox_stale_processing
ON dispatch_outbox(processing_started_at)
WHERE status = 'PROCESSING';