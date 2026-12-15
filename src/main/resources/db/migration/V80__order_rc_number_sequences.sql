-- Tabla order_rc_number_sequences: consecutivo RC-{n} por compañía para recibos de caja de cliente.
-- Un recibo (RC) es el grupo de liquidaciones LIQ (una por CxC) que comparten order_payments.receipt_number
-- (columna definida en V42). Anular el recibo = anular cada LIQ del grupo (append-only).

-- Consecutivo RC-{n} por compañía (mismo patrón que order_liq_number_sequences).
CREATE TABLE IF NOT EXISTS indicolors.order_rc_number_sequences (
    company_id  CHARACTER VARYING(64) NOT NULL,
    last_value  BIGINT                NOT NULL DEFAULT 0,
    CONSTRAINT order_rc_number_sequences_pkey PRIMARY KEY (company_id),
    CONSTRAINT order_rc_number_sequences_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT order_rc_number_sequences_last_value_check CHECK (last_value >= 0)
);

COMMENT ON TABLE indicolors.order_rc_number_sequences IS
    'Consecutivo RC-{n} por compañía para recibos de caja de cliente (pago repartido entre varias CxC).';
COMMENT ON COLUMN indicolors.order_rc_number_sequences.company_id IS 'Empresa dueña del consecutivo';
COMMENT ON COLUMN indicolors.order_rc_number_sequences.last_value IS 'Último número RC asignado';

GRANT ALL PRIVILEGES ON TABLE indicolors.order_rc_number_sequences TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.order_rc_number_sequences TO indicolors_app;
