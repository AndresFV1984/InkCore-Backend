-- Tabla company_settings: parámetros generales de la aplicación por compañía
-- (pantalla Configuración). Columnas tipadas, una fila por compañía.
-- Si la compañía no tiene fila, el API responde los valores por defecto.

CREATE TABLE IF NOT EXISTS indicolors.company_settings (
    company_id         CHARACTER VARYING(64)        NOT NULL,
    cut_trim_mm        NUMERIC(6,2)                 NOT NULL DEFAULT 0,
    prepress_bleed_mm  NUMERIC(5,2)                 NOT NULL DEFAULT 3,
    updated_at         TIMESTAMP WITHOUT TIME ZONE  NOT NULL DEFAULT now(),
    CONSTRAINT company_settings_pkey PRIMARY KEY (company_id),
    CONSTRAINT company_settings_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT company_settings_cut_trim_mm_check
        CHECK (cut_trim_mm >= 0 AND cut_trim_mm <= 100),
    CONSTRAINT company_settings_prepress_bleed_mm_check
        CHECK (prepress_bleed_mm >= 0 AND prepress_bleed_mm <= 20)
);

COMMENT ON TABLE indicolors.company_settings IS 'Parámetros generales por compañía (pantalla Configuración), agrupados por módulo del menú';
COMMENT ON COLUMN indicolors.company_settings.company_id IS 'Compañía dueña de la configuración';
COMMENT ON COLUMN indicolors.company_settings.cut_trim_mm IS 'Producción › Corte: refile por borde (mm) que la guillotina recorta al pliego antes de dividirlo. 0 = pliego completo';
COMMENT ON COLUMN indicolors.company_settings.prepress_bleed_mm IS 'Producción › Preprensa: milímetros que el diseño se extiende por fuera de cada lado de la pieza y se eliminan al refilar. Se precarga en los nuevos registros de planchas. 0 a 20 mm';
COMMENT ON COLUMN indicolors.company_settings.updated_at IS 'Fecha y hora de la última actualización';

GRANT ALL PRIVILEGES ON TABLE indicolors.company_settings TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.company_settings TO indicolors_app;

-- Una fila por compañía con los valores iniciales; las que ya tienen fila no se tocan.
INSERT INTO indicolors.company_settings (company_id)
SELECT c.company_id
FROM indicolors.companies c
ON CONFLICT (company_id) DO NOTHING;
