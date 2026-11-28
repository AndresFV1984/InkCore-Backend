CREATE TABLE indicolors.machines (
    machine_id                 CHARACTER VARYING(64)  NOT NULL DEFAULT gen_random_uuid()::text,
    company_id                 CHARACTER VARYING(64)  NOT NULL,
    name                       CHARACTER VARYING(150) NOT NULL,
    machine_type               CHARACTER VARYING(32)  NOT NULL,
    manufacturer               CHARACTER VARYING(150),
    model                      CHARACTER VARYING(150),
    purchase_cost              NUMERIC(14,2)           NOT NULL,
    useful_life_years          NUMERIC(5,2)            NOT NULL,
    annual_maintenance_cost    NUMERIC(14,2)           NOT NULL DEFAULT 0,
    monthly_operator_cost      NUMERIC(14,2)           NOT NULL DEFAULT 0,
    energy_cost_per_hour       NUMERIC(12,2)           NOT NULL DEFAULT 0,
    productive_hours_per_year  NUMERIC(10,2)           NOT NULL,
    cost_per_hour              NUMERIC(12,2) GENERATED ALWAYS AS (
        (
            (purchase_cost / useful_life_years)
            + annual_maintenance_cost
            + (monthly_operator_cost * 12)
        ) / productive_hours_per_year
        + energy_cost_per_hour
    ) STORED,
    setup_minutes              INTEGER                 NOT NULL DEFAULT 0,
    preferred                  BOOLEAN                 NOT NULL DEFAULT FALSE,
    state                      BOOLEAN                 NOT NULL DEFAULT TRUE,
    creation_date              DATE                    NOT NULL DEFAULT CURRENT_DATE,
    updated_at                 TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    -- Geometría CPC (solo subetapa impresion-preajuste)
    ink_zones                  INTEGER,
    usable_width_mm            NUMERIC(10,3),
    -- Límites de hoja de máquinas de impresión (mm, opcionales)
    max_sheet_width_mm         NUMERIC(10,2),
    max_sheet_height_mm        NUMERIC(10,2),
    min_sheet_width_mm         NUMERIC(10,2),
    min_sheet_height_mm        NUMERIC(10,2),
    -- Márgenes no imprimibles de máquinas de impresión (mm, opcionales; NULL = sin configurar)
    gripper_margin_mm          NUMERIC(10,2),
    side_margin_mm             NUMERIC(10,2),
    tail_margin_mm             NUMERIC(10,2),
    CONSTRAINT machines_pkey PRIMARY KEY (machine_id),
    CONSTRAINT machines_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT machines_name_company_unique UNIQUE (company_id, name),
    CONSTRAINT machines_machine_type_check
        CHECK (machine_type IN (
            'preprensa',
            'corte-papel',
            'impresion',
            'impresion-preajuste',
            'terminados',
            'acabados'
        )),
    CONSTRAINT machines_purchase_cost_check CHECK (purchase_cost >= 0),
    CONSTRAINT machines_useful_life_years_check CHECK (useful_life_years > 0),
    CONSTRAINT machines_annual_maintenance_cost_check CHECK (annual_maintenance_cost >= 0),
    CONSTRAINT machines_monthly_operator_cost_check CHECK (monthly_operator_cost >= 0),
    CONSTRAINT machines_energy_cost_per_hour_check CHECK (energy_cost_per_hour >= 0),
    CONSTRAINT machines_productive_hours_per_year_check CHECK (productive_hours_per_year > 0),
    CONSTRAINT machines_setup_minutes_check CHECK (setup_minutes >= 0),
    CONSTRAINT machines_ink_zones_ck CHECK (ink_zones IS NULL OR ink_zones >= 1),
    CONSTRAINT machines_usable_width_mm_ck CHECK (usable_width_mm IS NULL OR usable_width_mm > 0),
    CONSTRAINT machines_cpc_geometry_ck CHECK (
        (machine_type = 'impresion-preajuste' AND ink_zones IS NOT NULL AND usable_width_mm IS NOT NULL)
        OR (machine_type <> 'impresion-preajuste' AND ink_zones IS NULL AND usable_width_mm IS NULL)
    ),
    CONSTRAINT machines_sheet_limits_positive_ck CHECK (
        (max_sheet_width_mm  IS NULL OR max_sheet_width_mm  > 0)
        AND (max_sheet_height_mm IS NULL OR max_sheet_height_mm > 0)
        AND (min_sheet_width_mm  IS NULL OR min_sheet_width_mm  > 0)
        AND (min_sheet_height_mm IS NULL OR min_sheet_height_mm > 0)
    ),
    -- Ancho y alto de cada límite (máximo o mínimo) se ingresan juntos.
    CONSTRAINT machines_sheet_limits_pair_ck CHECK (
        ((max_sheet_width_mm IS NULL) = (max_sheet_height_mm IS NULL))
        AND ((min_sheet_width_mm IS NULL) = (min_sheet_height_mm IS NULL))
    ),
    -- La hoja mínima no puede superar la máxima (lado menor con menor, lado mayor con mayor).
    CONSTRAINT machines_sheet_limits_order_ck CHECK (
        max_sheet_width_mm IS NULL
        OR min_sheet_width_mm IS NULL
        OR (
            LEAST(min_sheet_width_mm, min_sheet_height_mm) <= LEAST(max_sheet_width_mm, max_sheet_height_mm)
            AND GREATEST(min_sheet_width_mm, min_sheet_height_mm) <= GREATEST(max_sheet_width_mm, max_sheet_height_mm)
        )
    ),
    -- Solo las máquinas de impresión (impresion / impresion-preajuste) admiten límites de hoja.
    CONSTRAINT machines_sheet_limits_type_ck CHECK (
        machine_type IN ('impresion', 'impresion-preajuste')
        OR (
            max_sheet_width_mm IS NULL AND max_sheet_height_mm IS NULL
            AND min_sheet_width_mm IS NULL AND min_sheet_height_mm IS NULL
        )
    ),
    CONSTRAINT machines_print_margins_non_negative_ck CHECK (
        (gripper_margin_mm IS NULL OR gripper_margin_mm >= 0)
        AND (side_margin_mm IS NULL OR side_margin_mm >= 0)
        AND (tail_margin_mm IS NULL OR tail_margin_mm >= 0)
    )
);

CREATE INDEX idx_machines_company_id ON indicolors.machines (company_id);
CREATE INDEX idx_machines_machine_type ON indicolors.machines (machine_type);
CREATE INDEX idx_machines_state ON indicolors.machines (state);
CREATE INDEX idx_machines_company_state ON indicolors.machines (company_id, state);
CREATE INDEX idx_machines_company_type_state ON indicolors.machines (company_id, machine_type, state);
-- Una sola preferida por compañía y grupo: impresion e impresion-preajuste (CPC) cuentan como el mismo tipo.
CREATE UNIQUE INDEX idx_machines_preferred_unique
    ON indicolors.machines (company_id, (CASE WHEN machine_type IN ('impresion', 'impresion-preajuste') THEN 'impresion' ELSE machine_type END))
    WHERE preferred = TRUE;

COMMENT ON TABLE indicolors.machines IS 'Catálogo de máquinas por compañía, con costo/hora calculado (depreciación + mantenimiento + operario + energía, sobre horas productivas reales), usado para costear cada fase de una Orden de Producción';
COMMENT ON COLUMN indicolors.machines.machine_id IS 'Identificador único de la máquina';
COMMENT ON COLUMN indicolors.machines.company_id IS 'Identificador de la empresa dueña de la máquina';
COMMENT ON COLUMN indicolors.machines.name IS 'Nombre/identificador de la máquina (ej. Offset Heidelberg 4 colores)';
COMMENT ON COLUMN indicolors.machines.machine_type IS 'Tipo: preprensa|corte-papel|impresion|impresion-preajuste (subetapa CPC)|terminados|acabados. Solo los 5 primeros alimentan machine_usage de OP.';
COMMENT ON COLUMN indicolors.machines.manufacturer IS 'Fabricante de la máquina (opcional)';
COMMENT ON COLUMN indicolors.machines.model IS 'Modelo de la máquina (opcional)';
COMMENT ON COLUMN indicolors.machines.purchase_cost IS 'Costo de adquisición de la máquina';
COMMENT ON COLUMN indicolors.machines.useful_life_years IS 'Vida útil estimada en años, usada para el componente de depreciación anual';
COMMENT ON COLUMN indicolors.machines.annual_maintenance_cost IS 'Costo de mantenimiento estimado al año';
COMMENT ON COLUMN indicolors.machines.monthly_operator_cost IS 'Costo mensual del operario dedicado a esta máquina; puede ser 0 si el operario ya se costea en otro rubro';
COMMENT ON COLUMN indicolors.machines.energy_cost_per_hour IS 'Costo de energía/consumo eléctrico por hora de operación';
COMMENT ON COLUMN indicolors.machines.productive_hours_per_year IS 'Horas REALES de producción al año (descontando mantenimiento, montajes y tiempos muertos); NO son horas de calendario laboral. Usar este dato mal es el error más común del sector y subestima el costo real';
COMMENT ON COLUMN indicolors.machines.cost_per_hour IS 'Costo/hora calculado automáticamente: ((costo de compra / vida útil) + mantenimiento anual + (costo mensual operario * 12)) / horas productivas al año + energía por hora';
COMMENT ON COLUMN indicolors.machines.setup_minutes IS 'Minutos de arranque/calibración por defecto al cotizar la máquina en una OP';
COMMENT ON COLUMN indicolors.machines.preferred IS 'True=máquina preferida de la fase (solo una por company_id y tipo; impresion e impresion-preajuste comparten la misma preferida); se precarga al crear OP';
COMMENT ON COLUMN indicolors.machines.state IS 'True=Activa, False=Inactiva';
COMMENT ON COLUMN indicolors.machines.creation_date IS 'Fecha de registro de la máquina en el sistema';
COMMENT ON COLUMN indicolors.machines.updated_at IS 'Fecha y hora de la última actualización del registro';
COMMENT ON COLUMN indicolors.machines.ink_zones IS 'Zonas de tintero CPC. Obligatorio si machine_type=impresion-preajuste (p. ej. GTO VP 52 = 16).';
COMMENT ON COLUMN indicolors.machines.usable_width_mm IS 'Ancho útil de impresión en mm para CPC. Obligatorio si machine_type=impresion-preajuste (GTO VP 52 = 520).';
COMMENT ON COLUMN indicolors.machines.max_sheet_width_mm  IS 'Hoja máxima: ancho (mm). Solo máquinas de impresión; opcional, va junto con max_sheet_height_mm.';
COMMENT ON COLUMN indicolors.machines.max_sheet_height_mm IS 'Hoja máxima: alto (mm). Solo máquinas de impresión; opcional, va junto con max_sheet_width_mm.';
COMMENT ON COLUMN indicolors.machines.min_sheet_width_mm  IS 'Hoja mínima: ancho (mm). Solo máquinas de impresión; opcional, va junto con min_sheet_height_mm.';
COMMENT ON COLUMN indicolors.machines.min_sheet_height_mm IS 'Hoja mínima: alto (mm). Solo máquinas de impresión; opcional, va junto con min_sheet_width_mm.';
COMMENT ON COLUMN indicolors.machines.gripper_margin_mm IS 'Pinza (mm): franja de un borde largo por donde la máquina toma el papel; allí no se imprime. Solo máquinas de impresión; NULL = sin configurar.';
COMMENT ON COLUMN indicolors.machines.side_margin_mm IS 'Margen lateral (mm): franja sin imprimir a cada lado. Solo máquinas de impresión; NULL = sin configurar.';
COMMENT ON COLUMN indicolors.machines.tail_margin_mm IS 'Margen de cola (mm): franja sin imprimir en el borde opuesto a la pinza. Solo máquinas de impresión; NULL = sin configurar.';

-- Máquina de impresión de cada registro de planchas (production_order_plates se crea en V30, antes que machines).
-- Sin ON DELETE: una máquina referenciada no se borra.
ALTER TABLE indicolors.production_order_plates
    ADD CONSTRAINT production_order_plates_print_machine_fk
        FOREIGN KEY (print_machine_id) REFERENCES indicolors.machines (machine_id);

GRANT ALL PRIVILEGES ON TABLE indicolors.machines TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.machines TO indicolors_app;

-- Datos semilla demo (company-seed-001), una máquina preferida por fase + CPC GTO VP 52.
-- cost_per_hour lo calcula la columna generada. La offset de impresión usa el id de Swagger.
INSERT INTO indicolors.machines (
    machine_id,
    company_id,
    name,
    machine_type,
    manufacturer,
    model,
    purchase_cost,
    useful_life_years,
    annual_maintenance_cost,
    monthly_operator_cost,
    energy_cost_per_hour,
    productive_hours_per_year,
    setup_minutes,
    preferred,
    state,
    creation_date,
    ink_zones,
    usable_width_mm
) VALUES
    (
        'machine-seed-preprensa-001',
        'company-seed-001',
        'CTP Kodak Trendsetter',
        'preprensa',
        'Kodak',
        'Trendsetter 800',
        160000000.00,
        10.00,
        4000000.00,
        2000000.00,
        5000.00,
        1600.00,
        20,
        TRUE,
        TRUE,
        CURRENT_DATE,
        NULL,
        NULL
    ),
    (
        'machine-seed-corte-001',
        'company-seed-001',
        'Guillotina Polar 115',
        'corte-papel',
        'Polar',
        '115',
        80000000.00,
        10.00,
        2000000.00,
        1800000.00,
        2500.00,
        1600.00,
        10,
        TRUE,
        TRUE,
        CURRENT_DATE,
        NULL,
        NULL
    ),
    (
        '814ad646-c4fe-42fa-9f13-4a44823e6bee',
        'company-seed-001',
        'Offset Heidelberg 4 colores',
        'impresion',
        'Heidelberg',
        'SM 74',
        250000000.00,
        10.00,
        8000000.00,
        2500000.00,
        15000.00,
        1600.00,
        15,
        TRUE,
        TRUE,
        CURRENT_DATE,
        NULL,
        NULL
    ),
    (
        'machine-seed-impresion-preajuste-001',
        'company-seed-001',
        'Heidelberg GTO VP 52 (36 × 52 cm)',
        'impresion-preajuste',
        'Heidelberg',
        'GTO VP 52',
        45000000.00,
        10.00,
        1200000.00,
        0.00,
        2000.00,
        1600.00,
        10,
        FALSE,
        TRUE,
        CURRENT_DATE,
        16,
        520
    ),
    (
        'machine-seed-terminados-001',
        'company-seed-001',
        'Plegadora Stahlfolder',
        'terminados',
        'Heidelberg',
        'Stahlfolder Ti 52',
        90000000.00,
        10.00,
        2400000.00,
        1600000.00,
        3000.00,
        1600.00,
        5,
        TRUE,
        TRUE,
        CURRENT_DATE,
        NULL,
        NULL
    ),
    (
        'machine-seed-acabados-001',
        'company-seed-001',
        'Laminadora Autobond',
        'acabados',
        'Autobond',
        'Mini 74',
        70000000.00,
        10.00,
        1800000.00,
        1500000.00,
        4000.00,
        1600.00,
        5,
        TRUE,
        TRUE,
        CURRENT_DATE,
        NULL,
        NULL
    )
ON CONFLICT (machine_id) DO NOTHING;
