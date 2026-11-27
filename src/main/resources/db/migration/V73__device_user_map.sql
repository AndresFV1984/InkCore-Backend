-- Mapa usuario InkCore ↔ employeeNo en cada terminal Hikvision.

CREATE TABLE indicolors.device_user_map (
    map_id        CHARACTER VARYING(64) NOT NULL DEFAULT gen_random_uuid()::text,
    device_id     CHARACTER VARYING(64) NOT NULL,
    company_id    CHARACTER VARYING(64) NOT NULL,
    user_id       CHARACTER VARYING(64) NOT NULL,
    employee_no   CHARACTER VARYING(32) NOT NULL,
    sync_status   CHARACTER VARYING(20) NOT NULL DEFAULT 'pending',
    last_error    TEXT,
    synced_at     TIMESTAMP WITH TIME ZONE,
    consent_at    TIMESTAMP WITH TIME ZONE,
    consent_note  TEXT,
    created_at    TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    updated_at    TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    CONSTRAINT device_user_map_pkey PRIMARY KEY (map_id),
    CONSTRAINT device_user_map_device_fk
        FOREIGN KEY (device_id) REFERENCES indicolors.access_devices (device_id) ON DELETE CASCADE,
    CONSTRAINT device_user_map_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT device_user_map_user_fk
        FOREIGN KEY (user_id) REFERENCES indicolors.users (user_id),
    CONSTRAINT device_user_map_device_employee_uq UNIQUE (device_id, employee_no),
    CONSTRAINT device_user_map_device_user_uq UNIQUE (device_id, user_id),
    CONSTRAINT device_user_map_sync_status_ck
        CHECK (sync_status IN ('pending', 'synced', 'error'))
);

CREATE INDEX idx_device_user_map_device ON indicolors.device_user_map (device_id, sync_status);
CREATE INDEX idx_device_user_map_user ON indicolors.device_user_map (user_id);
CREATE INDEX idx_device_user_map_company ON indicolors.device_user_map (company_id);

COMMENT ON TABLE indicolors.device_user_map IS
    'Enrolamiento lógico: usuario de InkCore (users) asociado a employeeNo en un terminal. La biometría vive en device_user_credentials.';
COMMENT ON COLUMN indicolors.device_user_map.consent_at IS
    'Momento en que se registró consentimiento del titular para tratamiento biométrico (Ley 1581).';
COMMENT ON COLUMN indicolors.device_user_map.consent_note IS
    'Nota / referencia del consentimiento (no almacenar biometría aquí).';

GRANT ALL PRIVILEGES ON TABLE indicolors.device_user_map TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.device_user_map TO indicolors_app;
