-- Terminales de control de acceso / asistencia (Hikvision DS-K1T320MFX y compatibles).

CREATE TABLE indicolors.access_devices (
    device_id            CHARACTER VARYING(64)  NOT NULL DEFAULT gen_random_uuid()::text,
    company_id           CHARACTER VARYING(64)  NOT NULL,
    name                 CHARACTER VARYING(150) NOT NULL,
    description          TEXT,
    location             CHARACTER VARYING(200),
    model                CHARACTER VARYING(80)  NOT NULL DEFAULT 'DS-K1T320MFX',
    serial_number        CHARACTER VARYING(120),
    firmware_version     CHARACTER VARYING(80),
    ip_address           CHARACTER VARYING(45)  NOT NULL,
    port                 INTEGER                NOT NULL DEFAULT 80,
    protocol             CHARACTER VARYING(8)   NOT NULL DEFAULT 'http',
    verify_tls           BOOLEAN                NOT NULL DEFAULT FALSE,
    username             CHARACTER VARYING(100) NOT NULL,
    password_ciphertext  BYTEA                  NOT NULL,
    password_iv          BYTEA                  NOT NULL,
    password_tag         BYTEA                  NOT NULL,
    timezone             CHARACTER VARYING(64)  NOT NULL DEFAULT 'America/Bogota',
    attendance_mode      CHARACTER VARYING(20)  NOT NULL DEFAULT 'manual_auto',
    default_direction    CHARACTER VARYING(20)  NOT NULL DEFAULT 'check_in',
    webhook_token             CHARACTER VARYING(64)  NOT NULL,
    webhook_enabled           BOOLEAN                NOT NULL DEFAULT TRUE,
    webhook_base_url          CHARACTER VARYING(512),
    sync_log_retention_days   INTEGER                NOT NULL DEFAULT 14,
    sync_log_max_per_device    INTEGER                NOT NULL DEFAULT 200,
    status                    CHARACTER VARYING(20)  NOT NULL DEFAULT 'unknown',
    last_seen_at              TIMESTAMP WITH TIME ZONE,
    last_event_at             TIMESTAMP WITH TIME ZONE,
    last_sync_at              TIMESTAMP WITH TIME ZONE,
    is_active                 BOOLEAN                NOT NULL DEFAULT TRUE,
    created_by                CHARACTER VARYING(64),
    created_at                TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    updated_at                TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    CONSTRAINT access_devices_pkey PRIMARY KEY (device_id),
    CONSTRAINT access_devices_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT access_devices_created_by_fk
        FOREIGN KEY (created_by) REFERENCES indicolors.users (user_id),
    CONSTRAINT access_devices_webhook_token_uq UNIQUE (webhook_token),
    CONSTRAINT access_devices_serial_company_uq UNIQUE (company_id, serial_number),
    CONSTRAINT access_devices_port_ck CHECK (port >= 1 AND port <= 65535),
    CONSTRAINT access_devices_protocol_ck CHECK (protocol IN ('http', 'https')),
    CONSTRAINT access_devices_attendance_mode_ck
        CHECK (attendance_mode IN ('manual', 'auto', 'manual_auto')),
    CONSTRAINT access_devices_default_direction_ck
        CHECK (default_direction IN ('check_in', 'check_out')),
    CONSTRAINT access_devices_status_ck
        CHECK (status IN ('online', 'offline', 'unknown')),
    CONSTRAINT access_devices_sync_log_retention_ck
        CHECK (sync_log_retention_days >= 1 AND sync_log_retention_days <= 3650),
    CONSTRAINT access_devices_sync_log_max_ck
        CHECK (sync_log_max_per_device >= 10 AND sync_log_max_per_device <= 100000)
);

CREATE INDEX idx_access_devices_company_id ON indicolors.access_devices (company_id);
CREATE INDEX idx_access_devices_company_active ON indicolors.access_devices (company_id, is_active);
CREATE INDEX idx_access_devices_status ON indicolors.access_devices (company_id, status);
CREATE INDEX idx_access_devices_ip ON indicolors.access_devices (company_id, ip_address);

COMMENT ON TABLE indicolors.access_devices IS
    'Terminales Hikvision (u compatibles ISAPI) para control de acceso y asistencia. Contraseña cifrada AES-256-GCM; nunca en texto plano.';
COMMENT ON COLUMN indicolors.access_devices.password_ciphertext IS 'Contraseña del dispositivo cifrada (AES-256-GCM).';
COMMENT ON COLUMN indicolors.access_devices.password_iv IS 'IV (nonce) del cifrado AES-GCM.';
COMMENT ON COLUMN indicolors.access_devices.password_tag IS 'Auth tag AES-GCM.';
COMMENT ON COLUMN indicolors.access_devices.webhook_token IS 'Token opaco único para POST /hikvision/events/{token}.';
COMMENT ON COLUMN indicolors.access_devices.webhook_base_url IS
    'Base URL pública configurada desde el frontend para armar el webhook del terminal. Null = usar DEVICE_PUBLIC_BASE_URL del servidor.';
COMMENT ON COLUMN indicolors.access_devices.sync_log_retention_days IS
    'Días a conservar en device_sync_logs para este terminal (configurable en el frontend).';
COMMENT ON COLUMN indicolors.access_devices.sync_log_max_per_device IS
    'Máximo de filas de bitácora para este terminal (configurable en el frontend).';
COMMENT ON COLUMN indicolors.access_devices.serial_number IS 'Número de serie reportado por ISAPI; único por compañía cuando está presente.';

GRANT ALL PRIVILEGES ON TABLE indicolors.access_devices TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.access_devices TO indicolors_app;

-- Semilla demo: ciphertext/iv/tag placeholder (32/12/16 bytes). Reemplazar contraseña real desde la UI.
-- DEVICE_SECRET_KEY de demo documentada en docs/hikvision/README.md.
INSERT INTO indicolors.access_devices (
    device_id,
    company_id,
    name,
    description,
    location,
    model,
    serial_number,
    firmware_version,
    ip_address,
    port,
    protocol,
    verify_tls,
    username,
    password_ciphertext,
    password_iv,
    password_tag,
    timezone,
    attendance_mode,
    default_direction,
    webhook_token,
    webhook_enabled,
    status,
    is_active,
    created_by
) VALUES (
    'access-device-seed-001',
    'company-seed-001',
    'Portería principal',
    'Terminal demo Hikvision DS-K1T320MFX (reemplazar IP y contraseña).',
    'Recepción',
    'DS-K1T320MFX',
    NULL,
    NULL,
    '192.168.1.64',
    80,
    'http',
    FALSE,
    'admin',
    decode('0000000000000000000000000000000000000000000000000000000000000000', 'hex'),
    decode('000000000000000000000000', 'hex'),
    decode('00000000000000000000000000000000', 'hex'),
    'America/Bogota',
    'manual_auto',
    'check_in',
    'seed-webhook-token-access-device-001',
    TRUE,
    'unknown',
    TRUE,
    'seed-cfg-9f1a2b3c4d5e6f7a8b9c0d1e2f3a4b5c'
);
