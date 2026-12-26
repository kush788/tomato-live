UPDATE dispatch_outbox
SET processing_started_at = created_at
WHERE status = 'PROCESSING'
  AND processing_started_at IS NULL;