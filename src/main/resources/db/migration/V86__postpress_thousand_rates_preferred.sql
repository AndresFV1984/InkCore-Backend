-- Tarifas por millar de Terminados y Acabados: varias tarifas activas por ítem y marca de preferida
-- (columna «Preferido» del listado). Una preferida por ítem (o por las genéricas) en cada tipo; se valida en el API.
-- Hasta ahora solo había una tarifa activa por ítem: esa queda como preferida.

ALTER TABLE indicolors.postpress_thousand_rates
    ADD COLUMN IF NOT EXISTS preferred BOOLEAN NOT NULL DEFAULT FALSE;

UPDATE indicolors.postpress_thousand_rates SET preferred = TRUE WHERE state = TRUE;

COMMENT ON COLUMN indicolors.postpress_thousand_rates.preferred IS 'Tarifa preferida de su ítem (o de las genéricas) en su tipo; se usa por defecto en la OP. Una inactiva no puede ser preferida';
