-- Tarifas por millar de Impresión: marca de tarifa preferida (columna «Preferido» del listado).
-- Una tarifa (nombre) preferida por tipo de tinta; aplica a todos sus volteos. Se valida en el API.

ALTER TABLE indicolors.printing_thousand_rates
    ADD COLUMN IF NOT EXISTS preferred BOOLEAN NOT NULL DEFAULT FALSE;

COMMENT ON COLUMN indicolors.printing_thousand_rates.preferred IS 'Tarifa preferida de su tipo de tinta (todos sus volteos); una inactiva no puede ser preferida';
