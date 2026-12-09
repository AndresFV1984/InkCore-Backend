-- Catálogo de tipos de papel (ej. BOND, PROPALCOTE).
-- papers.paper_type_id (V20), production_order_plates.mount_paper_type_id (V30) y cut_rates.paper_type_id (V78) se crean antes
-- que esta tabla; aquí solo se agregan sus FK.

CREATE TABLE IF NOT EXISTS indicolors.paper_types (
    paper_type_id   CHARACTER VARYING(64)        NOT NULL DEFAULT gen_random_uuid()::text,
    company_id      CHARACTER VARYING(64)        NOT NULL,
    name            CHARACTER VARYING(80)        NOT NULL,
    state           BOOLEAN                      NOT NULL DEFAULT TRUE,
    creation_date   DATE                         NOT NULL DEFAULT CURRENT_DATE,
    updated_at      TIMESTAMP WITHOUT TIME ZONE  NOT NULL DEFAULT now(),
    CONSTRAINT paper_types_pkey PRIMARY KEY (paper_type_id),
    CONSTRAINT paper_types_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT paper_types_name_not_blank_check CHECK (length(trim(name)) > 0)
);

-- Nombre único por compañía sin distinguir mayúsculas ni espacios al inicio o al final.
CREATE UNIQUE INDEX IF NOT EXISTS paper_types_company_name_unique
    ON indicolors.paper_types (company_id, lower(trim(name)));
CREATE INDEX IF NOT EXISTS idx_paper_types_company_state
    ON indicolors.paper_types (company_id, state);

COMMENT ON TABLE indicolors.paper_types IS 'Tipos de papel (ej. BOND): agrupan los papeles del mismo material con distinto gramaje o formato';
COMMENT ON COLUMN indicolors.paper_types.name IS 'Nombre del tipo; único por compañía sin distinguir mayúsculas ni espacios al inicio/final';
COMMENT ON COLUMN indicolors.paper_types.state IS 'True=Activo, False=Inactivo. Inactivo: no se asigna a papeles nuevos; los que ya lo usan lo conservan';

GRANT ALL PRIVILEGES ON TABLE indicolors.paper_types TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.paper_types TO indicolors_app;

-- FK circulares: papers, production_order_plates y cut_rates se crean antes que paper_types.
-- RESTRICT: no se puede borrar un tipo que algún papel usa.
ALTER TABLE indicolors.papers
    ADD CONSTRAINT papers_paper_type_fk
        FOREIGN KEY (paper_type_id) REFERENCES indicolors.paper_types (paper_type_id) ON DELETE RESTRICT;

ALTER TABLE indicolors.production_order_plates
    ADD CONSTRAINT fk_production_order_plates_mount_paper_type
        FOREIGN KEY (mount_paper_type_id) REFERENCES indicolors.paper_types (paper_type_id);

ALTER TABLE indicolors.cut_rates
    ADD CONSTRAINT cut_rates_paper_type_fk
        FOREIGN KEY (paper_type_id) REFERENCES indicolors.paper_types (paper_type_id);

-- Asignación inicial de tipos de papel aprobada por el usuario (2026-11-28).
-- Solo toca papeles SIN tipo (paper_type_id IS NULL) y no modifica nombres, gramajes,
-- formatos ni precios. Los nombres se interpretan tal como están escritos: los que tienen
-- espacios dobles (ej. "PROPALCOTE  115") NO coinciden y quedan sin tipo para que el usuario
-- los corrija. "Couche 150g" queda sin tipo (caso dudoso).
--
--   BOND        ← "BOND <gramaje>"
--   PROPALCOTE  ← "PROPALCOTE <gramaje>" (también "Propalcote 115g")
--   CARTON      ← "CARTON <calibre>" (ej. "CARTON 0.30")
--   ADHESIVO    ← "ADH <variante>" (CORRIENTE, SEGURIDAD, P4, POLIPROPILENO)

CREATE TEMPORARY TABLE paper_type_rules (type_name VARCHAR(80), name_pattern TEXT) ON COMMIT DROP;

INSERT INTO paper_type_rules (type_name, name_pattern) VALUES
    ('BOND',       '^BOND [0-9]+$'),
    ('PROPALCOTE', '^PROPALCOTE [0-9]+G?$'),
    ('CARTON',     '^CARTON [0-9]+(\.[0-9]+)?$'),
    ('ADHESIVO',   '^ADH [A-Z0-9]+$');

-- 1) Crear el tipo solo en las compañías que tienen papeles que coinciden.
INSERT INTO indicolors.paper_types (company_id, name, state)
SELECT DISTINCT p.company_id, r.type_name, TRUE
FROM indicolors.papers p
JOIN paper_type_rules r ON upper(p.name) ~ r.name_pattern
WHERE p.paper_type_id IS NULL
  AND NOT EXISTS (
      SELECT 1 FROM indicolors.paper_types t
      WHERE t.company_id = p.company_id
        AND lower(trim(t.name)) = lower(r.type_name)
  );

-- 2) Asignar el tipo a esos papeles.
UPDATE indicolors.papers p
SET paper_type_id = t.paper_type_id
FROM paper_type_rules r, indicolors.paper_types t
WHERE p.paper_type_id IS NULL
  AND upper(p.name) ~ r.name_pattern
  AND t.company_id = p.company_id
  AND lower(trim(t.name)) = lower(r.type_name);
