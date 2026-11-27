-- Marcajes de asistencia recibidos por webhook o sincronizados por ISAPI.

CREATE TABLE indicolors.attendance_events (
    event_id            CHARACTER VARYING(64) NOT NULL DEFAULT gen_random_uuid()::text,
    device_id           CHARACTER VARYING(64) NOT NULL,
    company_id          CHARACTER VARYING(64) NOT NULL,
    employee_no         CHARACTER VARYING(32) NOT NULL,
    user_id             CHARACTER VARYING(64),
    employee_name       CHARACTER VARYING(200),
    event_time          TIMESTAMP WITH TIME ZONE NOT NULL,
    attendance_status   CHARACTER VARYING(20) NOT NULL,
    verify_mode         CHARACTER VARYING(40),
    major_event_type    INTEGER,
    minor_event_type    INTEGER,
    device_serial_no    BIGINT,
    photo_object_key    CHARACTER VARYING(512),
    raw_payload         JSONB,
    received_via        CHARACTER VARYING(16) NOT NULL,
    created_at          TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    CONSTRAINT attendance_events_pkey PRIMARY KEY (event_id),
    CONSTRAINT attendance_events_device_fk
        FOREIGN KEY (device_id) REFERENCES indicolors.access_devices (device_id) ON DELETE CASCADE,
    CONSTRAINT attendance_events_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT attendance_events_user_fk
        FOREIGN KEY (user_id) REFERENCES indicolors.users (user_id),
    CONSTRAINT attendance_events_status_ck
        CHECK (attendance_status IN (
            'check_in',
            'check_out',
            'break_in',
            'break_out',
            'overtime_in',
            'overtime_out',
            'unknown'
        )),
    CONSTRAINT attendance_events_received_via_ck
        CHECK (received_via IN ('webhook', 'poll'))
);

-- Anti-duplicados: número de evento del dispositivo (cuando existe).
CREATE UNIQUE INDEX idx_attendance_events_device_serial_uq
    ON indicolors.attendance_events (device_id, device_serial_no)
    WHERE device_serial_no IS NOT NULL;

-- Respaldo anti-duplicados por persona + instante.
CREATE UNIQUE INDEX idx_attendance_events_device_emp_time_uq
    ON indicolors.attendance_events (device_id, employee_no, event_time);

CREATE INDEX idx_attendance_events_device_time
    ON indicolors.attendance_events (device_id, event_time DESC);
CREATE INDEX idx_attendance_events_employee_time
    ON indicolors.attendance_events (employee_no, event_time DESC);
CREATE INDEX idx_attendance_events_user_time
    ON indicolors.attendance_events (user_id, event_time DESC)
    WHERE user_id IS NOT NULL;
CREATE INDEX idx_attendance_events_company_time
    ON indicolors.attendance_events (company_id, event_time DESC);

COMMENT ON TABLE indicolors.attendance_events IS
    'Marcajes de entrada/salida. Timestamps en UTC; convertir a America/Bogota solo al mostrar.';
COMMENT ON COLUMN indicolors.attendance_events.device_serial_no IS
    'Número de secuencia/evento reportado por el terminal (serialNo / similar).';
COMMENT ON COLUMN indicolors.attendance_events.photo_object_key IS
    'Foto del evento en object storage privado (si el webhook la envió).';

GRANT ALL PRIVILEGES ON TABLE indicolors.attendance_events TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.attendance_events TO indicolors_app;
