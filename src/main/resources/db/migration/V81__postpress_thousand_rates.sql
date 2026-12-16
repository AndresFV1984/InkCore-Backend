-- Tabla postpress_thousand_rates (Catálogos › Tarifas por millar de Terminados y Acabados).
-- Mismo funcionamiento que cut_rates: cada fila es un tramo de tamaños buenos [units_from, units_to]
-- con su valor por millar; los tramos de un grupo (rate_group_id) se cobran acumulados.

CREATE TABLE IF NOT EXISTS indicolors.postpress_thousand_rates (
    postpress_thousand_rate_id CHARACTER VARYING(64)       NOT NULL DEFAULT gen_random_uuid()::text,
    rate_group_id              CHARACTER VARYING(64)       NOT NULL,
    company_id                 CHARACTER VARYING(64)       NOT NULL,
    postpress_type             CHARACTER VARYING(20)       NOT NULL,
    catalog_item_id            CHARACTER VARYING(64),
    name                       CHARACTER VARYING(150)      NOT NULL,
    units_from                 INTEGER                     NOT NULL DEFAULT 1,
    units_to                   INTEGER,
    value_per_thousand         NUMERIC(12,2)               NOT NULL,
    preferred                  BOOLEAN                     NOT NULL DEFAULT FALSE,
    state                      BOOLEAN                     NOT NULL DEFAULT TRUE,
    creation_date              DATE                        NOT NULL DEFAULT CURRENT_DATE,
    updated_at                 TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    CONSTRAINT postpress_thousand_rates_pkey PRIMARY KEY (postpress_thousand_rate_id),
    CONSTRAINT postpress_thousand_rates_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT postpress_thousand_rates_type_check CHECK (postpress_type IN ('FINISHED_PRODUCT','FINISHING_PROCESS')),
    CONSTRAINT postpress_thousand_rates_units_check CHECK (
        units_from >= 1 AND (units_to IS NULL OR units_to >= units_from)
    ),
    CONSTRAINT postpress_thousand_rates_value_check CHECK (value_per_thousand > 0)
);

CREATE INDEX IF NOT EXISTS idx_postpress_thousand_rates_company_type ON indicolors.postpress_thousand_rates (company_id, postpress_type);
CREATE INDEX IF NOT EXISTS idx_postpress_thousand_rates_group ON indicolors.postpress_thousand_rates (rate_group_id);
CREATE INDEX IF NOT EXISTS idx_postpress_thousand_rates_catalog_item ON indicolors.postpress_thousand_rates (catalog_item_id);

COMMENT ON TABLE indicolors.postpress_thousand_rates IS 'Tarifas por millar de Terminados y Acabados por tramos de tamaños buenos. Varias tarifas activas por ítem (o genéricas) por tipo; una preferida por ítem (o por las genéricas); se valida en el API';
COMMENT ON COLUMN indicolors.postpress_thousand_rates.postpress_thousand_rate_id IS 'Identificador único del tramo';
COMMENT ON COLUMN indicolors.postpress_thousand_rates.rate_group_id IS 'Tarifa (grupo de tramos) a la que pertenece el tramo';
COMMENT ON COLUMN indicolors.postpress_thousand_rates.company_id IS 'Compañía dueña de la tarifa';
COMMENT ON COLUMN indicolors.postpress_thousand_rates.postpress_type IS 'FINISHED_PRODUCT (Terminados) o FINISHING_PROCESS (Acabados)';
COMMENT ON COLUMN indicolors.postpress_thousand_rates.catalog_item_id IS 'finished_products.finished_product_id o finishing_processes.finishing_process_id según postpress_type (FK lógica). NULL = genérica (todos)';
COMMENT ON COLUMN indicolors.postpress_thousand_rates.name IS 'Nombre de la tarifa (igual en todos sus tramos)';
COMMENT ON COLUMN indicolors.postpress_thousand_rates.units_from IS 'Tramo: tamaños buenos desde (inclusive)';
COMMENT ON COLUMN indicolors.postpress_thousand_rates.units_to IS 'Tramo: tamaños buenos hasta (inclusive). NULL = sin límite';
COMMENT ON COLUMN indicolors.postpress_thousand_rates.value_per_thousand IS 'Valor por millar (COP) del tramo; el del primer tramo también es el cobro mínimo (1 millar)';
COMMENT ON COLUMN indicolors.postpress_thousand_rates.preferred IS 'Tarifa preferida de su ítem (o de las genéricas) en su tipo; se usa por defecto en la OP. Una inactiva no puede ser preferida';
COMMENT ON COLUMN indicolors.postpress_thousand_rates.state IS 'True=Activo, False=Inactivo';
COMMENT ON COLUMN indicolors.postpress_thousand_rates.creation_date IS 'Fecha de registro del tramo';
COMMENT ON COLUMN indicolors.postpress_thousand_rates.updated_at IS 'Fecha y hora de la última actualización';

GRANT ALL PRIVILEGES ON TABLE indicolors.postpress_thousand_rates TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.postpress_thousand_rates TO indicolors_app;

-- Tarifa por millar de cada línea de Terminados/Acabados (production_order_postpress_lines se crea en V35).
ALTER TABLE indicolors.production_order_postpress_lines
    DROP CONSTRAINT IF EXISTS production_order_postpress_lines_thousand_rate_fk;
ALTER TABLE indicolors.production_order_postpress_lines
    ADD CONSTRAINT production_order_postpress_lines_thousand_rate_fk
        FOREIGN KEY (thousand_rate_id) REFERENCES indicolors.postpress_thousand_rates (postpress_thousand_rate_id);
