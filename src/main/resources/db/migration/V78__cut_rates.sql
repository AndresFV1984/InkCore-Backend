-- Tabla cut_rates (catálogo Tarifas de corte, menú Papel).
-- El precio del corte depende de cuántos tamaños salen de un pliego; reemplaza
-- gradualmente el cut_value de los despieces asociados a cada papel.

CREATE TABLE IF NOT EXISTS indicolors.cut_rates (
    cut_rate_id              CHARACTER VARYING(64)   NOT NULL DEFAULT gen_random_uuid()::text,
    company_id               CHARACTER VARYING(64)   NOT NULL,
    name                     CHARACTER VARYING(150)  NOT NULL,
    min_sizes_per_sheet      INTEGER                 NOT NULL,
    max_sizes_per_sheet      INTEGER                 NOT NULL,
    cut_value                NUMERIC(12,2)           NOT NULL,
    paper_type_id            CHARACTER VARYING(64),
    package_unit             INTEGER,
    sheets_from              INTEGER,
    sheets_to                INTEGER,
    state                    BOOLEAN                 NOT NULL DEFAULT TRUE,
    creation_date            DATE                    NOT NULL DEFAULT CURRENT_DATE,
    updated_at               TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    CONSTRAINT cut_rates_pkey PRIMARY KEY (cut_rate_id),
    CONSTRAINT cut_rates_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT cut_rates_name_company_unique UNIQUE (company_id, name),
    CONSTRAINT cut_rates_min_sizes_check CHECK (min_sizes_per_sheet >= 1),
    CONSTRAINT cut_rates_range_check CHECK (max_sizes_per_sheet >= min_sizes_per_sheet),
    CONSTRAINT cut_rates_cut_value_check CHECK (cut_value > 0),
    CONSTRAINT cut_rates_tiers_check CHECK (
        (package_unit IS NULL OR package_unit > 0)
        AND (sheets_from IS NULL OR sheets_from >= 1)
        AND (sheets_to IS NULL OR sheets_to >= COALESCE(sheets_from, 1))
    )
);

CREATE INDEX IF NOT EXISTS idx_cut_rates_company_id ON indicolors.cut_rates (company_id);
CREATE INDEX IF NOT EXISTS idx_cut_rates_company_state ON indicolors.cut_rates (company_id, state);
CREATE INDEX IF NOT EXISTS idx_cut_rates_paper_type_id ON indicolors.cut_rates (paper_type_id);

COMMENT ON TABLE indicolors.cut_rates IS 'Tarifas de corte por rango de tamaños por pliego. Los rangos activos de una compañía no se cruzan (se valida en el API)';
COMMENT ON COLUMN indicolors.cut_rates.cut_rate_id IS 'Identificador único de la tarifa';
COMMENT ON COLUMN indicolors.cut_rates.company_id IS 'Compañía dueña de la tarifa';
COMMENT ON COLUMN indicolors.cut_rates.name IS 'Nombre de la tarifa (ej. Corte 3 a 4 tamaños)';
COMMENT ON COLUMN indicolors.cut_rates.min_sizes_per_sheet IS 'Tamaños por pliego: desde (inclusive)';
COMMENT ON COLUMN indicolors.cut_rates.max_sizes_per_sheet IS 'Tamaños por pliego: hasta (inclusive)';
COMMENT ON COLUMN indicolors.cut_rates.cut_value IS 'Valor corte por empaque (COP) del tramo; también es el cobro mínimo (1 empaque) del primer tramo';
COMMENT ON COLUMN indicolors.cut_rates.paper_type_id IS 'Tipo de papel (FK paper_types, se agrega en la migración de paper_types). NULL = Todos los tipos';
COMMENT ON COLUMN indicolors.cut_rates.package_unit IS 'Unidad de empaque (pliegos) a la que aplica la tarifa; viene de Precios papel (Empaque)';
COMMENT ON COLUMN indicolors.cut_rates.sheets_from IS 'Tramo: pliegos desde (inclusive). NULL = 1';
COMMENT ON COLUMN indicolors.cut_rates.sheets_to IS 'Tramo: pliegos hasta (inclusive). NULL = sin límite';
COMMENT ON COLUMN indicolors.cut_rates.state IS 'True=Activo, False=Inactivo';
COMMENT ON COLUMN indicolors.cut_rates.creation_date IS 'Fecha de registro de la tarifa';
COMMENT ON COLUMN indicolors.cut_rates.updated_at IS 'Fecha y hora de la última actualización';

GRANT ALL PRIVILEGES ON TABLE indicolors.cut_rates TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.cut_rates TO indicolors_app;

-- Tarifa de corte de cada fila de corte (production_order_paper_rows se crea en V31, antes que cut_rates).
ALTER TABLE indicolors.production_order_paper_rows
    ADD CONSTRAINT production_order_paper_rows_cut_rate_fk
        FOREIGN KEY (cut_rate_id) REFERENCES indicolors.cut_rates (cut_rate_id);
