-- Tercerización por plancha (preprensa/corte/impresión) o plancha × ítem (terminados/acabados).
-- Varios ítems pueden compartir el mismo proveedor con costo/markup independientes.
-- En preprensa/corte/impresión: una fila por plancha (catalog_item_id = '__plate__').
-- El agregado por etapa sigue en production_order_outsourced_stages.

CREATE TABLE indicolors.production_order_outsourced_item_usages (
    production_order_outsourced_item_usage_id CHARACTER VARYING(64)       NOT NULL DEFAULT gen_random_uuid()::text,
    company_id                                CHARACTER VARYING(64)       NOT NULL,
    production_order_id                       CHARACTER VARYING(64)       NOT NULL,
    phase                                     CHARACTER VARYING(20)       NOT NULL,
    plate_id                                  CHARACTER VARYING(64)       NOT NULL,
    catalog_item_id                           CHARACTER VARYING(64)       NOT NULL,
    catalog_item_name_snapshot                CHARACTER VARYING(150),
    supplier_id                               CHARACTER VARYING(64)       NOT NULL,
    supplier_name                             CHARACTER VARYING(200),
    vendor_cost                               NUMERIC(14,2)               NOT NULL DEFAULT 0,
    markup_percent                            NUMERIC(8,2)                NOT NULL DEFAULT 0,
    sell_price                                NUMERIC(14,2)               NOT NULL DEFAULT 0,
    created_at                                TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    updated_at                                TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),

    CONSTRAINT production_order_outsourced_item_usages_pkey
        PRIMARY KEY (production_order_outsourced_item_usage_id),
    CONSTRAINT production_order_outsourced_item_usages_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT production_order_outsourced_item_usages_order_fk
        FOREIGN KEY (production_order_id) REFERENCES indicolors.production_orders (production_order_id) ON DELETE CASCADE,
    CONSTRAINT production_order_outsourced_item_usages_phase_check
        CHECK (phase IN ('preprensa', 'corte-papel', 'impresion', 'terminados', 'acabados')),
    CONSTRAINT production_order_outsourced_item_usages_vendor_cost_check CHECK (vendor_cost >= 0),
    CONSTRAINT production_order_outsourced_item_usages_markup_check CHECK (markup_percent >= 0),
    CONSTRAINT production_order_outsourced_item_usages_sell_price_check CHECK (sell_price >= 0)
);

CREATE UNIQUE INDEX uq_production_order_outsourced_item_usage_slot
    ON indicolors.production_order_outsourced_item_usages (production_order_id, phase, plate_id, catalog_item_id);

CREATE INDEX idx_production_order_outsourced_item_usages_company_id
    ON indicolors.production_order_outsourced_item_usages (company_id);
CREATE INDEX idx_production_order_outsourced_item_usages_order_id
    ON indicolors.production_order_outsourced_item_usages (production_order_id);
CREATE INDEX idx_production_order_outsourced_item_usages_phase
    ON indicolors.production_order_outsourced_item_usages (production_order_id, phase);
CREATE INDEX idx_production_order_outsourced_item_usages_plate
    ON indicolors.production_order_outsourced_item_usages (production_order_id, phase, plate_id);

COMMENT ON TABLE indicolors.production_order_outsourced_item_usages IS
    'Tercerización cotizada por plancha (preprensa/corte/impresión) o plancha×ítem (terminados/acabados). El cobro agregado vive en production_order_outsourced_stages.';
COMMENT ON COLUMN indicolors.production_order_outsourced_item_usages.phase IS
    'preprensa|corte-papel|impresion|terminados|acabados (mismo dominio que machine_usage.phase)';
COMMENT ON COLUMN indicolors.production_order_outsourced_item_usages.plate_id IS
    'Plancha / corteRowKey (también en preprensa, corte e impresión)';
COMMENT ON COLUMN indicolors.production_order_outsourced_item_usages.catalog_item_id IS
    'Id de catálogo del terminado/acabado, o ''__plate__'' cuando el slot es solo por plancha';
COMMENT ON COLUMN indicolors.production_order_outsourced_item_usages.catalog_item_name_snapshot IS
    'Etiqueta UI del ítem al cotizar (plancha · nombre)';
COMMENT ON COLUMN indicolors.production_order_outsourced_item_usages.supplier_id IS
    'Id del proveedor en directorio';
COMMENT ON COLUMN indicolors.production_order_outsourced_item_usages.vendor_cost IS
    'Costo pactado con el proveedor para este ítem (COP)';
COMMENT ON COLUMN indicolors.production_order_outsourced_item_usages.markup_percent IS
    'Markup % sobre vendor_cost';
COMMENT ON COLUMN indicolors.production_order_outsourced_item_usages.sell_price IS
    'Cobro al cliente del ítem = vendor_cost × (1 + markup_percent/100)';

GRANT ALL PRIVILEGES ON TABLE indicolors.production_order_outsourced_item_usages TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.production_order_outsourced_item_usages TO indicolors_app;
