-- Bitácora de acciones / sync / errores por terminal.

CREATE TABLE indicolors.device_sync_logs (
    log_id      CHARACTER VARYING(64) NOT NULL DEFAULT gen_random_uuid()::text,
    device_id   CHARACTER VARYING(64) NOT NULL,
    company_id  CHARACTER VARYING(64) NOT NULL,
    action      CHARACTER VARYING(80) NOT NULL,
    success     BOOLEAN               NOT NULL,
    message     TEXT,
    payload     JSONB,
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    CONSTRAINT device_sync_logs_pkey PRIMARY KEY (log_id),
    CONSTRAINT device_sync_logs_device_fk
        FOREIGN KEY (device_id) REFERENCES indicolors.access_devices (device_id) ON DELETE CASCADE,
    CONSTRAINT device_sync_logs_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id)
);

CREATE INDEX idx_device_sync_logs_device_time
    ON indicolors.device_sync_logs (device_id, created_at DESC);
CREATE INDEX idx_device_sync_logs_company_time
    ON indicolors.device_sync_logs (company_id, created_at DESC);

COMMENT ON TABLE indicolors.device_sync_logs IS
    'Auditoría de pruebas de conexión, apply-config, sync eventos, webhook errors, etc.';

GRANT ALL PRIVILEGES ON TABLE indicolors.device_sync_logs TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.device_sync_logs TO indicolors_app;
