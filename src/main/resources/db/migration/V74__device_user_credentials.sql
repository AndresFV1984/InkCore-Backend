-- Credenciales biométricas / tarjeta por mapa usuario-terminal.
-- Separado de indicolors.users (Ley 1581): no mezclar con datos de cuenta.

CREATE TABLE indicolors.device_user_credentials (
    credential_id     CHARACTER VARYING(64) NOT NULL DEFAULT gen_random_uuid()::text,
    map_id            CHARACTER VARYING(64) NOT NULL,
    company_id        CHARACTER VARYING(64) NOT NULL,
    credential_type   CHARACTER VARYING(20) NOT NULL,
    card_no           CHARACTER VARYING(64),
    face_object_key   CHARACTER VARYING(512),
    fingerprint_slots JSONB,
    raw_meta_json     JSONB,
    created_at        TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    updated_at        TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    CONSTRAINT device_user_credentials_pkey PRIMARY KEY (credential_id),
    CONSTRAINT device_user_credentials_map_fk
        FOREIGN KEY (map_id) REFERENCES indicolors.device_user_map (map_id) ON DELETE CASCADE,
    CONSTRAINT device_user_credentials_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT device_user_credentials_type_ck
        CHECK (credential_type IN ('card', 'face', 'fingerprint', 'password', 'mixed')),
    CONSTRAINT device_user_credentials_map_type_uq UNIQUE (map_id, credential_type)
);

CREATE INDEX idx_device_user_credentials_map ON indicolors.device_user_credentials (map_id);
CREATE INDEX idx_device_user_credentials_company ON indicolors.device_user_credentials (company_id);

COMMENT ON TABLE indicolors.device_user_credentials IS
    'Credenciales para sync ISAPI al terminal. Face/fingerprint como object keys privados o metadatos; nunca columnas en users.';
COMMENT ON COLUMN indicolors.device_user_credentials.face_object_key IS
    'Clave en object storage privado de la foto/plantilla facial (no URL pública).';
COMMENT ON COLUMN indicolors.device_user_credentials.fingerprint_slots IS
    'Metadatos de huellas (p. ej. slots enrolados); plantillas crudas preferiblemente fuera de BD.';

GRANT ALL PRIVILEGES ON TABLE indicolors.device_user_credentials TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.device_user_credentials TO indicolors_app;
