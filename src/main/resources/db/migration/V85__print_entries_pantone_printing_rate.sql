-- Impresión: la plancha puede llevar tintas básicas y Pantone; se cobra una tarifa por millar por cada tipo.
-- printing_thousand_rate_id guarda la de Color básico y pantone_printing_thousand_rate_id la de Pantone.

ALTER TABLE indicolors.production_order_print_entries
    ADD COLUMN IF NOT EXISTS pantone_printing_thousand_rate_id CHARACTER VARYING(64);

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'production_order_print_entries_pantone_printing_rate_fk'
    ) THEN
        ALTER TABLE indicolors.production_order_print_entries
            ADD CONSTRAINT production_order_print_entries_pantone_printing_rate_fk
                FOREIGN KEY (pantone_printing_thousand_rate_id)
                    REFERENCES indicolors.printing_thousand_rates (printing_thousand_rate_id);
    END IF;
END $$;

CREATE INDEX IF NOT EXISTS idx_print_entries_pantone_printing_rate
    ON indicolors.production_order_print_entries (pantone_printing_thousand_rate_id);

COMMENT ON COLUMN indicolors.production_order_print_entries.pantone_printing_thousand_rate_id IS 'Primer tramo de la tarifa por millar de Impresión usada para Pantone (printing_thousand_rate_id es la de Color básico)';
