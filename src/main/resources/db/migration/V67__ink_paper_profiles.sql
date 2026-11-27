CREATE TABLE indicolors.ink_paper_profiles (
    ink_paper_profile_id   CHARACTER VARYING(64)  NOT NULL DEFAULT gen_random_uuid()::text,
    company_id             CHARACTER VARYING(64)  NOT NULL,
    ink_press_profile_id   CHARACTER VARYING(64)  NOT NULL,
    paper                  CHARACTER VARYING(120) NOT NULL,
    ink                    CHARACTER VARYING(120) NOT NULL,
    active                 BOOLEAN                NOT NULL DEFAULT TRUE,
    created_at             TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    CONSTRAINT ink_paper_profiles_pkey PRIMARY KEY (ink_paper_profile_id),
    CONSTRAINT ink_paper_profiles_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT ink_paper_profiles_press_fk
        FOREIGN KEY (ink_press_profile_id) REFERENCES indicolors.ink_press_profiles (ink_press_profile_id),
    CONSTRAINT ink_paper_profiles_uq UNIQUE (company_id, ink_press_profile_id, paper, ink)
);

COMMENT ON TABLE indicolors.ink_paper_profiles IS
    'Combinación papel/tinta calibrable bajo un perfil de prensa CPC.';

GRANT ALL PRIVILEGES ON TABLE indicolors.ink_paper_profiles TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.ink_paper_profiles TO indicolors_app;

INSERT INTO indicolors.ink_paper_profiles (
    ink_paper_profile_id, company_id, ink_press_profile_id, paper, ink, active
) VALUES (
    'ink-paper-gto52-coated-seed',
    'company-seed-001',
    'ink-press-gto52-seed',
    'Couché 150 g',
    'Offset estándar',
    TRUE
) ON CONFLICT DO NOTHING;
