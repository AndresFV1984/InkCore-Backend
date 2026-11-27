-- Snapshot de costos estimados por etapa al aprobar la cotización (baseline de comparación).

CREATE TABLE IF NOT EXISTS indicolors.production_order_cost_baseline_lines (
    production_order_cost_baseline_line_id CHARACTER VARYING(64) NOT NULL DEFAULT gen_random_uuid()::text,
    company_id                             CHARACTER VARYING(64) NOT NULL,
    production_order_id                    CHARACTER VARYING(64) NOT NULL,
    phase                                  CHARACTER VARYING(30) NOT NULL,
    line_kind                              CHARACTER VARYING(30) NOT NULL,
    source_ref_id                          CHARACTER VARYING(64),
    supply_name                            CHARACTER VARYING(200) NOT NULL,
    quantity                               NUMERIC(14,4)         NOT NULL DEFAULT 0,
    unit_cost                              NUMERIC(14,4)         NOT NULL DEFAULT 0,
    total_cost                             NUMERIC(14,2)         NOT NULL DEFAULT 0,
    frozen_at                              TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    CONSTRAINT production_order_cost_baseline_lines_pkey PRIMARY KEY (production_order_cost_baseline_line_id),
    CONSTRAINT production_order_cost_baseline_lines_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT production_order_cost_baseline_lines_order_fk
        FOREIGN KEY (production_order_id) REFERENCES indicolors.production_orders (production_order_id) ON DELETE CASCADE,
    CONSTRAINT production_order_cost_baseline_lines_phase_check CHECK (
        phase IN ('preprensa', 'corte-papel', 'impresion', 'terminados', 'acabados')
    ),
    CONSTRAINT production_order_cost_baseline_lines_qty_check CHECK (quantity >= 0),
    CONSTRAINT production_order_cost_baseline_lines_unit_check CHECK (unit_cost >= 0),
    CONSTRAINT production_order_cost_baseline_lines_total_check CHECK (total_cost >= 0)
);

CREATE INDEX IF NOT EXISTS idx_po_cost_baseline_order
    ON indicolors.production_order_cost_baseline_lines (production_order_id);
CREATE INDEX IF NOT EXISTS idx_po_cost_baseline_company_order
    ON indicolors.production_order_cost_baseline_lines (company_id, production_order_id);

COMMENT ON TABLE indicolors.production_order_cost_baseline_lines IS
    'Snapshot de costos estimados por etapa al aprobar la cotización (baseline de comparación). No se reescribe con cambios posteriores de planta.';
COMMENT ON COLUMN indicolors.production_order_cost_baseline_lines.line_kind IS
    'Clasificador escrito solo por el backend (PAPER, CUT, PLATE, DESIGN, NEW_PLATE, ASSEMBLY, INK, POSTPRESS, MACHINE, WASTE, OTHER, …). Sin CHECK para no bloquear nuevos tipos.';

GRANT ALL PRIVILEGES ON TABLE indicolors.production_order_cost_baseline_lines TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.production_order_cost_baseline_lines TO indicolors_app;
