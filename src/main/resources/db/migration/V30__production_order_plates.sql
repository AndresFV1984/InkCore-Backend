-- Tabla production_order_plates (módulo production-orders).

CREATE TABLE IF NOT EXISTS indicolors.production_order_plates (
    production_order_plate_id CHARACTER VARYING(64)       NOT NULL DEFAULT gen_random_uuid()::text,
    company_id                CHARACTER VARYING(64)       NOT NULL,
    production_order_id       CHARACTER VARYING(64)       NOT NULL,

    colors                    CHARACTER VARYING(20)       NOT NULL,
    plate_type_id             CHARACTER VARYING(64),
    plate_name                CHARACTER VARYING(80),
    plate_size                CHARACTER VARYING(30),
    plate_price               NUMERIC(12,2),

    sheet_width_cm            NUMERIC(10,2),
    sheet_height_cm           NUMERIC(10,2),
    print_machine_id          CHARACTER VARYING(64),

    quantity                  INTEGER                     NOT NULL,
    cavities                  SMALLINT,
    good_sizes                INTEGER,
    surplus                   INTEGER,
    plates_count              SMALLINT,
    total_value               NUMERIC(12,2),

    detail                    CHARACTER VARYING(100),
    observation               TEXT,
    manual_entry              BOOLEAN                     NOT NULL DEFAULT FALSE,
    plate_supply              CHARACTER VARYING(20),

    plate_replacement         BOOLEAN                     NOT NULL DEFAULT FALSE,
    replacement_quantity      INTEGER,

    -- Asistente de montaje (solo se llenan al aplicar una sugerencia)
    mount_width_mm            NUMERIC(10,2),
    mount_height_mm           NUMERIC(10,2),
    bleed_mm                  NUMERIC(10,2),
    piece_gap_mm              NUMERIC(10,2),
    mount_paper_type_id       CHARACTER VARYING(64),
    mount_paper_grammage      NUMERIC(10,2),
    mount_coated_filter       CHARACTER VARYING(8),
    suggested_paper_id        CHARACTER VARYING(64),

    created_at                TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    updated_at                TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),

    CONSTRAINT production_order_plates_pkey PRIMARY KEY (production_order_plate_id),
    CONSTRAINT production_order_plates_company_fk FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT production_order_plates_order_fk FOREIGN KEY (production_order_id) REFERENCES indicolors.production_orders (production_order_id) ON DELETE CASCADE,
    CONSTRAINT production_order_plates_plate_type_fk FOREIGN KEY (plate_type_id) REFERENCES indicolors.plate_types (plate_type_id),
    CONSTRAINT production_order_plates_quantity_check CHECK (quantity > 0),
    CONSTRAINT production_order_plates_sheet_width_cm_check CHECK (sheet_width_cm IS NULL OR sheet_width_cm > 0),
    CONSTRAINT production_order_plates_sheet_height_cm_check CHECK (sheet_height_cm IS NULL OR sheet_height_cm > 0),
    CONSTRAINT fk_production_order_plates_suggested_paper FOREIGN KEY (suggested_paper_id) REFERENCES indicolors.papers (paper_id),
    CONSTRAINT production_order_plates_mounting_check CHECK (
        ((mount_width_mm IS NULL) = (mount_height_mm IS NULL))
        AND (mount_width_mm IS NULL OR mount_width_mm > 0)
        AND (mount_height_mm IS NULL OR mount_height_mm > 0)
        AND (bleed_mm IS NULL OR bleed_mm >= 0)
        AND (piece_gap_mm IS NULL OR piece_gap_mm >= 0)
        AND (mount_paper_grammage IS NULL OR mount_paper_grammage > 0)
        AND (mount_coated_filter IS NULL OR mount_coated_filter IN ('ALL', 'YES', 'NO'))
    )
);

CREATE INDEX IF NOT EXISTS idx_production_order_plates_company_id ON indicolors.production_order_plates (company_id);
CREATE INDEX IF NOT EXISTS idx_production_order_plates_order_id ON indicolors.production_order_plates (production_order_id);
CREATE INDEX IF NOT EXISTS idx_production_order_plates_plate_type_id ON indicolors.production_order_plates (plate_type_id);
CREATE INDEX IF NOT EXISTS idx_production_order_plates_print_machine_id ON indicolors.production_order_plates (print_machine_id);

COMMENT ON TABLE indicolors.production_order_plates IS 'Planchas configuradas en Preprensa, 0..N por Orden de Producción';

COMMENT ON COLUMN indicolors.production_order_plates.production_order_plate_id IS 'Identificador único de la plancha';
COMMENT ON COLUMN indicolors.production_order_plates.company_id IS 'Identificador de la empresa dueña del registro';
COMMENT ON COLUMN indicolors.production_order_plates.production_order_id IS 'Identificador de la Orden de Producción a la que pertenece la plancha';
COMMENT ON COLUMN indicolors.production_order_plates.colors IS 'Cantidad/categoría de colores de la plancha (ej. 1 COLOR, 4 COLORES)';
COMMENT ON COLUMN indicolors.production_order_plates.plate_type_id IS 'Identificador del tipo de plancha seleccionado (FK a plate_types)';
COMMENT ON COLUMN indicolors.production_order_plates.plate_name IS 'Snapshot del nombre del tipo de plancha al momento de guardar';
COMMENT ON COLUMN indicolors.production_order_plates.plate_size IS 'Snapshot de la medida del tipo de plancha al momento de guardar';
COMMENT ON COLUMN indicolors.production_order_plates.plate_price IS 'Snapshot del precio del tipo de plancha al momento de guardar';
COMMENT ON COLUMN indicolors.production_order_plates.sheet_width_cm IS 'Ancho del tamaño de papel que entra a la máquina (cm)';
COMMENT ON COLUMN indicolors.production_order_plates.sheet_height_cm IS 'Alto del tamaño de papel que entra a la máquina (cm)';
COMMENT ON COLUMN indicolors.production_order_plates.print_machine_id IS 'Máquina de impresión elegida para el registro de planchas (FK al catálogo de máquinas). NULL solo en registros antiguos.';
COMMENT ON COLUMN indicolors.production_order_plates.quantity IS 'Cantidad solicitada para la plancha';
COMMENT ON COLUMN indicolors.production_order_plates.cavities IS 'Cantidad de cavidades del troquel/plancha';
COMMENT ON COLUMN indicolors.production_order_plates.good_sizes IS 'Calculado en servidor = quantity / cavities';
COMMENT ON COLUMN indicolors.production_order_plates.surplus IS 'Excedente calculado para la plancha';
COMMENT ON COLUMN indicolors.production_order_plates.plates_count IS 'Cantidad de planchas físicas requeridas';
COMMENT ON COLUMN indicolors.production_order_plates.total_value IS 'Calculado en servidor';
COMMENT ON COLUMN indicolors.production_order_plates.detail IS 'Detalle adicional de la plancha';
COMMENT ON COLUMN indicolors.production_order_plates.observation IS 'Observaciones libres sobre la plancha';
COMMENT ON COLUMN indicolors.production_order_plates.manual_entry IS 'True=los valores de la plancha se ingresaron manualmente, no desde catálogo';
COMMENT ON COLUMN indicolors.production_order_plates.plate_supply IS 'Origen de suministro de la plancha';
COMMENT ON COLUMN indicolors.production_order_plates.plate_replacement IS 'True=esta plancha es una reposición';
COMMENT ON COLUMN indicolors.production_order_plates.replacement_quantity IS 'Cantidad de reposición, cuando plate_replacement=true';
COMMENT ON COLUMN indicolors.production_order_plates.mount_width_mm IS 'Asistente de montaje: ancho a montar (mm), sin sangrado';
COMMENT ON COLUMN indicolors.production_order_plates.mount_height_mm IS 'Asistente de montaje: alto a montar (mm), sin sangrado';
COMMENT ON COLUMN indicolors.production_order_plates.bleed_mm IS 'Asistente de montaje: sangrado por lado (mm)';
COMMENT ON COLUMN indicolors.production_order_plates.piece_gap_mm IS 'Asistente de montaje: separación entre piezas (mm)';
COMMENT ON COLUMN indicolors.production_order_plates.mount_paper_type_id IS 'Asistente de montaje: tipo de papel filtrado (FK paper_types, se agrega en la migración de paper_types)';
COMMENT ON COLUMN indicolors.production_order_plates.mount_paper_grammage IS 'Asistente de montaje: gramaje filtrado';
COMMENT ON COLUMN indicolors.production_order_plates.mount_coated_filter IS 'Asistente de montaje: filtro de esmaltado ALL|YES|NO';
COMMENT ON COLUMN indicolors.production_order_plates.suggested_paper_id IS 'Asistente de montaje: papel sugerido aplicado';
COMMENT ON COLUMN indicolors.production_order_plates.created_at IS 'Fecha y hora de creación del registro';
COMMENT ON COLUMN indicolors.production_order_plates.updated_at IS 'Fecha y hora de la última actualización del registro';

GRANT ALL PRIVILEGES ON TABLE indicolors.production_order_plates TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.production_order_plates TO indicolors_app;
