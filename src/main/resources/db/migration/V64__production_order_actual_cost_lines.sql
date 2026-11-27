-- Costos reales de insumos/material por etapa tras la aprobación.

CREATE TABLE IF NOT EXISTS indicolors.production_order_actual_cost_lines (
    production_order_actual_cost_line_id   CHARACTER VARYING(64) NOT NULL DEFAULT gen_random_uuid()::text,
    company_id                             CHARACTER VARYING(64) NOT NULL,
    production_order_id                    CHARACTER VARYING(64) NOT NULL,
    phase                                  CHARACTER VARYING(30) NOT NULL,
    baseline_line_id                       CHARACTER VARYING(64),
    supply_name                            CHARACTER VARYING(200) NOT NULL,
    quantity                               NUMERIC(14,4)         NOT NULL DEFAULT 0,
    unit_cost                              NUMERIC(14,4)         NOT NULL DEFAULT 0,
    total_cost                             NUMERIC(14,2) GENERATED ALWAYS AS (ROUND(quantity * unit_cost, 2)) STORED,
    supplier_id                            CHARACTER VARYING(64),
    supplier_name                          CHARACTER VARYING(200),
    cost_date                              DATE                  NOT NULL DEFAULT CURRENT_DATE,
    notes                                  CHARACTER VARYING(1000),
    created_by                             CHARACTER VARYING(64),
    created_at                             TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    updated_at                             TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    CONSTRAINT production_order_actual_cost_lines_pkey PRIMARY KEY (production_order_actual_cost_line_id),
    CONSTRAINT production_order_actual_cost_lines_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT production_order_actual_cost_lines_order_fk
        FOREIGN KEY (production_order_id) REFERENCES indicolors.production_orders (production_order_id) ON DELETE CASCADE,
    CONSTRAINT production_order_actual_cost_lines_baseline_fk
        FOREIGN KEY (baseline_line_id) REFERENCES indicolors.production_order_cost_baseline_lines (production_order_cost_baseline_line_id)
        ON DELETE SET NULL,
    CONSTRAINT production_order_actual_cost_lines_phase_check CHECK (
        phase IN ('preprensa', 'corte-papel', 'impresion', 'terminados', 'acabados')
    ),
    CONSTRAINT production_order_actual_cost_lines_qty_check CHECK (quantity >= 0),
    CONSTRAINT production_order_actual_cost_lines_unit_check CHECK (unit_cost >= 0)
);

CREATE INDEX IF NOT EXISTS idx_po_actual_cost_order
    ON indicolors.production_order_actual_cost_lines (production_order_id);
CREATE INDEX IF NOT EXISTS idx_po_actual_cost_company_order
    ON indicolors.production_order_actual_cost_lines (company_id, production_order_id);
CREATE INDEX IF NOT EXISTS idx_po_actual_cost_phase
    ON indicolors.production_order_actual_cost_lines (production_order_id, phase);

COMMENT ON TABLE indicolors.production_order_actual_cost_lines IS
    'Costos reales de insumos/material por etapa tras la aprobación. La ganancia/sobrecosto permanece en la etapa; no altera quoted_price.';

GRANT ALL PRIVILEGES ON TABLE indicolors.production_order_actual_cost_lines TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.production_order_actual_cost_lines TO indicolors_app;

CREATE OR REPLACE FUNCTION indicolors.fn_trg_recalc_cost_summary_from_actual_cost_lines()
RETURNS TRIGGER AS $$
DECLARE
    v_order_id CHARACTER VARYING(64);
    v_company_id CHARACTER VARYING(64);
BEGIN
    IF TG_OP = 'DELETE' THEN
        v_order_id := OLD.production_order_id;
        v_company_id := OLD.company_id;
    ELSE
        v_order_id := NEW.production_order_id;
        v_company_id := NEW.company_id;
    END IF;
    PERFORM indicolors.fn_recalc_production_order_cost_summary(v_order_id, v_company_id);
    RETURN NULL;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_actual_cost_lines_recalc_cost_summary
    ON indicolors.production_order_actual_cost_lines;
CREATE TRIGGER trg_actual_cost_lines_recalc_cost_summary
    AFTER INSERT OR UPDATE OR DELETE ON indicolors.production_order_actual_cost_lines
    FOR EACH ROW
    EXECUTE FUNCTION indicolors.fn_trg_recalc_cost_summary_from_actual_cost_lines();
