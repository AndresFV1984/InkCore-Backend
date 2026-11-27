CREATE TABLE indicolors.ink_calibration_curves (
    ink_calibration_curve_id CHARACTER VARYING(64) NOT NULL DEFAULT gen_random_uuid()::text,
    ink_paper_profile_id     CHARACTER VARYING(64) NOT NULL,
    channel                  CHARACTER VARYING(64) NOT NULL,
    points                   JSONB                 NOT NULL DEFAULT '[{"coverage01":0,"openingPercent":0},{"coverage01":1,"openingPercent":100}]'::jsonb,
    base_value               NUMERIC(8,2)          NOT NULL DEFAULT 0,
    version                  INTEGER               NOT NULL DEFAULT 1,
    created_at               TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    CONSTRAINT ink_calibration_curves_pkey PRIMARY KEY (ink_calibration_curve_id),
    CONSTRAINT ink_calibration_curves_paper_fk
        FOREIGN KEY (ink_paper_profile_id) REFERENCES indicolors.ink_paper_profiles (ink_paper_profile_id),
    CONSTRAINT ink_calibration_curves_uq UNIQUE (ink_paper_profile_id, channel, version)
);

COMMENT ON TABLE indicolors.ink_calibration_curves IS
    'Curvas cobertura→apertura (%) por canal CMYK (y spot) versionadas por perfil papel/tinta.';

GRANT ALL PRIVILEGES ON TABLE indicolors.ink_calibration_curves TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.ink_calibration_curves TO indicolors_app;

INSERT INTO indicolors.ink_calibration_curves (
    ink_calibration_curve_id, ink_paper_profile_id, channel, points, base_value, version
)
SELECT
    'ink-curve-gto52-' || ch,
    'ink-paper-gto52-coated-seed',
    ch,
    '[{"coverage01":0,"openingPercent":0},{"coverage01":1,"openingPercent":100}]'::jsonb,
    0,
    1
FROM (VALUES ('C'), ('M'), ('Y'), ('K')) AS t(ch)
ON CONFLICT DO NOTHING;
