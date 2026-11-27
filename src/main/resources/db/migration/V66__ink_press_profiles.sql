-- Preajuste de tinta CPC (GTO / offset): perfiles de prensa.
-- Sin Ghostscript: fuentes 1-bit TIFF / CIP3 / JDF / PDFBox.

CREATE TABLE indicolors.ink_press_profiles (
    ink_press_profile_id   CHARACTER VARYING(64)  NOT NULL DEFAULT gen_random_uuid()::text,
    company_id             CHARACTER VARYING(64)  NOT NULL,
    machine_id             CHARACTER VARYING(64),
    name                   CHARACTER VARYING(150) NOT NULL,
    zones                  INTEGER                NOT NULL DEFAULT 16,
    usable_width_mm        NUMERIC(10,3)          NOT NULL DEFAULT 520,
    gripper_margin_mm      NUMERIC(10,3)          NOT NULL DEFAULT 0,
    side_margin_mm         NUMERIC(10,3)          NOT NULL DEFAULT 0,
    rotation_degrees       INTEGER                NOT NULL DEFAULT 0,
    reverse_zone_order     BOOLEAN                NOT NULL DEFAULT FALSE,
    unit_color_order       JSONB                  NOT NULL DEFAULT '["C","M","Y","K"]'::jsonb,
    panel_scale_min        NUMERIC(8,2)           NOT NULL DEFAULT 2,
    panel_scale_max        NUMERIC(8,2)           NOT NULL DEFAULT 16,
    active                 BOOLEAN                NOT NULL DEFAULT TRUE,
    created_at             TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    CONSTRAINT ink_press_profiles_pkey PRIMARY KEY (ink_press_profile_id),
    CONSTRAINT ink_press_profiles_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT ink_press_profiles_machine_fk
        FOREIGN KEY (machine_id) REFERENCES indicolors.machines (machine_id),
    CONSTRAINT ink_press_profiles_company_name_uq UNIQUE (company_id, name),
    CONSTRAINT ink_press_profiles_zones_ck CHECK (zones >= 1),
    CONSTRAINT ink_press_profiles_rotation_ck CHECK (rotation_degrees IN (0, 90, 180, 270))
);

CREATE UNIQUE INDEX uq_ink_press_profiles_machine
    ON indicolors.ink_press_profiles (machine_id)
    WHERE machine_id IS NOT NULL;

CREATE INDEX idx_ink_press_profiles_machine
    ON indicolors.ink_press_profiles (machine_id);

COMMENT ON TABLE indicolors.ink_press_profiles IS
    'Perfiles CPC de prensa (zonas, márgenes, orden de unidades) por compañía.';
COMMENT ON COLUMN indicolors.ink_press_profiles.machine_id IS
    'Máquina del catálogo (subetapa impresion-preajuste) asociada a este perfil CPC; semilla: Heidelberg GTO VP 52';

GRANT ALL PRIVILEGES ON TABLE indicolors.ink_press_profiles TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.ink_press_profiles TO indicolors_app;

-- Semilla CPC Heidelberg GTO VP 52 (36×52 cm, 16 zonas CPC).
INSERT INTO indicolors.ink_press_profiles (
    ink_press_profile_id, company_id, machine_id, name, zones, usable_width_mm,
    gripper_margin_mm, side_margin_mm, rotation_degrees, reverse_zone_order,
    unit_color_order, panel_scale_min, panel_scale_max, active
) VALUES (
    'ink-press-gto52-seed',
    'company-seed-001',
    'machine-seed-impresion-preajuste-001',
    'Heidelberg GTO VP 52',
    16, 520, 0, 0, 0, FALSE,
    '["C","M","Y","K"]'::jsonb, 2, 16, TRUE
) ON CONFLICT DO NOTHING;
