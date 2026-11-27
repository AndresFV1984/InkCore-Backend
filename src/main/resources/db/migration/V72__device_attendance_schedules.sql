-- Franjas horarias de asistencia automática por terminal.

CREATE TABLE indicolors.device_attendance_schedules (
    schedule_id   CHARACTER VARYING(64) NOT NULL DEFAULT gen_random_uuid()::text,
    device_id     CHARACTER VARYING(64) NOT NULL,
    company_id    CHARACTER VARYING(64) NOT NULL,
    status        CHARACTER VARYING(20) NOT NULL,
    start_time    TIME WITHOUT TIME ZONE NOT NULL,
    end_time      TIME WITHOUT TIME ZONE NOT NULL,
    days_of_week  SMALLINT[]            NOT NULL,
    is_active     BOOLEAN               NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    updated_at    TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    CONSTRAINT device_attendance_schedules_pkey PRIMARY KEY (schedule_id),
    CONSTRAINT device_attendance_schedules_device_fk
        FOREIGN KEY (device_id) REFERENCES indicolors.access_devices (device_id) ON DELETE CASCADE,
    CONSTRAINT device_attendance_schedules_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT device_attendance_schedules_status_ck
        CHECK (status IN (
            'check_in',
            'check_out',
            'break_in',
            'break_out',
            'overtime_in',
            'overtime_out'
        )),
    CONSTRAINT device_attendance_schedules_days_ck
        CHECK (
            cardinality(days_of_week) > 0
            AND days_of_week <@ ARRAY[0, 1, 2, 3, 4, 5, 6]::smallint[]
        ),
    CONSTRAINT device_attendance_schedules_time_ck CHECK (start_time < end_time)
);

CREATE INDEX idx_device_attendance_schedules_device
    ON indicolors.device_attendance_schedules (device_id, is_active);
CREATE INDEX idx_device_attendance_schedules_company
    ON indicolors.device_attendance_schedules (company_id);

COMMENT ON TABLE indicolors.device_attendance_schedules IS
    'Franjas para modo automático / manual+auto del estado de asistencia en el terminal.';
COMMENT ON COLUMN indicolors.device_attendance_schedules.days_of_week IS
    'Días 0=domingo … 6=sábado (ISO-like local).';

GRANT ALL PRIVILEGES ON TABLE indicolors.device_attendance_schedules TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.device_attendance_schedules TO indicolors_app;

INSERT INTO indicolors.device_attendance_schedules (
    schedule_id,
    device_id,
    company_id,
    status,
    start_time,
    end_time,
    days_of_week,
    is_active
) VALUES
    (
        'access-sched-seed-001',
        'access-device-seed-001',
        'company-seed-001',
        'check_in',
        TIME '06:00',
        TIME '10:00',
        ARRAY[1, 2, 3, 4, 5]::smallint[],
        TRUE
    ),
    (
        'access-sched-seed-002',
        'access-device-seed-001',
        'company-seed-001',
        'check_out',
        TIME '16:00',
        TIME '21:00',
        ARRAY[1, 2, 3, 4, 5]::smallint[],
        TRUE
    );
