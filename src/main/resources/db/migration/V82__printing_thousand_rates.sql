-- Tabla printing_thousand_rates (menú principal › Tarifas por millar de Impresión).
-- Cada fila es un tramo de hojas impresas [units_from, units_to] con su valor por millar; los tramos de un
-- grupo (rate_group_id) se cobran acumulados (igual que postpress_thousand_rates y cut_rates).
-- Una tarifa activa por combinación tipo de tinta (ink_type) + volteo (flip_type); se valida en el API.

CREATE TABLE IF NOT EXISTS indicolors.printing_thousand_rates (
    printing_thousand_rate_id CHARACTER VARYING(64)       NOT NULL DEFAULT gen_random_uuid()::text,
    rate_group_id             CHARACTER VARYING(64)       NOT NULL,
    company_id                CHARACTER VARYING(64)       NOT NULL,
    ink_type                  CHARACTER VARYING(20)       NOT NULL,
    flip_type                 CHARACTER VARYING(20)       NOT NULL,
    name                      CHARACTER VARYING(150)      NOT NULL,
    units_from                INTEGER                     NOT NULL DEFAULT 1,
    units_to                  INTEGER,
    value_per_thousand        NUMERIC(12,2)               NOT NULL,
    preferred                 BOOLEAN                     NOT NULL DEFAULT FALSE,
    state                     BOOLEAN                     NOT NULL DEFAULT TRUE,
    creation_date             DATE                        NOT NULL DEFAULT CURRENT_DATE,
    updated_at                TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    CONSTRAINT printing_thousand_rates_pkey PRIMARY KEY (printing_thousand_rate_id),
    CONSTRAINT printing_thousand_rates_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT printing_thousand_rates_ink_type_check CHECK (ink_type IN ('BASIC','PANTONE')),
    CONSTRAINT printing_thousand_rates_flip_type_check CHECK (flip_type IN ('NO_FLIP','GRIPPER_FLIP','SQUARE_FLIP')),
    CONSTRAINT printing_thousand_rates_units_check CHECK (
        units_from >= 1 AND (units_to IS NULL OR units_to >= units_from)
    ),
    CONSTRAINT printing_thousand_rates_value_check CHECK (value_per_thousand > 0)
);

CREATE INDEX IF NOT EXISTS idx_printing_thousand_rates_company ON indicolors.printing_thousand_rates (company_id, ink_type, flip_type);
CREATE INDEX IF NOT EXISTS idx_printing_thousand_rates_group ON indicolors.printing_thousand_rates (rate_group_id);

COMMENT ON TABLE indicolors.printing_thousand_rates IS 'Tarifas por millar de Impresión por tramos de hojas impresas. Una tarifa activa por tipo de tinta + volteo; se valida en el API';
COMMENT ON COLUMN indicolors.printing_thousand_rates.printing_thousand_rate_id IS 'Identificador único del tramo';
COMMENT ON COLUMN indicolors.printing_thousand_rates.rate_group_id IS 'Tarifa (grupo de tramos) a la que pertenece el tramo';
COMMENT ON COLUMN indicolors.printing_thousand_rates.company_id IS 'Compañía dueña de la tarifa';
COMMENT ON COLUMN indicolors.printing_thousand_rates.ink_type IS 'BASIC (Color básico) o PANTONE (la plancha lleva al menos una tinta Pantone)';
COMMENT ON COLUMN indicolors.printing_thousand_rates.flip_type IS 'NO_FLIP (sin volteo), GRIPPER_FLIP (volteo pinza) o SQUARE_FLIP (volteo escuadra)';
COMMENT ON COLUMN indicolors.printing_thousand_rates.name IS 'Nombre de la tarifa (igual en todos sus tramos)';
COMMENT ON COLUMN indicolors.printing_thousand_rates.units_from IS 'Tramo: hojas impresas desde (inclusive)';
COMMENT ON COLUMN indicolors.printing_thousand_rates.units_to IS 'Tramo: hojas impresas hasta (inclusive). NULL = sin límite';
COMMENT ON COLUMN indicolors.printing_thousand_rates.value_per_thousand IS 'Valor por millar (COP) del tramo; el del primer tramo también es el cobro mínimo (1 millar)';
COMMENT ON COLUMN indicolors.printing_thousand_rates.preferred IS 'Tarifa preferida de su tipo de tinta (todos sus volteos); una inactiva no puede ser preferida';
COMMENT ON COLUMN indicolors.printing_thousand_rates.state IS 'True=Activo, False=Inactivo';
COMMENT ON COLUMN indicolors.printing_thousand_rates.creation_date IS 'Fecha de registro del tramo';
COMMENT ON COLUMN indicolors.printing_thousand_rates.updated_at IS 'Fecha y hora de la última actualización';

GRANT ALL PRIVILEGES ON TABLE indicolors.printing_thousand_rates TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.printing_thousand_rates TO indicolors_app;

-- FKs tardías: production_order_print_entries (V33) ya tiene las columnas; aquí solo se enlazan.
ALTER TABLE indicolors.production_order_print_entries
    DROP CONSTRAINT IF EXISTS production_order_print_entries_printing_rate_fk;
ALTER TABLE indicolors.production_order_print_entries
    ADD CONSTRAINT production_order_print_entries_printing_rate_fk
        FOREIGN KEY (printing_thousand_rate_id) REFERENCES indicolors.printing_thousand_rates (printing_thousand_rate_id);
ALTER TABLE indicolors.production_order_print_entries
    DROP CONSTRAINT IF EXISTS production_order_print_entries_pantone_printing_rate_fk;
ALTER TABLE indicolors.production_order_print_entries
    ADD CONSTRAINT production_order_print_entries_pantone_printing_rate_fk
        FOREIGN KEY (pantone_printing_thousand_rate_id) REFERENCES indicolors.printing_thousand_rates (printing_thousand_rate_id);
