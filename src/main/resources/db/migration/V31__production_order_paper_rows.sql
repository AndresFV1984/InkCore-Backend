-- Tabla production_order_paper_rows (módulo production-orders).
-- DDL completo: todas las columnas en el CREATE (sin migraciones ADD COLUMN).

CREATE TABLE indicolors.production_order_paper_rows (
    production_order_paper_row_id CHARACTER VARYING(64)       NOT NULL DEFAULT gen_random_uuid()::text,
    company_id                    CHARACTER VARYING(64)       NOT NULL,
    production_order_id           CHARACTER VARYING(64)       NOT NULL,
    plate_id                      CHARACTER VARYING(64)       NOT NULL,
    parent_row_id                 CHARACTER VARYING(64),

    cut_row_key                   CHARACTER VARYING(50)       NOT NULL,
    is_missing_supply             BOOLEAN                     NOT NULL DEFAULT FALSE,
    missing_sheets_quantity       INTEGER,

    client_supplies_paper         BOOLEAN                     NOT NULL,

    paper_id                      CHARACTER VARYING(64),
    supplier_id                   CHARACTER VARYING(64),
    paper_name                    CHARACTER VARYING(80),
    paper_size                    CHARACTER VARYING(30),
    sheet_value                   NUMERIC(12,2),
    package_unit                  INTEGER,
    is_coated                     BOOLEAN,
    freight_per_sheet_snapshot    NUMERIC(12,2),
    price_date_snapshot           DATE,
    price_rule                    CHARACTER VARYING(20),
    pieces_per_sheet_snapshot     INTEGER,
    net_sheets                    NUMERIC(12,2),
    waste_sheets                  NUMERIC(12,2),
    total_sheets                  NUMERIC(12,2),
    cost_per_piece                NUMERIC(12,2),
    is_coated_snapshot            BOOLEAN,

    cut_layout_id                 CHARACTER VARYING(64),
    cut_layout_name               CHARACTER VARYING(80),
    cut_layout_size               CHARACTER VARYING(30),
    pieces_per_sheet              SMALLINT,
    cut_value                     NUMERIC(12,2),
    -- Cálculo automático de tamaños por pliego + tarifa de corte
    layout_mode                   CHARACTER VARYING(10)       NOT NULL DEFAULT 'MANUAL',
    cut_rate_id                   CHARACTER VARYING(64),
    trim_mm_snapshot              NUMERIC(6,2),
    -- Registro de Corte: datos con los que se cobró el corte por tramos (modo AUTO)
    cut_paper_type_id             CHARACTER VARYING(64),
    cut_breakdown                 JSONB,

    is_paper_cut                  BOOLEAN,
    delivered_sheets_by_client    INTEGER,
    manual_good_sizes             INTEGER,
    manual_surplus                INTEGER,

    calculated_sheets_count       INTEGER,
    total_paper_value             NUMERIC(12,2),
    total_cut_value               NUMERIC(12,2),
    planned_waste_percentage      NUMERIC(5,2)                NOT NULL DEFAULT 0,

    paper_remnant_id              CHARACTER VARYING(64),
    remnant_quantity_used         NUMERIC(12,2),
    -- Dual pricing: cobro lista (sheet_value / total_paper_value) vs costo planta del origen.
    plant_sheet_cost              NUMERIC(12,2),
    total_plant_paper_value       NUMERIC(12,2),

    created_at                    TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    updated_at                    TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),

    CONSTRAINT production_order_paper_rows_pkey PRIMARY KEY (production_order_paper_row_id),
    CONSTRAINT production_order_paper_rows_company_fk FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT production_order_paper_rows_order_fk FOREIGN KEY (production_order_id) REFERENCES indicolors.production_orders (production_order_id) ON DELETE CASCADE,
    CONSTRAINT production_order_paper_rows_plate_fk FOREIGN KEY (plate_id) REFERENCES indicolors.production_order_plates (production_order_plate_id),
    CONSTRAINT production_order_paper_rows_parent_row_fk FOREIGN KEY (parent_row_id) REFERENCES indicolors.production_order_paper_rows (production_order_paper_row_id),
    CONSTRAINT production_order_paper_rows_paper_fk FOREIGN KEY (paper_id) REFERENCES indicolors.papers (paper_id),
    CONSTRAINT production_order_paper_rows_supplier_fk FOREIGN KEY (supplier_id) REFERENCES indicolors.suppliers (supplier_id) ON DELETE SET NULL,
    CONSTRAINT production_order_paper_rows_cut_layout_fk FOREIGN KEY (cut_layout_id) REFERENCES indicolors.cut_layouts (cut_layout_id),
    CONSTRAINT production_order_paper_rows_planned_waste_percentage_check
        CHECK (planned_waste_percentage >= 0 AND planned_waste_percentage <= 100),
    CONSTRAINT production_order_paper_rows_price_rule_check
        CHECK (price_rule IS NULL OR price_rule IN ('PREFERRED', 'REPLACEMENT', 'BEST_COST')),
    CONSTRAINT production_order_paper_rows_remnant_qty_check
        CHECK (remnant_quantity_used IS NULL OR remnant_quantity_used >= 0),
    CONSTRAINT production_order_paper_rows_plant_sheet_cost_check
        CHECK (plant_sheet_cost IS NULL OR plant_sheet_cost >= 0),
    CONSTRAINT production_order_paper_rows_total_plant_paper_value_check
        CHECK (total_plant_paper_value IS NULL OR total_plant_paper_value >= 0),
    CONSTRAINT production_order_paper_rows_layout_mode_check
        CHECK (layout_mode IN ('MANUAL', 'AUTO')),
    CONSTRAINT production_order_paper_rows_trim_mm_snapshot_check
        CHECK (trim_mm_snapshot IS NULL OR trim_mm_snapshot >= 0)
);

CREATE INDEX idx_production_order_paper_rows_company_id ON indicolors.production_order_paper_rows (company_id);
CREATE INDEX idx_production_order_paper_rows_order_id ON indicolors.production_order_paper_rows (production_order_id);
CREATE INDEX idx_production_order_paper_rows_plate_id ON indicolors.production_order_paper_rows (plate_id);
CREATE INDEX idx_production_order_paper_rows_parent_row_id ON indicolors.production_order_paper_rows (parent_row_id);
CREATE INDEX idx_production_order_paper_rows_cut_row_key ON indicolors.production_order_paper_rows (cut_row_key);
CREATE INDEX idx_production_order_paper_rows_paper_id ON indicolors.production_order_paper_rows (paper_id);
CREATE INDEX idx_production_order_paper_rows_supplier_id ON indicolors.production_order_paper_rows (supplier_id);
CREATE INDEX idx_production_order_paper_rows_cut_layout_id ON indicolors.production_order_paper_rows (cut_layout_id);
CREATE INDEX idx_production_order_paper_rows_paper_remnant_id ON indicolors.production_order_paper_rows (paper_remnant_id);
CREATE INDEX idx_production_order_paper_rows_cut_rate_id ON indicolors.production_order_paper_rows (cut_rate_id);

COMMENT ON TABLE indicolors.production_order_paper_rows IS 'Corte de papel por plancha, 0..N filas (incluye filas de faltante cubierto por litografía)';
COMMENT ON COLUMN indicolors.production_order_paper_rows.paper_id IS 'Papel seleccionado del catálogo (FK a papers)';
COMMENT ON COLUMN indicolors.production_order_paper_rows.supplier_id IS 'Proveedor del precio usado para valor hoja en este corte';
COMMENT ON COLUMN indicolors.production_order_paper_rows.paper_name IS 'Snapshot del nombre del papel al momento de guardar';
COMMENT ON COLUMN indicolors.production_order_paper_rows.paper_size IS 'Snapshot del formato del papel al momento de guardar';
COMMENT ON COLUMN indicolors.production_order_paper_rows.layout_mode IS 'MANUAL = despiece del catálogo; AUTO = tamaños por pliego calculados desde el papel y el tamaño hoja de Preprensa';
COMMENT ON COLUMN indicolors.production_order_paper_rows.cut_rate_id IS 'Tarifa de corte aplicada en modo AUTO (FK cut_rates, se agrega en la migración de cut_rates); cut_value guarda el valor congelado';
COMMENT ON COLUMN indicolors.production_order_paper_rows.trim_mm_snapshot IS 'Refile por borde (mm) usado al calcular en modo AUTO (company_settings.cut_trim_mm al guardar)';
COMMENT ON COLUMN indicolors.production_order_paper_rows.cut_paper_type_id IS 'Tipo de papel usado para elegir la tarifa de corte (snapshot; NULL = Todos los tipos)';
COMMENT ON COLUMN indicolors.production_order_paper_rows.cut_breakdown IS 'Desglose del cobro de corte por tramos (tarifa, empaques, valor por empaque, subtotal, advertencias)';
COMMENT ON COLUMN indicolors.production_order_paper_rows.planned_waste_percentage IS 'Merma de corte aplicada (company_waste_settings u override de OP; no del waste sugerido del papel-despiece)';
COMMENT ON COLUMN indicolors.production_order_paper_rows.paper_remnant_id IS 'Remanente usado como origen del corte (opcional; FK paper_remnants)';
COMMENT ON COLUMN indicolors.production_order_paper_rows.remnant_quantity_used IS 'Unidades descontadas de quantity_available del remanente al guardar el corte';
COMMENT ON COLUMN indicolors.production_order_paper_rows.plant_sheet_cost IS 'Costo planta por hoja. Con remanente: unit_cost congelado. Sin remanente: igual a sheet_value';
COMMENT ON COLUMN indicolors.production_order_paper_rows.total_plant_paper_value IS 'Total costo planta de papel (hojas × plant_sheet_cost); distinto del cobro total_paper_value';
COMMENT ON COLUMN indicolors.production_order_paper_rows.created_at IS 'Fecha y hora de creación del registro';
COMMENT ON COLUMN indicolors.production_order_paper_rows.updated_at IS 'Fecha y hora de la última actualización del registro';

GRANT ALL PRIVILEGES ON TABLE indicolors.production_order_paper_rows TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.production_order_paper_rows TO indicolors_app;
