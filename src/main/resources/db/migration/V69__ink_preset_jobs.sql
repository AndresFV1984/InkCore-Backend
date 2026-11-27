CREATE TABLE indicolors.ink_preset_jobs (
    ink_preset_job_id      CHARACTER VARYING(64)  NOT NULL DEFAULT gen_random_uuid()::text,
    company_id             CHARACTER VARYING(64)  NOT NULL,
    production_order_id    CHARACTER VARYING(64),
    color_plancha_id       CHARACTER VARYING(64),
    job_name               CHARACTER VARYING(200) NOT NULL,
    file_name              CHARACTER VARYING(255) NOT NULL,
    source_kind            CHARACTER VARYING(32)  NOT NULL,
    page                   INTEGER                NOT NULL DEFAULT 1,
    ink_press_profile_id   CHARACTER VARYING(64)  NOT NULL,
    ink_paper_profile_id   CHARACTER VARYING(64)  NOT NULL,
    calibrated             BOOLEAN                NOT NULL DEFAULT FALSE,
    coverage_json          JSONB                  NOT NULL DEFAULT '{}'::jsonb,
    key_values_json        JSONB                  NOT NULL DEFAULT '{}'::jsonb,
    warnings_json          JSONB                  NOT NULL DEFAULT '[]'::jsonb,
    preview_object_key     CHARACTER VARYING(512),
    created_by             CHARACTER VARYING(64),
    created_at             TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    adjusted_by            CHARACTER VARYING(64),
    adjusted_at            TIMESTAMP WITHOUT TIME ZONE,
    CONSTRAINT ink_preset_jobs_pkey PRIMARY KEY (ink_preset_job_id),
    CONSTRAINT ink_preset_jobs_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT ink_preset_jobs_production_order_fk
        FOREIGN KEY (production_order_id) REFERENCES indicolors.production_orders (production_order_id),
    CONSTRAINT ink_preset_jobs_press_fk
        FOREIGN KEY (ink_press_profile_id) REFERENCES indicolors.ink_press_profiles (ink_press_profile_id),
    CONSTRAINT ink_preset_jobs_paper_fk
        FOREIGN KEY (ink_paper_profile_id) REFERENCES indicolors.ink_paper_profiles (ink_paper_profile_id),
    CONSTRAINT ink_preset_jobs_source_ck CHECK (source_kind IN ('ONE_BIT_TIFF','CIP3_PPF','JDF_CIP4','PDF_BOX'))
);

CREATE INDEX idx_ink_preset_jobs_created_at ON indicolors.ink_preset_jobs (created_at DESC);
CREATE INDEX idx_ink_preset_jobs_company ON indicolors.ink_preset_jobs (company_id, created_at DESC);
CREATE INDEX idx_ink_preset_jobs_production_order
    ON indicolors.ink_preset_jobs (production_order_id, created_at DESC);
CREATE INDEX idx_ink_preset_jobs_company_production_order
    ON indicolors.ink_preset_jobs (company_id, production_order_id, created_at DESC);

COMMENT ON TABLE indicolors.ink_preset_jobs IS
    'Jobs de preajuste CPC (cobertura + llaves) asociados opcionalmente a una OP / color-plancha.';
COMMENT ON COLUMN indicolors.ink_preset_jobs.adjusted_by IS
    'Usuario que aplicó el último ajuste de aperturas (%) en prensa / estación.';
COMMENT ON COLUMN indicolors.ink_preset_jobs.adjusted_at IS
    'Momento del último ajuste de aperturas (%) persistido en key_values_json.';

GRANT ALL PRIVILEGES ON TABLE indicolors.ink_preset_jobs TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.ink_preset_jobs TO indicolors_app;
