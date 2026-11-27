CREATE TABLE indicolors.ink_preset_feedback (
    ink_preset_feedback_id  CHARACTER VARYING(64) NOT NULL DEFAULT gen_random_uuid()::text,
    ink_preset_job_id       CHARACTER VARYING(64) NOT NULL,
    final_values_json       JSONB                 NOT NULL DEFAULT '{}'::jsonb,
    measured_densities_json JSONB,
    notes                   TEXT,
    created_by              CHARACTER VARYING(64),
    created_at              TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    CONSTRAINT ink_preset_feedback_pkey PRIMARY KEY (ink_preset_feedback_id),
    CONSTRAINT ink_preset_feedback_job_fk
        FOREIGN KEY (ink_preset_job_id) REFERENCES indicolors.ink_preset_jobs (ink_preset_job_id)
);

CREATE INDEX idx_ink_preset_feedback_job ON indicolors.ink_preset_feedback (ink_preset_job_id, created_at DESC);

COMMENT ON TABLE indicolors.ink_preset_feedback IS
    'Feedback de prensa (valores finales / densidades) para recalibrar curvas CPC.';

GRANT ALL PRIVILEGES ON TABLE indicolors.ink_preset_feedback TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.ink_preset_feedback TO indicolors_app;
