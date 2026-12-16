-- ============================================
-- 1. CREAR BASE DE DATOS
-- ============================================
CREATE DATABASE inkcore
    WITH
    ENCODING = 'UTF8'
    LC_COLLATE = 'es_CO.UTF-8'
    LC_CTYPE = 'es_CO.UTF-8'
    TEMPLATE = template0;

-- ============================================
-- 2. CREAR ROL/USUARIO
-- ============================================
-- Rol owner/DDL de la aplicación madre Indicolors. Único rol autorizado para
-- migraciones y cambios de esquema (no debe usarlo la app en producción).
-- IMPORTANTE: reemplaza <PASSWORD_OWNER_SEGURO> por un password real,
-- generado aleatoriamente (mínimo 20 caracteres, sin patrones de año/versión).
-- Ejemplo de generación segura: openssl rand -base64 24
CREATE ROLE indicolors_owner WITH
    LOGIN
    SUPERUSER
    CREATEDB
    CREATEROLE
    PASSWORD 'YyZUdfRUcjJmiFxrkr5DP77mZD4hlRo1';

-- Rol de la aplicación indicolors, con mínimo privilegio, dedicado
-- exclusivamente al schema indicolors.
-- IMPORTANTE: reemplaza <PASSWORD_APP_SEGURO> por un password real y distinto al anterior.
CREATE ROLE indicolors_app WITH
    LOGIN
    NOSUPERUSER
    NOCREATEDB
    NOCREATEROLE
    PASSWORD '5p5g+OQu9X6/cdi23jLKiTqSpAfgWCiS';

GRANT CONNECT ON DATABASE inkcore TO indicolors_app;

-- Rol administrador general (aplicación madre InkCore). No pertenece a un
-- esquema/empresa en particular: tiene control sobre TODOS los esquemas
-- de esta base de datos, existentes y futuros, sin ser superusuario del
-- servidor. Recibe automáticamente los permisos de cualquier esquema
-- nuevo gracias al event trigger definido más abajo.
-- IMPORTANTE: reemplaza <PASSWORD_ADMIN_SEGURO> por un password real,
-- generado aleatoriamente (mínimo 20 caracteres, sin patrones de año/versión,
-- distinto a los anteriores). Ejemplo de generación segura: openssl rand -base64 24
CREATE ROLE inkcore_admin WITH
    LOGIN
    NOSUPERUSER
    CREATEDB
    CREATEROLE
    PASSWORD 'kpDh7QcJVviWaxU91wLYyv2wIMECIUUb';

-- Lo hacemos dueño de la base de datos completa
ALTER DATABASE inkcore OWNER TO inkcore_admin;

-- Hereda el control sobre todo lo que posea/cree el rol owner del esquema
-- indicolors (y de cualquier otro esquema/empresa que se agregue después,
-- siempre que su rol owner también se otorgue a inkcore_admin)
GRANT indicolors_owner TO inkcore_admin;

-- Event trigger: otorga automáticamente todos los privilegios a
-- inkcore_admin sobre cualquier esquema nuevo que se cree en esta base
-- de datos, sin necesidad de acordarse de hacerlo manualmente cada vez.
-- Usar nspname vía objid: en CREATE SCHEMA, schema_name suele ser NULL
-- (el schema ES el objeto) y format(%I, NULL) aborta el CREATE.
CREATE OR REPLACE FUNCTION inkcore_grant_admin_on_new_schema()
RETURNS event_trigger AS $$
DECLARE
    obj record;
    new_schema text;
BEGIN
    FOR obj IN SELECT * FROM pg_event_trigger_ddl_commands()
        WHERE command_tag = 'CREATE SCHEMA'
    LOOP
        SELECT nspname INTO new_schema FROM pg_namespace WHERE oid = obj.objid;
        IF new_schema IS NOT NULL THEN
            EXECUTE format('GRANT ALL ON SCHEMA %I TO inkcore_admin', new_schema);
        END IF;
    END LOOP;
END;
$$ LANGUAGE plpgsql;

CREATE EVENT TRIGGER inkcore_new_schema_trigger
    ON ddl_command_end
    WHEN TAG IN ('CREATE SCHEMA')
    EXECUTE FUNCTION inkcore_grant_admin_on_new_schema();

-- ============================================
-- 3. CONECTAR A LA BASE DE DATOS
-- ============================================
\connect inkcore;


-- 4. CREAR SCHEMA
CREATE SCHEMA IF NOT EXISTS indicolors
    AUTHORIZATION indicolors_owner;

-- 4.1 EXTENSIONES NECESARIAS
-- pgcrypto habilita gen_random_uuid(), usado como default en roles/permissions
CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- 5. PERMISOS BASE DE DATOS
GRANT ALL PRIVILEGES ON DATABASE inkcore TO indicolors_owner;
GRANT CONNECT ON DATABASE inkcore TO indicolors_app;
GRANT USAGE ON SCHEMA indicolors TO indicolors_app;

-- 6. PERMISOS SCHEMA
GRANT ALL PRIVILEGES ON SCHEMA indicolors TO indicolors_owner;
GRANT USAGE ON SCHEMA indicolors TO indicolors_app;

ALTER DEFAULT PRIVILEGES IN SCHEMA indicolors
    GRANT ALL PRIVILEGES ON TABLES TO indicolors_owner;

ALTER DEFAULT PRIVILEGES IN SCHEMA indicolors
    GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO indicolors_app;

ALTER DEFAULT PRIVILEGES IN SCHEMA indicolors
    GRANT ALL PRIVILEGES ON SEQUENCES TO indicolors_owner;

ALTER DEFAULT PRIVILEGES IN SCHEMA indicolors
    GRANT USAGE, SELECT ON SEQUENCES TO indicolors_app;

-- Objetos futuros creados por Flyway / DDL con el rol indicolors_owner
ALTER DEFAULT PRIVILEGES FOR ROLE indicolors_owner IN SCHEMA indicolors
    GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO indicolors_app;

ALTER DEFAULT PRIVILEGES FOR ROLE indicolors_owner IN SCHEMA indicolors
    GRANT USAGE, SELECT ON SEQUENCES TO indicolors_app;

-- 7. SEARCH PATH
ALTER DATABASE inkcore SET search_path TO indicolors, public;

-- 7.1 USUARIO DEDICADO AL ESQUEMA indicolors (usado por la app indicolors)
-- Fija el search_path por defecto de la sesión de este rol, para que
-- no dependa de que la app lo configure manualmente en cada conexión.
ALTER ROLE indicolors_app SET search_path TO indicolors;

-- Endurecimiento: el rol de la app no necesita nada en el schema public
-- (evita que pueda crear objetos ahí ni depender de él por accidente).
REVOKE CREATE ON SCHEMA public FROM indicolors_app;
REVOKE ALL ON SCHEMA public FROM indicolors_app;

-- 7.2 CREAR TABLA COMPAÑÍAS
CREATE TABLE indicolors.companies (
    company_id     CHARACTER VARYING(64)  NOT NULL DEFAULT gen_random_uuid()::text,
    name           CHARACTER VARYING(200) NOT NULL,
    nit            CHARACTER VARYING(32)  NOT NULL,
    phone          CHARACTER VARYING(32),
    state          BOOLEAN                NOT NULL DEFAULT TRUE,
    address        CHARACTER VARYING(255),
    city           CHARACTER VARYING(120),
    email          CHARACTER VARYING(320),
    creation_date  DATE                   NOT NULL DEFAULT CURRENT_DATE,
    CONSTRAINT companies_pkey PRIMARY KEY (company_id),
    CONSTRAINT companies_nit_unique UNIQUE (nit),
    CONSTRAINT companies_email_unique UNIQUE (email)
);

-- 7.3 ÍNDICES COMPAÑÍAS
CREATE INDEX idx_companies_name ON indicolors.companies (name);
CREATE INDEX idx_companies_state ON indicolors.companies (state);
CREATE INDEX idx_companies_city ON indicolors.companies (city);

-- 7.4 COMENTARIOS COMPAÑÍAS
COMMENT ON TABLE indicolors.companies IS 'Tabla de compañías/empresas registradas en el sistema';
COMMENT ON COLUMN indicolors.companies.company_id IS 'Identificador único de la compañía';
COMMENT ON COLUMN indicolors.companies.name IS 'Razón social o nombre de la compañía';
COMMENT ON COLUMN indicolors.companies.nit IS 'Número de identificación tributaria de la compañía';
COMMENT ON COLUMN indicolors.companies.phone IS 'Teléfono de contacto de la compañía';
COMMENT ON COLUMN indicolors.companies.state IS 'True=Activa, False=Inactiva';
COMMENT ON COLUMN indicolors.companies.address IS 'Dirección física de la compañía';
COMMENT ON COLUMN indicolors.companies.city IS 'Ciudad/municipio de ubicación de la compañía';
COMMENT ON COLUMN indicolors.companies.email IS 'Correo electrónico de contacto de la compañía';
COMMENT ON COLUMN indicolors.companies.creation_date IS 'Fecha de registro de la compañía en el sistema';

-- 8. CREAR TABLA
CREATE TABLE indicolors.users (
    user_id               CHARACTER VARYING(64)        NOT NULL,
    company_id            CHARACTER VARYING(64)        NOT NULL,
    identification_number CHARACTER VARYING(64)        NOT NULL,
    document_type         CHARACTER VARYING(20)        NOT NULL,
    name                  CHARACTER VARYING(200)       NOT NULL,
    mail                  CHARACTER VARYING(320)       NOT NULL,
    contact               CHARACTER VARYING(300)       NOT NULL DEFAULT '',
    department            CHARACTER VARYING(100)       NOT NULL,
    city                  CHARACTER VARYING(100)       NOT NULL,
    address               CHARACTER VARYING(255),
    password_hash         CHARACTER VARYING(200)       NOT NULL,
    creation_date         DATE                         NOT NULL,
    state                 BOOLEAN                      NOT NULL DEFAULT TRUE,
    token_version         BIGINT                       NOT NULL DEFAULT 1,
    force_password_change BOOLEAN                      DEFAULT TRUE,
    password_changed_at   TIMESTAMP WITHOUT TIME ZONE,
    password_expires_at   TIMESTAMP WITHOUT TIME ZONE,
    failed_attempts       INTEGER                      DEFAULT 0,
    locked_until          TIMESTAMP WITHOUT TIME ZONE,
    last_login_at         TIMESTAMP WITHOUT TIME ZONE,
    CONSTRAINT users_pkey PRIMARY KEY (user_id),
    CONSTRAINT users_mail_unique UNIQUE (mail),
    CONSTRAINT users_identification_unique UNIQUE (identification_number),
    CONSTRAINT users_failed_attempts_check CHECK (failed_attempts >= 0),
    CONSTRAINT users_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id)
);

-- 9. ÍNDICES
CREATE INDEX idx_users_company_id ON indicolors.users (company_id);
CREATE INDEX idx_users_mail ON indicolors.users (mail);
CREATE INDEX idx_users_state ON indicolors.users (state);
CREATE INDEX idx_users_document ON indicolors.users (document_type, identification_number);
CREATE INDEX idx_users_department_city ON indicolors.users (department, city);
CREATE INDEX IF NOT EXISTS idx_users_mail_lower ON indicolors.users (LOWER(mail));
CREATE INDEX IF NOT EXISTS idx_users_company_state ON indicolors.users (company_id, state);

-- 10. COMENTARIOS
COMMENT ON TABLE indicolors.users IS 'Tabla de usuarios del sistema';
COMMENT ON COLUMN indicolors.users.user_id IS 'Identificador único del usuario';
COMMENT ON COLUMN indicolors.users.company_id IS 'Identificador de la empresa';
COMMENT ON COLUMN indicolors.users.document_type IS 'Tipo de documento: CC, CE, TI, PA, NIT';
COMMENT ON COLUMN indicolors.users.mail IS 'Correo electrónico único del usuario';
COMMENT ON COLUMN indicolors.users.department IS 'Departamento de ubicación del usuario';
COMMENT ON COLUMN indicolors.users.city IS 'Ciudad/municipio de ubicación del usuario';
COMMENT ON COLUMN indicolors.users.password_hash IS 'Hash de la contraseña';
COMMENT ON COLUMN indicolors.users.state IS 'True=Activo, False=Inactivo';
COMMENT ON COLUMN indicolors.users.failed_attempts IS 'Intentos fallidos de login';
COMMENT ON COLUMN indicolors.users.locked_until IS 'Fecha hasta la que está bloqueado el usuario';

-- ============================================
-- 12. ROLES
-- ============================================
CREATE TABLE indicolors.roles (
    role_id      UUID                    NOT NULL DEFAULT gen_random_uuid(),
    company_id   CHARACTER VARYING(64)   NOT NULL,
    name         CHARACTER VARYING(100)  NOT NULL,
    description  CHARACTER VARYING(255),
    state        BOOLEAN                 NOT NULL DEFAULT TRUE,
    created_at   TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    CONSTRAINT roles_pkey PRIMARY KEY (role_id),
    CONSTRAINT roles_name_company_unique UNIQUE (company_id, name),
    CONSTRAINT roles_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id)
);

CREATE INDEX idx_roles_company_id ON indicolors.roles (company_id);
CREATE INDEX idx_roles_state ON indicolors.roles (state);

COMMENT ON TABLE indicolors.roles IS 'Catálogo de roles del sistema (ej. Operador, Supervisor)';
COMMENT ON COLUMN indicolors.roles.company_id IS 'Identificador de la empresa dueña del rol';
COMMENT ON COLUMN indicolors.roles.state IS 'True=Activo, False=Inactivo';

-- ============================================
-- 13. PERMISOS (catálogo)
-- ============================================
CREATE TABLE indicolors.permissions (
    permission_id UUID                    NOT NULL DEFAULT gen_random_uuid(),
    code          CHARACTER VARYING(100)  NOT NULL,
    name          CHARACTER VARYING(150)  NOT NULL,
    module        CHARACTER VARYING(100),
    description   CHARACTER VARYING(255),
    created_at    TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    CONSTRAINT permissions_pkey PRIMARY KEY (permission_id),
    CONSTRAINT permissions_code_unique UNIQUE (code)
);

CREATE INDEX idx_permissions_module ON indicolors.permissions (module);

COMMENT ON TABLE indicolors.permissions IS 'Catálogo global de permisos disponibles en el sistema';
COMMENT ON COLUMN indicolors.permissions.code IS 'Código único del permiso, usado por la app (ej. production.orders.create)';
COMMENT ON COLUMN indicolors.permissions.name IS 'Nombre visible del permiso (ej. Crear y editar órdenes de producción)';
COMMENT ON COLUMN indicolors.permissions.module IS 'Módulo/agrupación funcional del permiso (ej. produccion, pedidos)';


-- ============================================
-- 14. ROLES <-> PERMISOS (muchos a muchos)
-- ============================================
CREATE TABLE indicolors.role_permissions (
    role_id       UUID NOT NULL,
    permission_id UUID NOT NULL,
    granted_at    TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    CONSTRAINT role_permissions_pkey PRIMARY KEY (role_id, permission_id),
    CONSTRAINT role_permissions_role_fk
        FOREIGN KEY (role_id) REFERENCES indicolors.roles (role_id) ON DELETE CASCADE,
    CONSTRAINT role_permissions_permission_fk
        FOREIGN KEY (permission_id) REFERENCES indicolors.permissions (permission_id) ON DELETE CASCADE
);

CREATE INDEX idx_role_permissions_permission_id ON indicolors.role_permissions (permission_id);

COMMENT ON TABLE indicolors.role_permissions IS 'Relación N:M entre roles y permisos';


-- ============================================
-- 15. USUARIOS <-> ROLES (muchos a muchos)
-- ============================================
CREATE TABLE indicolors.user_roles (
    user_id     CHARACTER VARYING(64) NOT NULL,
    role_id     UUID                   NOT NULL,
    assigned_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    CONSTRAINT user_roles_pkey PRIMARY KEY (user_id, role_id),
    CONSTRAINT user_roles_user_fk
        FOREIGN KEY (user_id) REFERENCES indicolors.users (user_id) ON DELETE CASCADE,
    CONSTRAINT user_roles_role_fk
        FOREIGN KEY (role_id) REFERENCES indicolors.roles (role_id) ON DELETE CASCADE
);

CREATE INDEX idx_user_roles_role_id ON indicolors.user_roles (role_id);

COMMENT ON TABLE indicolors.user_roles IS 'Relación N:M entre usuarios y roles (un usuario puede tener uno o varios roles)';

-- ============================================
-- 16. PERMISOS TABLAS
-- ============================================
GRANT ALL PRIVILEGES ON TABLE indicolors.users TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.users TO indicolors_app;

GRANT ALL PRIVILEGES ON TABLE indicolors.roles TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.roles TO indicolors_app;

GRANT ALL PRIVILEGES ON TABLE indicolors.permissions TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.permissions TO indicolors_app;

GRANT ALL PRIVILEGES ON TABLE indicolors.role_permissions TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.role_permissions TO indicolors_app;

GRANT ALL PRIVILEGES ON TABLE indicolors.user_roles TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.user_roles TO indicolors_app;

GRANT ALL PRIVILEGES ON TABLE indicolors.companies TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.companies TO indicolors_app;

-- ============================================
-- 17. CREAR TABLA CLIENTES (formulario "Nuevo cliente")
-- ============================================
CREATE TABLE indicolors.clients (
    client_id      CHARACTER VARYING(64)  NOT NULL DEFAULT gen_random_uuid()::text,
    company_id     CHARACTER VARYING(64)  NOT NULL,
    name           CHARACTER VARYING(200) NOT NULL,
    document_type  CHARACTER VARYING(20),
    identification CHARACTER VARYING(32),
    department     CHARACTER VARYING(100) NOT NULL,
    city           CHARACTER VARYING(120) NOT NULL,
    address        CHARACTER VARYING(255),
    phone          CHARACTER VARYING(32),
    email          CHARACTER VARYING(320),
    contact_person CHARACTER VARYING(200),
    credit_days    INTEGER                NOT NULL DEFAULT 0,
    state          BOOLEAN                NOT NULL DEFAULT TRUE,
    creation_date  DATE                   NOT NULL DEFAULT CURRENT_DATE,
    CONSTRAINT clients_pkey PRIMARY KEY (client_id),
    CONSTRAINT clients_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT clients_document_type_check
        CHECK (document_type IS NULL OR document_type IN ('CC', 'CE', 'TI', 'PA', 'NIT')),
    CONSTRAINT clients_email_check
        CHECK (email IS NULL OR email ~* '^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$'),
    CONSTRAINT clients_credit_days_check
        CHECK (credit_days >= 0)
);

-- 17.1 ÍNDICES CLIENTES
CREATE INDEX idx_clients_company_id ON indicolors.clients (company_id);
CREATE INDEX idx_clients_name ON indicolors.clients (name);
CREATE INDEX idx_clients_identification ON indicolors.clients (identification);
CREATE INDEX idx_clients_document ON indicolors.clients (document_type, identification);
CREATE INDEX idx_clients_department_city ON indicolors.clients (department, city);
CREATE INDEX idx_clients_state ON indicolors.clients (state);
CREATE INDEX IF NOT EXISTS idx_clients_company_state ON indicolors.clients (company_id, state);

-- 17.2 COMENTARIOS CLIENTES
COMMENT ON TABLE indicolors.clients IS 'Tabla de clientes registrados por cada compañía (formulario Nuevo cliente)';
COMMENT ON COLUMN indicolors.clients.client_id IS 'Identificador único del cliente';
COMMENT ON COLUMN indicolors.clients.company_id IS 'Identificador de la empresa dueña del registro del cliente';
COMMENT ON COLUMN indicolors.clients.name IS 'Nombre o razón social del cliente';
COMMENT ON COLUMN indicolors.clients.document_type IS 'Tipo de documento del cliente: CC, CE, TI, PA, NIT';
COMMENT ON COLUMN indicolors.clients.identification IS 'Número de documento (NIT o cédula) del cliente';
COMMENT ON COLUMN indicolors.clients.department IS 'Departamento de ubicación del cliente';
COMMENT ON COLUMN indicolors.clients.city IS 'Ciudad/municipio de ubicación del cliente';
COMMENT ON COLUMN indicolors.clients.address IS 'Dirección del cliente (calle, barrio, referencia)';
COMMENT ON COLUMN indicolors.clients.phone IS 'Teléfono de contacto del cliente';
COMMENT ON COLUMN indicolors.clients.email IS 'Correo electrónico de contacto del cliente';
COMMENT ON COLUMN indicolors.clients.contact_person IS 'Nombre de la persona de contacto principal del cliente';
COMMENT ON COLUMN indicolors.clients.credit_days IS
    'Días de crédito (Net N) para calcular accounts_receivable.due_date al abrir la CxC; 0=contado';
COMMENT ON COLUMN indicolors.clients.state IS 'True=Activo, False=Inactivo';
COMMENT ON COLUMN indicolors.clients.creation_date IS 'Fecha de registro del cliente en el sistema';

-- 17.3 PERMISOS CLIENTES
GRANT ALL PRIVILEGES ON TABLE indicolors.clients TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.clients TO indicolors_app;

-- ============================================
-- 18. REFUERZO DE PERMISOS indicolors_app (fix login)
-- ============================================
-- GRANT CONNECT, GRANT USAGE ON SCHEMA y los ALTER DEFAULT PRIVILEGES
-- FOR ROLE indicolors_owner ya existen en las secciones 5, 6 y 6 (bis),
-- por eso no se repiten aqui.
--
-- Lo que faltaba: DML sobre TODAS las tablas ya existentes en el schema
-- (login usa users, user_roles, roles, role_permissions, permissions).
-- Los GRANT anteriores en el script se hicieron tabla por tabla; este
-- cubre de una sola vez cualquier tabla que se haya quedado sin permiso
-- explicito (por orden de ejecucion, ejecucion parcial, etc.).
GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA indicolors TO indicolors_app;
GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA indicolors TO indicolors_app;

-- ============================================
-- 19. CREAR TABLA VENDEDORES (formulario "Nuevo vendedor")
-- ============================================
CREATE TABLE indicolors.sellers (
    seller_id       CHARACTER VARYING(64)  NOT NULL DEFAULT gen_random_uuid()::text,
    company_id      CHARACTER VARYING(64)  NOT NULL,
    full_name       CHARACTER VARYING(200) NOT NULL,
    document_type   CHARACTER VARYING(20)  NOT NULL,
    identification  CHARACTER VARYING(32)  NOT NULL,
    email           CHARACTER VARYING(320) NOT NULL,
    phone           CHARACTER VARYING(32),
    department      CHARACTER VARYING(100) NOT NULL,
    city            CHARACTER VARYING(120) NOT NULL,
    address         CHARACTER VARYING(255),
    state           BOOLEAN                NOT NULL DEFAULT TRUE,
    creation_date   DATE                   NOT NULL DEFAULT CURRENT_DATE,
    CONSTRAINT sellers_pkey PRIMARY KEY (seller_id),
    CONSTRAINT sellers_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT sellers_identification_company_unique UNIQUE (company_id, identification),
    CONSTRAINT sellers_document_type_check
        CHECK (document_type IN ('CC', 'CE', 'TI', 'PA', 'NIT')),
    CONSTRAINT sellers_email_check
        CHECK (email ~* '^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$')
);

-- 19.1 ÍNDICES VENDEDORES
CREATE INDEX idx_sellers_company_id ON indicolors.sellers (company_id);
CREATE INDEX idx_sellers_full_name ON indicolors.sellers (full_name);
CREATE INDEX idx_sellers_document ON indicolors.sellers (document_type, identification);
CREATE INDEX idx_sellers_department_city ON indicolors.sellers (department, city);
CREATE INDEX idx_sellers_state ON indicolors.sellers (state);
CREATE INDEX IF NOT EXISTS idx_sellers_company_state ON indicolors.sellers (company_id, state);
CREATE INDEX IF NOT EXISTS idx_sellers_email_lower ON indicolors.sellers (LOWER(email));

-- 19.2 COMENTARIOS VENDEDORES
COMMENT ON TABLE indicolors.sellers IS 'Tabla de vendedores registrados por cada compañía (formulario Nuevo vendedor)';
COMMENT ON COLUMN indicolors.sellers.seller_id IS 'Identificador único del vendedor';
COMMENT ON COLUMN indicolors.sellers.company_id IS 'Identificador de la empresa dueña del registro del vendedor';
COMMENT ON COLUMN indicolors.sellers.full_name IS 'Nombre completo del vendedor';
COMMENT ON COLUMN indicolors.sellers.document_type IS 'Tipo de documento del vendedor: CC, CE, TI, PA, NIT';
COMMENT ON COLUMN indicolors.sellers.identification IS 'Número de documento de identificación del vendedor';
COMMENT ON COLUMN indicolors.sellers.email IS 'Correo electrónico del vendedor';
COMMENT ON COLUMN indicolors.sellers.phone IS 'Teléfono / contacto del vendedor';
COMMENT ON COLUMN indicolors.sellers.department IS 'Departamento de ubicación del vendedor';
COMMENT ON COLUMN indicolors.sellers.city IS 'Ciudad/municipio de ubicación del vendedor';
COMMENT ON COLUMN indicolors.sellers.address IS 'Dirección del vendedor (calle, barrio, referencia)';
COMMENT ON COLUMN indicolors.sellers.state IS 'True=Activo, False=Inactivo';
COMMENT ON COLUMN indicolors.sellers.creation_date IS 'Fecha de registro del vendedor en el sistema';

-- 19.3 PERMISOS VENDEDORES
GRANT ALL PRIVILEGES ON TABLE indicolors.sellers TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.sellers TO indicolors_app;

-- ============================================
-- 20. CREAR TABLA CUENTAS BANCARIAS (formulario "Nueva cuenta bancaria")
-- ============================================
CREATE TABLE indicolors.bank_accounts (
    account_id         CHARACTER VARYING(64)  NOT NULL DEFAULT gen_random_uuid()::text,
    company_id         CHARACTER VARYING(64)  NOT NULL,
    bank_name          CHARACTER VARYING(150) NOT NULL,
    account_type       CHARACTER VARYING(30)  NOT NULL,
    account_number     CHARACTER VARYING(50)  NOT NULL,
    holder_name        CHARACTER VARYING(200) NOT NULL,
    holder_nit         CHARACTER VARYING(32),
    include_in_pdf     BOOLEAN                NOT NULL DEFAULT TRUE,
    is_primary         BOOLEAN                NOT NULL DEFAULT FALSE,
    state              BOOLEAN                NOT NULL DEFAULT TRUE,
    creation_date      DATE                   NOT NULL DEFAULT CURRENT_DATE,
    CONSTRAINT bank_accounts_pkey PRIMARY KEY (account_id),
    CONSTRAINT bank_accounts_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT bank_accounts_number_company_unique UNIQUE (company_id, account_number),
    CONSTRAINT bank_accounts_type_check
        CHECK (account_type IN ('Ahorros', 'Corriente'))
);

-- 20.1 ÍNDICES CUENTAS BANCARIAS
CREATE INDEX idx_bank_accounts_company_id ON indicolors.bank_accounts (company_id);
CREATE INDEX idx_bank_accounts_state ON indicolors.bank_accounts (state);
CREATE INDEX idx_bank_accounts_bank_name ON indicolors.bank_accounts (bank_name);
CREATE INDEX idx_bank_accounts_company_state ON indicolors.bank_accounts (company_id, state);

-- Garantiza que cada compañía tenga como máximo UNA cuenta marcada
-- como principal (columna "Principal" del listado).
CREATE UNIQUE INDEX idx_bank_accounts_one_primary_per_company
    ON indicolors.bank_accounts (company_id)
    WHERE is_primary = TRUE;

-- 20.2 COMENTARIOS CUENTAS BANCARIAS
COMMENT ON TABLE indicolors.bank_accounts IS 'Cuentas bancarias de la compañía, usadas para cobros y generación de PDF de costeo al cliente';
COMMENT ON COLUMN indicolors.bank_accounts.account_id IS 'Identificador único de la cuenta bancaria';
COMMENT ON COLUMN indicolors.bank_accounts.company_id IS 'Identificador de la empresa dueña de la cuenta';
COMMENT ON COLUMN indicolors.bank_accounts.bank_name IS 'Nombre del banco (ej. Bancolombia)';
COMMENT ON COLUMN indicolors.bank_accounts.account_type IS 'Tipo de cuenta: Ahorros o Corriente';
COMMENT ON COLUMN indicolors.bank_accounts.account_number IS 'Número de la cuenta bancaria';
COMMENT ON COLUMN indicolors.bank_accounts.holder_name IS 'Nombre o razón social del titular de la cuenta';
COMMENT ON COLUMN indicolors.bank_accounts.holder_nit IS 'NIT del titular de la cuenta, si aplica';
COMMENT ON COLUMN indicolors.bank_accounts.include_in_pdf IS 'True=Incluir esta cuenta en el PDF de costeo al cliente (campo "Uso en documentos")';
COMMENT ON COLUMN indicolors.bank_accounts.is_primary IS 'True=Cuenta principal de la compañía (solo una por compañía)';
COMMENT ON COLUMN indicolors.bank_accounts.state IS 'True=Activa, False=Inactiva';
COMMENT ON COLUMN indicolors.bank_accounts.creation_date IS 'Fecha de registro de la cuenta en el sistema';

-- 20.3 PERMISOS CUENTAS BANCARIAS
GRANT ALL PRIVILEGES ON TABLE indicolors.bank_accounts TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.bank_accounts TO indicolors_app;

-- ============================================
-- 21. CREAR TABLA PRODUCTOS TERMINADOS (formulario "Nuevo terminado")
-- ============================================
CREATE TABLE indicolors.finished_products (
    finished_product_id CHARACTER VARYING(64)  NOT NULL DEFAULT gen_random_uuid()::text,
    company_id           CHARACTER VARYING(64)  NOT NULL,
    name                 CHARACTER VARYING(150) NOT NULL,
    min_cost             NUMERIC(12,2),
    value_per_cm2        NUMERIC(6,2)            NOT NULL DEFAULT 0,
    quick_access         BOOLEAN                 NOT NULL DEFAULT FALSE,
    applies_thousand_rate BOOLEAN                NOT NULL DEFAULT FALSE,
    state                BOOLEAN                 NOT NULL DEFAULT TRUE,
    creation_date        DATE                    NOT NULL DEFAULT CURRENT_DATE,
    CONSTRAINT finished_products_pkey PRIMARY KEY (finished_product_id),
    CONSTRAINT finished_products_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT finished_products_name_company_unique UNIQUE (company_id, name),
    CONSTRAINT finished_products_min_cost_check
        CHECK (min_cost IS NULL OR min_cost >= 0),
    CONSTRAINT finished_products_value_per_cm2_check
        CHECK (value_per_cm2 >= 0 AND value_per_cm2 <= 9999)
);

-- 21.1 ÍNDICES PRODUCTOS TERMINADOS
CREATE INDEX idx_finished_products_company_id ON indicolors.finished_products (company_id);
CREATE INDEX idx_finished_products_name ON indicolors.finished_products (name);
CREATE INDEX idx_finished_products_state ON indicolors.finished_products (state);
CREATE INDEX idx_finished_products_company_state ON indicolors.finished_products (company_id, state);
CREATE INDEX idx_finished_products_quick_access ON indicolors.finished_products (quick_access);

-- 21.2 COMENTARIOS PRODUCTOS TERMINADOS
COMMENT ON TABLE indicolors.finished_products IS 'Catálogo de Productos Terminados (ej. Laminado mate), usados al configurar órdenes de producción';
COMMENT ON COLUMN indicolors.finished_products.finished_product_id IS 'Identificador único del producto terminado';
COMMENT ON COLUMN indicolors.finished_products.company_id IS 'Identificador de la empresa dueña del producto terminado';
COMMENT ON COLUMN indicolors.finished_products.name IS 'Nombre del producto terminado (ej. Laminado mate)';
COMMENT ON COLUMN indicolors.finished_products.min_cost IS 'Costo mínimo del producto terminado; NULL si no aplica';
COMMENT ON COLUMN indicolors.finished_products.value_per_cm2 IS 'Valor por cm² del producto terminado; 0 si no aplica';
COMMENT ON COLUMN indicolors.finished_products.quick_access IS 'True=Muestra el producto terminado en la barra de selección rápida al configurar una orden de producción';
COMMENT ON COLUMN indicolors.finished_products.applies_thousand_rate IS 'True=En producción el terminado se cobra con Tarifas por millar (tramos de tamaños buenos) en lugar de área × valor cm²';
COMMENT ON COLUMN indicolors.finished_products.state IS 'True=Activo, False=Inactivo';
COMMENT ON COLUMN indicolors.finished_products.creation_date IS 'Fecha de registro del producto terminado en el sistema';

-- 21.3 PERMISOS PRODUCTOS TERMINADOS
GRANT ALL PRIVILEGES ON TABLE indicolors.finished_products TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.finished_products TO indicolors_app;

-- ============================================
-- 22. CREAR TABLA PROCESOS DE ACABADO APLICADOS (formulario "Nueva operación de acabado")
-- ============================================
CREATE TABLE indicolors.finishing_processes (
    finishing_process_id CHARACTER VARYING(64)  NOT NULL DEFAULT gen_random_uuid()::text,
    company_id            CHARACTER VARYING(64)  NOT NULL,
    name                  CHARACTER VARYING(150) NOT NULL,
    min_cost              NUMERIC(12,2),
    value_per_cm2         NUMERIC(6,2)            NOT NULL DEFAULT 0,
    quick_access          BOOLEAN                 NOT NULL DEFAULT FALSE,
    applies_thousand_rate BOOLEAN                 NOT NULL DEFAULT FALSE,
    state                 BOOLEAN                 NOT NULL DEFAULT TRUE,
    creation_date         DATE                    NOT NULL DEFAULT CURRENT_DATE,
    CONSTRAINT finishing_processes_pkey PRIMARY KEY (finishing_process_id),
    CONSTRAINT finishing_processes_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT finishing_processes_name_company_unique UNIQUE (company_id, name),
    CONSTRAINT finishing_processes_min_cost_check
        CHECK (min_cost IS NULL OR min_cost >= 0),
    CONSTRAINT finishing_processes_value_per_cm2_check
        CHECK (value_per_cm2 >= 0 AND value_per_cm2 <= 9999)
);

-- 22.1 ÍNDICES PROCESOS DE ACABADO APLICADOS
CREATE INDEX idx_finishing_processes_company_id ON indicolors.finishing_processes (company_id);
CREATE INDEX idx_finishing_processes_name ON indicolors.finishing_processes (name);
CREATE INDEX idx_finishing_processes_state ON indicolors.finishing_processes (state);
CREATE INDEX idx_finishing_processes_company_state ON indicolors.finishing_processes (company_id, state);
CREATE INDEX idx_finishing_processes_quick_access ON indicolors.finishing_processes (quick_access);

-- 22.2 COMENTARIOS PROCESOS DE ACABADO APLICADOS
COMMENT ON TABLE indicolors.finishing_processes IS 'Catálogo de Procesos de Acabado Aplicados (ej. Plegar, Embolsar), usados al configurar órdenes de producción';
COMMENT ON COLUMN indicolors.finishing_processes.finishing_process_id IS 'Identificador único del proceso de acabado aplicado';
COMMENT ON COLUMN indicolors.finishing_processes.company_id IS 'Identificador de la empresa dueña del proceso de acabado aplicado';
COMMENT ON COLUMN indicolors.finishing_processes.name IS 'Nombre del proceso de acabado aplicado (ej. Plegar, Embolsar)';
COMMENT ON COLUMN indicolors.finishing_processes.min_cost IS 'Costo mínimo del proceso de acabado aplicado; NULL si no aplica';
COMMENT ON COLUMN indicolors.finishing_processes.value_per_cm2 IS 'Valor por cm² del proceso de acabado aplicado; 0 si no aplica';
COMMENT ON COLUMN indicolors.finishing_processes.quick_access IS 'True=Muestra el proceso de acabado aplicado en la barra de selección rápida al configurar una orden de producción';
COMMENT ON COLUMN indicolors.finishing_processes.applies_thousand_rate IS 'True=En producción el acabado se cobra con Tarifas por millar (tramos de tamaños buenos) en lugar de área × valor cm²';
COMMENT ON COLUMN indicolors.finishing_processes.state IS 'True=Activo, False=Inactivo';
COMMENT ON COLUMN indicolors.finishing_processes.creation_date IS 'Fecha de registro del proceso de acabado aplicado en el sistema';

-- 22.3 PERMISOS PROCESOS DE ACABADO APLICADOS
GRANT ALL PRIVILEGES ON TABLE indicolors.finishing_processes TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.finishing_processes TO indicolors_app;

-- ============================================
-- 22.4 CREAR TABLA HISTORIAL DE CONVERSIONES RGB → CMYK
-- ============================================
CREATE TABLE indicolors.conversion_history (
    conversion_history_id CHARACTER VARYING(64)  NOT NULL,
    original_file_name    CHARACTER VARYING(255) NOT NULL,
    original_size_bytes   BIGINT                 NOT NULL,
    final_size_bytes      BIGINT                 NOT NULL,
    rendering_intent      CHARACTER VARYING(40)  NOT NULL,
    icc_profile_used      CHARACTER VARYING(120),
    conversion_date       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    duration_ms           BIGINT                 NOT NULL,
    user_id               CHARACTER VARYING(64),
    mime_type             CHARACTER VARYING(120),
    CONSTRAINT conversion_history_pkey PRIMARY KEY (conversion_history_id),
    CONSTRAINT conversion_history_sizes_check
        CHECK (original_size_bytes >= 0 AND final_size_bytes >= 0),
    CONSTRAINT conversion_history_duration_check
        CHECK (duration_ms >= 0),
    CONSTRAINT conversion_history_intent_check
        CHECK (rendering_intent IN ('PERCEPTUAL', 'RELATIVE_COLORIMETRIC'))
);

CREATE INDEX idx_conversion_history_user_id ON indicolors.conversion_history (user_id);
CREATE INDEX idx_conversion_history_conversion_date ON indicolors.conversion_history (conversion_date DESC);
CREATE INDEX idx_conversion_history_intent ON indicolors.conversion_history (rendering_intent);

COMMENT ON TABLE indicolors.conversion_history IS 'Metadatos de conversiones de color RGB→CMYK (el binario no se persiste)';
COMMENT ON COLUMN indicolors.conversion_history.conversion_history_id IS 'Identificador único de la conversión';
COMMENT ON COLUMN indicolors.conversion_history.original_file_name IS 'Nombre del archivo original subido';
COMMENT ON COLUMN indicolors.conversion_history.original_size_bytes IS 'Tamaño en bytes del archivo de entrada';
COMMENT ON COLUMN indicolors.conversion_history.final_size_bytes IS 'Tamaño en bytes del archivo CMYK (suele ser mayor por 4 canales)';
COMMENT ON COLUMN indicolors.conversion_history.rendering_intent IS 'Intent ICC: PERCEPTUAL o RELATIVE_COLORIMETRIC';
COMMENT ON COLUMN indicolors.conversion_history.icc_profile_used IS 'Nombre del perfil ICC de destino usado';
COMMENT ON COLUMN indicolors.conversion_history.conversion_date IS 'Fecha/hora UTC de la conversión';
COMMENT ON COLUMN indicolors.conversion_history.duration_ms IS 'Duración del procesamiento en milisegundos';
COMMENT ON COLUMN indicolors.conversion_history.user_id IS 'Usuario autenticado (subject del JWT), si aplica';
COMMENT ON COLUMN indicolors.conversion_history.mime_type IS 'MIME type declarado en la petición';

GRANT ALL PRIVILEGES ON TABLE indicolors.conversion_history TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.conversion_history TO indicolors_app;

-- ============================================
-- 22.5 CREAR TABLA HISTORIAL DE ESTIMACIONES DE TINTA
-- ============================================
CREATE TABLE indicolors.ink_estimate_history (
    ink_estimate_history_id CHARACTER VARYING(64)   NOT NULL,
    original_file_name      CHARACTER VARYING(255) NOT NULL,
    original_size_bytes     BIGINT                  NOT NULL,
    mime_type               CHARACTER VARYING(120),
    width_cm                NUMERIC(12, 4)          NOT NULL,
    height_cm               NUMERIC(12, 4)          NOT NULL,
    sheet_count             INTEGER                 NOT NULL,
    dpi                     INTEGER                 NOT NULL,
    grams_per_cm2           NUMERIC(16, 10)         NOT NULL,
    process_grams_order     NUMERIC(18, 6)          NOT NULL,
    spot_grams_order        NUMERIC(18, 6)          NOT NULL,
    total_grams_order       NUMERIC(18, 6)          NOT NULL,
    spot_count              INTEGER                 NOT NULL DEFAULT 0,
    icc_profile_used        CHARACTER VARYING(120),
    estimate_date           TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    duration_ms             BIGINT                  NOT NULL,
    user_id                 CHARACTER VARYING(64),
    CONSTRAINT ink_estimate_history_pkey PRIMARY KEY (ink_estimate_history_id),
    CONSTRAINT ink_estimate_history_sizes_check
        CHECK (original_size_bytes >= 0),
    CONSTRAINT ink_estimate_history_dims_check
        CHECK (width_cm > 0 AND height_cm > 0),
    CONSTRAINT ink_estimate_history_sheets_check
        CHECK (sheet_count > 0),
    CONSTRAINT ink_estimate_history_dpi_check
        CHECK (dpi > 0),
    CONSTRAINT ink_estimate_history_duration_check
        CHECK (duration_ms >= 0)
);

CREATE INDEX idx_ink_estimate_history_user_id ON indicolors.ink_estimate_history (user_id);
CREATE INDEX idx_ink_estimate_history_estimate_date ON indicolors.ink_estimate_history (estimate_date DESC);

COMMENT ON TABLE indicolors.ink_estimate_history IS 'Metadatos de estimaciones de consumo de tinta (el binario no se persiste)';

GRANT ALL PRIVILEGES ON TABLE indicolors.ink_estimate_history TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.ink_estimate_history TO indicolors_app;

-- ============================================
-- 23. CREAR TABLA DESPIECES (formulario "Nuevo despiece")
-- ============================================
CREATE TABLE indicolors.cut_layouts (
    cut_layout_id     CHARACTER VARYING(64)  NOT NULL DEFAULT gen_random_uuid()::text,
    company_id        CHARACTER VARYING(64)  NOT NULL,
    name              CHARACTER VARYING(150) NOT NULL,
    width             NUMERIC(10,2)           NOT NULL,
    height            NUMERIC(10,2)           NOT NULL,
    unit              CHARACTER VARYING(10)   NOT NULL DEFAULT 'cm',
    pieces_per_sheet  INTEGER                 NOT NULL,
    cut_value         NUMERIC(12,2),
    state             BOOLEAN                 NOT NULL DEFAULT TRUE,
    creation_date     DATE                    NOT NULL DEFAULT CURRENT_DATE,
    CONSTRAINT cut_layouts_pkey PRIMARY KEY (cut_layout_id),
    CONSTRAINT cut_layouts_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT cut_layouts_name_company_unique UNIQUE (company_id, name),
    CONSTRAINT cut_layouts_width_check CHECK (width > 0),
    CONSTRAINT cut_layouts_height_check CHECK (height > 0),
    CONSTRAINT cut_layouts_pieces_per_sheet_check CHECK (pieces_per_sheet > 0),
    CONSTRAINT cut_layouts_unit_check CHECK (unit IN ('cm', 'mm', 'in')),
    CONSTRAINT cut_layouts_cut_value_check
        CHECK (cut_value IS NULL OR cut_value >= 0)
);

-- 23.1 ÍNDICES DESPIECES
CREATE INDEX idx_cut_layouts_company_id ON indicolors.cut_layouts (company_id);
CREATE INDEX idx_cut_layouts_name ON indicolors.cut_layouts (name);
CREATE INDEX idx_cut_layouts_state ON indicolors.cut_layouts (state);
CREATE INDEX idx_cut_layouts_company_state ON indicolors.cut_layouts (company_id, state);

-- 23.2 COMENTARIOS DESPIECES
COMMENT ON TABLE indicolors.cut_layouts IS 'Catálogo de Despieces / diseños de corte (ej. Etiqueta 10x5 cm), usados para calcular piezas por pliego al configurar órdenes de producción';
COMMENT ON COLUMN indicolors.cut_layouts.cut_layout_id IS 'Identificador único del despiece';
COMMENT ON COLUMN indicolors.cut_layouts.company_id IS 'Identificador de la empresa dueña del despiece';
COMMENT ON COLUMN indicolors.cut_layouts.name IS 'Nombre del despiece (ej. Etiqueta); sin medidas, se muestran aparte';
COMMENT ON COLUMN indicolors.cut_layouts.width IS 'Ancho de la pieza';
COMMENT ON COLUMN indicolors.cut_layouts.height IS 'Alto de la pieza';
COMMENT ON COLUMN indicolors.cut_layouts.unit IS 'Unidad de medida del ancho/alto: cm, mm o in';
COMMENT ON COLUMN indicolors.cut_layouts.pieces_per_sheet IS 'Cantidad de piezas que caben en un pliego';
COMMENT ON COLUMN indicolors.cut_layouts.cut_value IS 'Precio/tarifa de corte del despiece (por pliego); NULL si no aplica';
COMMENT ON COLUMN indicolors.cut_layouts.state IS 'True=Activo, False=Inactivo';
COMMENT ON COLUMN indicolors.cut_layouts.creation_date IS 'Fecha de registro del despiece en el sistema';

-- 23.3 PERMISOS DESPIECES
GRANT ALL PRIVILEGES ON TABLE indicolors.cut_layouts TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.cut_layouts TO indicolors_app;

-- ============================================
-- 24. CREAR TABLA PROVEEDORES (formulario "Nuevo proveedor")
-- ============================================
CREATE TABLE indicolors.suppliers (
    supplier_id    CHARACTER VARYING(64)  NOT NULL DEFAULT gen_random_uuid()::text,
    company_id     CHARACTER VARYING(64)  NOT NULL,
    name           CHARACTER VARYING(200) NOT NULL,
    document_type  CHARACTER VARYING(20),
    identification CHARACTER VARYING(32),
    department     CHARACTER VARYING(100) NOT NULL,
    city           CHARACTER VARYING(120) NOT NULL,
    address        CHARACTER VARYING(255),
    phone          CHARACTER VARYING(32),
    email          CHARACTER VARYING(320),
    contact_person CHARACTER VARYING(200),
    state          BOOLEAN                NOT NULL DEFAULT TRUE,
    creation_date  DATE                   NOT NULL DEFAULT CURRENT_DATE,
    CONSTRAINT suppliers_pkey PRIMARY KEY (supplier_id),
    CONSTRAINT suppliers_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT suppliers_document_type_check
        CHECK (document_type IS NULL OR document_type IN ('CC', 'CE', 'TI', 'PA', 'NIT')),
    CONSTRAINT suppliers_email_check
        CHECK (email IS NULL OR email ~* '^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$')
);

CREATE INDEX idx_suppliers_company_id ON indicolors.suppliers (company_id);
CREATE INDEX idx_suppliers_name ON indicolors.suppliers (name);
CREATE INDEX idx_suppliers_identification ON indicolors.suppliers (identification);
CREATE INDEX idx_suppliers_document ON indicolors.suppliers (document_type, identification);
CREATE INDEX idx_suppliers_department_city ON indicolors.suppliers (department, city);
CREATE INDEX idx_suppliers_state ON indicolors.suppliers (state);
CREATE INDEX idx_suppliers_company_state ON indicolors.suppliers (company_id, state);

COMMENT ON TABLE indicolors.suppliers IS 'Tabla de proveedores registrados por cada compañía (formulario Nuevo proveedor)';
COMMENT ON COLUMN indicolors.suppliers.supplier_id IS 'Identificador único del proveedor';
COMMENT ON COLUMN indicolors.suppliers.company_id IS 'Identificador de la empresa dueña del registro del proveedor';
COMMENT ON COLUMN indicolors.suppliers.name IS 'Nombre o razón social del proveedor';
COMMENT ON COLUMN indicolors.suppliers.document_type IS 'Tipo de documento del proveedor: CC, CE, TI, PA, NIT';
COMMENT ON COLUMN indicolors.suppliers.identification IS 'Número de documento (NIT o cédula) del proveedor';
COMMENT ON COLUMN indicolors.suppliers.department IS 'Departamento de ubicación del proveedor';
COMMENT ON COLUMN indicolors.suppliers.city IS 'Ciudad/municipio de ubicación del proveedor';
COMMENT ON COLUMN indicolors.suppliers.address IS 'Dirección del proveedor (calle, barrio, referencia)';
COMMENT ON COLUMN indicolors.suppliers.phone IS 'Teléfono de contacto del proveedor';
COMMENT ON COLUMN indicolors.suppliers.email IS 'Correo electrónico de contacto del proveedor';
COMMENT ON COLUMN indicolors.suppliers.contact_person IS 'Nombre de la persona de contacto principal del proveedor';
COMMENT ON COLUMN indicolors.suppliers.state IS 'True=Activo, False=Inactivo';
COMMENT ON COLUMN indicolors.suppliers.creation_date IS 'Fecha de registro del proveedor en el sistema';

GRANT ALL PRIVILEGES ON TABLE indicolors.suppliers TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.suppliers TO indicolors_app;

-- ============================================================================
-- 25. PAPERS (catálogo: material + formato + política remanentes + precios + despieces + stock)
--     Política remanentes: accepts_remnants, min_remnant_width/height/unit (guia UI).
--     Equivale a Flyway V20–V24 (+ remanentes V55). Una tabla por archivo; DDL completo aquí.
-- ============================================================================
CREATE TABLE indicolors.papers (
    paper_id             CHARACTER VARYING(64)  NOT NULL DEFAULT gen_random_uuid()::text,
    company_id           CHARACTER VARYING(64)  NOT NULL,
    name                 CHARACTER VARYING(150) NOT NULL,
    paper_type_id        CHARACTER VARYING(64),
    grammage             NUMERIC(6,2),
    width                NUMERIC(10,2)          NOT NULL,
    height               NUMERIC(10,2)          NOT NULL,
    unit                 CHARACTER VARYING(10)  NOT NULL DEFAULT 'cm',
    is_coated            BOOLEAN                NOT NULL DEFAULT FALSE,
    accepts_remnants     BOOLEAN                NOT NULL DEFAULT FALSE,
    min_remnant_width    NUMERIC(10,2),
    min_remnant_height   NUMERIC(10,2),
    min_remnant_unit     CHARACTER VARYING(10),
    state                BOOLEAN                NOT NULL DEFAULT TRUE,
    creation_date        DATE                   NOT NULL DEFAULT CURRENT_DATE,
    updated_at           TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    CONSTRAINT papers_pkey PRIMARY KEY (paper_id),
    CONSTRAINT papers_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT papers_grammage_check
        CHECK (grammage IS NULL OR grammage > 0),
    CONSTRAINT papers_width_check CHECK (width > 0),
    CONSTRAINT papers_height_check CHECK (height > 0),
    CONSTRAINT papers_unit_check CHECK (unit IN ('cm', 'mm', 'in')),
    CONSTRAINT papers_min_remnant_unit_check
        CHECK (min_remnant_unit IS NULL OR min_remnant_unit IN ('cm', 'mm', 'in')),
    CONSTRAINT papers_remnant_policy_check CHECK (
        (accepts_remnants = FALSE
            AND min_remnant_width IS NULL
            AND min_remnant_height IS NULL
            AND min_remnant_unit IS NULL)
        OR
        (accepts_remnants = TRUE
            AND min_remnant_width IS NOT NULL
            AND min_remnant_height IS NOT NULL
            AND min_remnant_unit IS NOT NULL
            AND min_remnant_width > 0
            AND min_remnant_height > 0)
    ),
    CONSTRAINT papers_company_name_grammage_format_unique
        UNIQUE NULLS NOT DISTINCT (company_id, name, grammage, width, height, unit)
);

CREATE INDEX idx_papers_company_id ON indicolors.papers (company_id);
CREATE INDEX idx_papers_name ON indicolors.papers (name);
CREATE INDEX idx_papers_state ON indicolors.papers (state);
CREATE INDEX idx_papers_company_state ON indicolors.papers (company_id, state);
CREATE INDEX idx_papers_is_coated ON indicolors.papers (is_coated);
CREATE INDEX idx_papers_company_accepts_remnants ON indicolors.papers (company_id, accepts_remnants);
CREATE INDEX idx_papers_paper_type_id ON indicolors.papers (paper_type_id);

COMMENT ON TABLE indicolors.papers IS 'Catalogo de papeles por compania: tipo, gramaje, formato (width x height x unit), esmaltado, politica de remanentes y estado';
COMMENT ON COLUMN indicolors.papers.paper_id IS 'Identificador unico del papel';
COMMENT ON COLUMN indicolors.papers.company_id IS 'Identificador de la empresa duena del papel';
COMMENT ON COLUMN indicolors.papers.name IS 'Tipo o nombre comercial del papel (ej. Bond, Couche)';
COMMENT ON COLUMN indicolors.papers.paper_type_id IS 'Tipo de papel (FK paper_types, se agrega en la migración de paper_types). NULL en papeles sin tipo asignado';
COMMENT ON COLUMN indicolors.papers.grammage IS 'Gramaje en g por m2; NULL si aun no se conoce';
COMMENT ON COLUMN indicolors.papers.width IS 'Ancho del formato o pliego de compra';
COMMENT ON COLUMN indicolors.papers.height IS 'Alto del formato o pliego de compra';
COMMENT ON COLUMN indicolors.papers.unit IS 'Unidad de medida del pliego de compra: cm, mm o in';
COMMENT ON COLUMN indicolors.papers.is_coated IS 'True=papel esmaltado o estucado';
COMMENT ON COLUMN indicolors.papers.accepts_remnants IS 'True=papel candidable a remanentes (guia UI; el API de remanentes no bloquea)';
COMMENT ON COLUMN indicolors.papers.min_remnant_width IS 'Ancho minimo sugerido de remanente; obligatorio si accepts_remnants';
COMMENT ON COLUMN indicolors.papers.min_remnant_height IS 'Alto minimo sugerido de remanente; obligatorio si accepts_remnants';
COMMENT ON COLUMN indicolors.papers.min_remnant_unit IS 'Unidad de las medidas minimas de remanente: cm, mm o in; obligatoria si accepts_remnants';
COMMENT ON COLUMN indicolors.papers.state IS 'True=Activo, False=Inactivo';
COMMENT ON COLUMN indicolors.papers.creation_date IS 'Fecha de registro del papel en el sistema';
COMMENT ON COLUMN indicolors.papers.updated_at IS 'Fecha y hora de la ultima actualizacion del registro';

GRANT ALL PRIVILEGES ON TABLE indicolors.papers TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.papers TO indicolors_app;


-- ============================================================================
-- 25.1 PAPER_SUPPLIER_PRICES
-- ============================================================================
CREATE TABLE indicolors.paper_supplier_prices (
    paper_supplier_price_id CHARACTER VARYING(64)       NOT NULL DEFAULT gen_random_uuid()::text,
    company_id              CHARACTER VARYING(64)       NOT NULL,
    paper_id                CHARACTER VARYING(64)       NOT NULL,
    supplier_id             CHARACTER VARYING(64)       NOT NULL,
    sheet_value             NUMERIC(12,2)               NOT NULL,
    package_unit            INTEGER                     NOT NULL,
    freight_per_sheet       NUMERIC(12,2)               NOT NULL DEFAULT 0,
    min_purchase_sheets     INTEGER,
    payment_days            INTEGER,
    delivery_days           INTEGER,
    price_date              DATE                        NOT NULL DEFAULT CURRENT_DATE,
    preferred               BOOLEAN                     NOT NULL DEFAULT FALSE,
    state                   BOOLEAN                     NOT NULL DEFAULT TRUE,
    landed_cost_per_sheet   NUMERIC(12,2) GENERATED ALWAYS AS (sheet_value + freight_per_sheet) STORED,
    created_at              TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    updated_at              TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    CONSTRAINT paper_supplier_prices_pkey PRIMARY KEY (paper_supplier_price_id),
    CONSTRAINT paper_supplier_prices_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT paper_supplier_prices_paper_fk
        FOREIGN KEY (paper_id) REFERENCES indicolors.papers (paper_id) ON DELETE CASCADE,
    CONSTRAINT paper_supplier_prices_supplier_fk
        FOREIGN KEY (supplier_id) REFERENCES indicolors.suppliers (supplier_id),
    CONSTRAINT paper_supplier_prices_paper_supplier_unique UNIQUE (paper_id, supplier_id),
    CONSTRAINT paper_supplier_prices_sheet_value_check CHECK (sheet_value > 0),
    CONSTRAINT paper_supplier_prices_package_unit_check CHECK (package_unit > 0),
    CONSTRAINT paper_supplier_prices_freight_check CHECK (freight_per_sheet >= 0),
    CONSTRAINT paper_supplier_prices_min_purchase_sheets_check
        CHECK (min_purchase_sheets IS NULL OR min_purchase_sheets > 0),
    CONSTRAINT paper_supplier_prices_payment_days_check
        CHECK (payment_days IS NULL OR payment_days >= 0),
    CONSTRAINT paper_supplier_prices_delivery_days_check
        CHECK (delivery_days IS NULL OR delivery_days >= 0)
);

CREATE INDEX idx_paper_supplier_prices_company_id ON indicolors.paper_supplier_prices (company_id);
CREATE INDEX idx_paper_supplier_prices_paper_id ON indicolors.paper_supplier_prices (paper_id);
CREATE INDEX idx_paper_supplier_prices_supplier_id ON indicolors.paper_supplier_prices (supplier_id);
CREATE INDEX idx_paper_supplier_prices_state ON indicolors.paper_supplier_prices (state);
CREATE UNIQUE INDEX idx_paper_supplier_prices_preferred_unique
    ON indicolors.paper_supplier_prices (paper_id)
    WHERE preferred = TRUE;

COMMENT ON TABLE indicolors.paper_supplier_prices IS 'Precio vigente por papel y proveedor. El esmaltado vive en papers, no aquí';
COMMENT ON COLUMN indicolors.paper_supplier_prices.paper_supplier_price_id IS 'Identificador único del precio';
COMMENT ON COLUMN indicolors.paper_supplier_prices.paper_id IS 'Papel del catálogo (FK a papers)';
COMMENT ON COLUMN indicolors.paper_supplier_prices.supplier_id IS 'Proveedor (FK a suppliers)';
COMMENT ON COLUMN indicolors.paper_supplier_prices.sheet_value IS 'Precio por pliego';
COMMENT ON COLUMN indicolors.paper_supplier_prices.package_unit IS 'Cantidad de hojas/pliegos por unidad de empaque de este proveedor';
COMMENT ON COLUMN indicolors.paper_supplier_prices.freight_per_sheet IS 'Flete por pliego; default 0';
COMMENT ON COLUMN indicolors.paper_supplier_prices.min_purchase_sheets IS 'Mínimo de pliegos de compra; NULL si no aplica';
COMMENT ON COLUMN indicolors.paper_supplier_prices.payment_days IS 'Plazo de pago en días';
COMMENT ON COLUMN indicolors.paper_supplier_prices.delivery_days IS 'Días de entrega estimados';
COMMENT ON COLUMN indicolors.paper_supplier_prices.price_date IS 'Fecha de vigencia del precio';
COMMENT ON COLUMN indicolors.paper_supplier_prices.preferred IS 'True=proveedor preferido (solo uno activo por papel)';
COMMENT ON COLUMN indicolors.paper_supplier_prices.state IS 'True=Activo, False=Inactivo';
COMMENT ON COLUMN indicolors.paper_supplier_prices.landed_cost_per_sheet IS 'sheet_value + freight_per_sheet (generada)';

GRANT ALL PRIVILEGES ON TABLE indicolors.paper_supplier_prices TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.paper_supplier_prices TO indicolors_app;


-- ============================================================================
-- 25.2 PAPER_PRICE_HISTORY (+ trigger)
-- ============================================================================
CREATE TABLE indicolors.paper_price_history (
    paper_price_history_id CHARACTER VARYING(64)       NOT NULL DEFAULT gen_random_uuid()::text,
    company_id             CHARACTER VARYING(64)       NOT NULL,
    paper_id               CHARACTER VARYING(64)       NOT NULL,
    supplier_id            CHARACTER VARYING(64)       NOT NULL,
    sheet_value            NUMERIC(12,2)               NOT NULL,
    package_unit           INTEGER                     NOT NULL,
    freight_per_sheet      NUMERIC(12,2)               NOT NULL,
    min_purchase_sheets    INTEGER,
    payment_days           INTEGER,
    delivery_days          INTEGER,
    price_date             DATE                        NOT NULL,
    preferred              BOOLEAN                     NOT NULL,
    state                  BOOLEAN                     NOT NULL,
    effective_from         TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    changed_by             CHARACTER VARYING(64),
    CONSTRAINT paper_price_history_pkey PRIMARY KEY (paper_price_history_id),
    CONSTRAINT paper_price_history_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT paper_price_history_paper_fk
        FOREIGN KEY (paper_id) REFERENCES indicolors.papers (paper_id) ON DELETE CASCADE,
    CONSTRAINT paper_price_history_supplier_fk
        FOREIGN KEY (supplier_id) REFERENCES indicolors.suppliers (supplier_id),
    CONSTRAINT paper_price_history_changed_by_fk
        FOREIGN KEY (changed_by) REFERENCES indicolors.users (user_id)
);

CREATE INDEX idx_paper_price_history_company_id ON indicolors.paper_price_history (company_id);
CREATE INDEX idx_paper_price_history_paper_supplier_from
    ON indicolors.paper_price_history (paper_id, supplier_id, effective_from DESC);

COMMENT ON TABLE indicolors.paper_price_history IS 'Auditoría append-only de precios de papel por proveedor';
COMMENT ON COLUMN indicolors.paper_price_history.paper_price_history_id IS 'Identificador único del snapshot histórico';
COMMENT ON COLUMN indicolors.paper_price_history.paper_id IS 'Papel al que pertenecía el precio';
COMMENT ON COLUMN indicolors.paper_price_history.supplier_id IS 'Proveedor del snapshot';
COMMENT ON COLUMN indicolors.paper_price_history.package_unit IS 'Unidad de empaque (pliegos) del snapshot';
COMMENT ON COLUMN indicolors.paper_price_history.effective_from IS 'Fecha y hora desde la que aplica este snapshot';
COMMENT ON COLUMN indicolors.paper_price_history.changed_by IS 'Usuario que generó el cambio; NULL si fue proceso automático';

GRANT ALL PRIVILEGES ON TABLE indicolors.paper_price_history TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.paper_price_history TO indicolors_app;

CREATE OR REPLACE FUNCTION indicolors.fn_log_paper_price_history()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    IF TG_OP = 'UPDATE'
       AND NEW.sheet_value IS NOT DISTINCT FROM OLD.sheet_value
       AND NEW.package_unit IS NOT DISTINCT FROM OLD.package_unit
       AND NEW.freight_per_sheet IS NOT DISTINCT FROM OLD.freight_per_sheet
       AND NEW.min_purchase_sheets IS NOT DISTINCT FROM OLD.min_purchase_sheets
       AND NEW.payment_days IS NOT DISTINCT FROM OLD.payment_days
       AND NEW.delivery_days IS NOT DISTINCT FROM OLD.delivery_days
       AND NEW.price_date IS NOT DISTINCT FROM OLD.price_date
       AND NEW.preferred IS NOT DISTINCT FROM OLD.preferred
       AND NEW.state IS NOT DISTINCT FROM OLD.state THEN
        RETURN NEW;
    END IF;

    INSERT INTO indicolors.paper_price_history (
        company_id, paper_id, supplier_id,
        sheet_value, package_unit, freight_per_sheet, min_purchase_sheets, payment_days, delivery_days,
        price_date, preferred, state, effective_from, changed_by
    ) VALUES (
        NEW.company_id, NEW.paper_id, NEW.supplier_id,
        NEW.sheet_value, NEW.package_unit, NEW.freight_per_sheet, NEW.min_purchase_sheets, NEW.payment_days, NEW.delivery_days,
        NEW.price_date, NEW.preferred, NEW.state, now(), NULL
    );
    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_paper_supplier_prices_log_history ON indicolors.paper_supplier_prices;
CREATE TRIGGER trg_paper_supplier_prices_log_history
    AFTER INSERT OR UPDATE ON indicolors.paper_supplier_prices
    FOR EACH ROW
    EXECUTE FUNCTION indicolors.fn_log_paper_price_history();

COMMENT ON FUNCTION indicolors.fn_log_paper_price_history() IS
    'Inserta un snapshot en paper_price_history al crear o actualizar un precio de papel';


-- ============================================================================
-- 25.3 PAPER_CUT_LAYOUTS
-- ============================================================================
CREATE TABLE indicolors.paper_cut_layouts (
    paper_cut_layout_id CHARACTER VARYING(64)  NOT NULL DEFAULT gen_random_uuid()::text,
    company_id          CHARACTER VARYING(64)  NOT NULL,
    paper_id            CHARACTER VARYING(64)  NOT NULL,
    cut_layout_id       CHARACTER VARYING(64)  NOT NULL,
    orientation         CHARACTER VARYING(16),
    waste_percentage    NUMERIC(5,2),
    note                TEXT,
    state               BOOLEAN                NOT NULL DEFAULT TRUE,
    created_at          TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    updated_at          TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    CONSTRAINT paper_cut_layouts_pkey PRIMARY KEY (paper_cut_layout_id),
    CONSTRAINT paper_cut_layouts_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT paper_cut_layouts_paper_fk
        FOREIGN KEY (paper_id) REFERENCES indicolors.papers (paper_id) ON DELETE CASCADE,
    CONSTRAINT paper_cut_layouts_cut_layout_fk
        FOREIGN KEY (cut_layout_id) REFERENCES indicolors.cut_layouts (cut_layout_id),
    CONSTRAINT paper_cut_layouts_paper_cut_unique UNIQUE (paper_id, cut_layout_id),
    CONSTRAINT paper_cut_layouts_orientation_check
        CHECK (orientation IS NULL OR orientation IN ('vertical', 'horizontal')),
    CONSTRAINT paper_cut_layouts_waste_percentage_check
        CHECK (waste_percentage IS NULL OR (waste_percentage >= 0 AND waste_percentage <= 100))
);

CREATE INDEX idx_paper_cut_layouts_company_id ON indicolors.paper_cut_layouts (company_id);
CREATE INDEX idx_paper_cut_layouts_paper_id ON indicolors.paper_cut_layouts (paper_id);
CREATE INDEX idx_paper_cut_layouts_cut_layout_id ON indicolors.paper_cut_layouts (cut_layout_id);
CREATE INDEX idx_paper_cut_layouts_state ON indicolors.paper_cut_layouts (state);

COMMENT ON TABLE indicolors.paper_cut_layouts IS 'Relación papel↔despiece (cut_layouts). waste_percentage es sugerencia de UI; el cálculo de OP usa company_waste_settings';
COMMENT ON COLUMN indicolors.paper_cut_layouts.paper_cut_layout_id IS 'Identificador único de la relación';
COMMENT ON COLUMN indicolors.paper_cut_layouts.paper_id IS 'Papel del catálogo (FK a papers)';
COMMENT ON COLUMN indicolors.paper_cut_layouts.cut_layout_id IS 'Despiece de catálogo (FK a cut_layouts)';
COMMENT ON COLUMN indicolors.paper_cut_layouts.orientation IS 'Orientación: vertical|horizontal';
COMMENT ON COLUMN indicolors.paper_cut_layouts.waste_percentage IS 'Sugerencia de desperdicio % para el formulario; no sustituye la merma de compañía en cálculo';
COMMENT ON COLUMN indicolors.paper_cut_layouts.note IS 'Observación libre';
COMMENT ON COLUMN indicolors.paper_cut_layouts.state IS 'True=Activo, False=Inactivo';

GRANT ALL PRIVILEGES ON TABLE indicolors.paper_cut_layouts TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.paper_cut_layouts TO indicolors_app;


-- ============================================================================
-- 25.4 PAPER_STOCK (lotes de pliegos; incluye state)
-- ============================================================================
CREATE TABLE indicolors.paper_stock (
    paper_stock_id     CHARACTER VARYING(64)       NOT NULL DEFAULT gen_random_uuid()::text,
    company_id         CHARACTER VARYING(64)       NOT NULL,
    paper_id           CHARACTER VARYING(64)       NOT NULL,
    quantity_initial   NUMERIC(12,2)               NOT NULL,
    quantity_available NUMERIC(12,2)               NOT NULL,
    unit_cost          NUMERIC(12,2)               NOT NULL,
    entry_date         DATE                        NOT NULL DEFAULT CURRENT_DATE,
    state              BOOLEAN                     NOT NULL DEFAULT TRUE,
    created_at         TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    updated_at         TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    CONSTRAINT paper_stock_pkey PRIMARY KEY (paper_stock_id),
    CONSTRAINT paper_stock_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT paper_stock_paper_fk
        FOREIGN KEY (paper_id) REFERENCES indicolors.papers (paper_id),
    CONSTRAINT paper_stock_quantity_initial_check CHECK (quantity_initial >= 0),
    CONSTRAINT paper_stock_quantity_available_check
        CHECK (quantity_available >= 0 AND quantity_available <= quantity_initial),
    CONSTRAINT paper_stock_unit_cost_check CHECK (unit_cost >= 0)
);

CREATE INDEX idx_paper_stock_company_id ON indicolors.paper_stock (company_id);
CREATE INDEX idx_paper_stock_paper_id ON indicolors.paper_stock (paper_id);
CREATE INDEX idx_paper_stock_company_state ON indicolors.paper_stock (company_id, state);

COMMENT ON TABLE indicolors.paper_stock IS 'Inventario propio de papel (lotes). Sin triggers de consumo automático todavía';
COMMENT ON COLUMN indicolors.paper_stock.paper_stock_id IS 'Identificador único del lote';
COMMENT ON COLUMN indicolors.paper_stock.paper_id IS 'Papel inventariado (FK a papers)';
COMMENT ON COLUMN indicolors.paper_stock.quantity_initial IS 'Cantidad inicial del lote al ingresar';
COMMENT ON COLUMN indicolors.paper_stock.quantity_available IS 'Cantidad disponible restante';
COMMENT ON COLUMN indicolors.paper_stock.unit_cost IS 'Costo unitario del pliego en este lote';
COMMENT ON COLUMN indicolors.paper_stock.entry_date IS 'Fecha de ingreso del lote';
COMMENT ON COLUMN indicolors.paper_stock.state IS 'True=activo/disponible, False=inactivo';

GRANT ALL PRIVILEGES ON TABLE indicolors.paper_stock TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.paper_stock TO indicolors_app;

-- ============================================
-- 26. CREAR TABLA TIPOS DE PLANCHA (formulario "Nuevo tipo de plancha")
-- ============================================
CREATE TABLE indicolors.plate_types (
    plate_type_id   CHARACTER VARYING(64)  NOT NULL DEFAULT gen_random_uuid()::text,
    company_id      CHARACTER VARYING(64)  NOT NULL,
    name            CHARACTER VARYING(150) NOT NULL,
    width           NUMERIC(10,2)           NOT NULL,
    height          NUMERIC(10,2)           NOT NULL,
    unit            CHARACTER VARYING(10)   NOT NULL DEFAULT 'cm',
    value           NUMERIC(12,2)           NOT NULL,
    state           BOOLEAN                 NOT NULL DEFAULT TRUE,
    creation_date   DATE                    NOT NULL DEFAULT CURRENT_DATE,
    CONSTRAINT plate_types_pkey PRIMARY KEY (plate_type_id),
    CONSTRAINT plate_types_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT plate_types_name_company_unique UNIQUE (company_id, name),
    CONSTRAINT plate_types_width_check CHECK (width > 0),
    CONSTRAINT plate_types_height_check CHECK (height > 0),
    CONSTRAINT plate_types_unit_check CHECK (unit IN ('cm', 'mm', 'in')),
    CONSTRAINT plate_types_value_check CHECK (value >= 0)
);

-- 26.1 ÍNDICES TIPOS DE PLANCHA
CREATE INDEX idx_plate_types_company_id ON indicolors.plate_types (company_id);
CREATE INDEX idx_plate_types_name ON indicolors.plate_types (name);
CREATE INDEX idx_plate_types_state ON indicolors.plate_types (state);
CREATE INDEX idx_plate_types_company_state ON indicolors.plate_types (company_id, state);

-- 26.2 COMENTARIOS TIPOS DE PLANCHA
COMMENT ON TABLE indicolors.plate_types IS 'Catálogo de Tipos de plancha, usados al configurar órdenes de producción';
COMMENT ON COLUMN indicolors.plate_types.plate_type_id IS 'Identificador único del tipo de plancha';
COMMENT ON COLUMN indicolors.plate_types.company_id IS 'Identificador de la empresa dueña del tipo de plancha';
COMMENT ON COLUMN indicolors.plate_types.name IS 'Nombre del tipo de plancha (ej. Plancha estándar)';
COMMENT ON COLUMN indicolors.plate_types.width IS 'Ancho de la plancha';
COMMENT ON COLUMN indicolors.plate_types.height IS 'Alto de la plancha';
COMMENT ON COLUMN indicolors.plate_types.unit IS 'Unidad de medida del ancho/alto: cm, mm o in';
COMMENT ON COLUMN indicolors.plate_types.value IS 'Valor de la plancha, en pesos colombianos (COP)';
COMMENT ON COLUMN indicolors.plate_types.state IS 'True=Activo, False=Inactivo';
COMMENT ON COLUMN indicolors.plate_types.creation_date IS 'Fecha de registro del tipo de plancha en el sistema';

-- 26.3 PERMISOS TIPOS DE PLANCHA
GRANT ALL PRIVILEGES ON TABLE indicolors.plate_types TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.plate_types TO indicolors_app;

-- 26.4 DATOS SEMILLA TIPOS DE PLANCHA (company-seed-001)
INSERT INTO indicolors.plate_types (
    plate_type_id, company_id, name, width, height, unit, value, state, creation_date
)
SELECT v.plate_type_id, v.company_id, v.name, v.width, v.height, v.unit, v.value, v.state, v.creation_date
FROM (VALUES
    ('plate-type-seed-001', 'company-seed-001', U&'Plancha est\00E1ndar', 70.00::numeric, 100.00::numeric, 'cm', 185000.00::numeric, TRUE, CURRENT_DATE),
    ('plate-type-seed-002', 'company-seed-001', 'Plancha media', 64.00::numeric, 90.00::numeric, 'cm', 152000.00::numeric, TRUE, CURRENT_DATE),
    ('plate-type-seed-003', 'company-seed-001', U&'Plancha peque\00F1a', 50.00::numeric, 70.00::numeric, 'cm', 98000.00::numeric, TRUE, CURRENT_DATE)
) AS v(plate_type_id, company_id, name, width, height, unit, value, state, creation_date)
WHERE NOT EXISTS (
    SELECT 1 FROM indicolors.plate_types p
    WHERE p.plate_type_id = v.plate_type_id
       OR (p.company_id = v.company_id AND lower(trim(p.name)) = lower(trim(v.name)))
);

-- ============================================
-- 27. CREAR TABLA PRECIOS DE MONTAJE (formulario "Nuevo precio de montaje")
-- ============================================
CREATE TABLE indicolors.assembly_prices (
    assembly_price_id CHARACTER VARYING(64)  NOT NULL DEFAULT gen_random_uuid()::text,
    company_id         CHARACTER VARYING(64)  NOT NULL,
    name               CHARACTER VARYING(150) NOT NULL,
    cost               NUMERIC(12,2)           NOT NULL,
    state              BOOLEAN                 NOT NULL DEFAULT TRUE,
    creation_date      DATE                    NOT NULL DEFAULT CURRENT_DATE,
    CONSTRAINT assembly_prices_pkey PRIMARY KEY (assembly_price_id),
    CONSTRAINT assembly_prices_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT assembly_prices_name_company_unique UNIQUE (company_id, name),
    CONSTRAINT assembly_prices_cost_check CHECK (cost >= 0)
);

-- 27.1 ÍNDICES PRECIOS DE MONTAJE
CREATE INDEX idx_assembly_prices_company_id ON indicolors.assembly_prices (company_id);
CREATE INDEX idx_assembly_prices_name ON indicolors.assembly_prices (name);
CREATE INDEX idx_assembly_prices_state ON indicolors.assembly_prices (state);
CREATE INDEX idx_assembly_prices_company_state ON indicolors.assembly_prices (company_id, state);

-- 27.2 COMENTARIOS PRECIOS DE MONTAJE
COMMENT ON TABLE indicolors.assembly_prices IS 'Catálogo de Precios de montaje (ej. Montaje estándar 4 tintas), usados al configurar órdenes de producción';
COMMENT ON COLUMN indicolors.assembly_prices.assembly_price_id IS 'Identificador único del precio de montaje';
COMMENT ON COLUMN indicolors.assembly_prices.company_id IS 'Identificador de la empresa dueña del precio de montaje';
COMMENT ON COLUMN indicolors.assembly_prices.name IS 'Nombre del precio de montaje (ej. Montaje estándar 4 tintas)';
COMMENT ON COLUMN indicolors.assembly_prices.cost IS 'Costo del montaje';
COMMENT ON COLUMN indicolors.assembly_prices.state IS 'True=Activo, False=Inactivo';
COMMENT ON COLUMN indicolors.assembly_prices.creation_date IS 'Fecha de registro del precio de montaje en el sistema';

-- 27.3 PERMISOS PRECIOS DE MONTAJE
GRANT ALL PRIVILEGES ON TABLE indicolors.assembly_prices TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.assembly_prices TO indicolors_app;

-- 27.4 DATOS SEMILLA PRECIOS DE MONTAJE (company-seed-001)
INSERT INTO indicolors.assembly_prices (
    assembly_price_id, company_id, name, cost, state, creation_date
)
SELECT v.assembly_price_id, v.company_id, v.name, v.cost, v.state, v.creation_date
FROM (VALUES
    ('assembly-price-seed-001', 'company-seed-001', U&'Montaje est\00E1ndar 4 tintas', 85000.00::numeric, TRUE, CURRENT_DATE),
    ('assembly-price-seed-002', 'company-seed-001', 'Montaje complejo 6 tintas', 125000.00::numeric, TRUE, CURRENT_DATE),
    ('assembly-price-seed-003', 'company-seed-001', U&'Montaje econ\00F3mico 2 tintas', 55000.00::numeric, TRUE, CURRENT_DATE)
) AS v(assembly_price_id, company_id, name, cost, state, creation_date)
WHERE NOT EXISTS (
    SELECT 1 FROM indicolors.assembly_prices a
    WHERE a.assembly_price_id = v.assembly_price_id
       OR (a.company_id = v.company_id AND lower(trim(a.name)) = lower(trim(v.name)))
);

-- ============================================
-- 28. CREAR TABLA TARIFAS POR MILLAR (formulario "Nueva tarifa por millar")
-- ============================================
CREATE TABLE indicolors.thousand_rates (
    thousand_rate_id     CHARACTER VARYING(64)  NOT NULL DEFAULT gen_random_uuid()::text,
    company_id           CHARACTER VARYING(64)  NOT NULL,
    name                 CHARACTER VARYING(150) NOT NULL,
    color_category       CHARACTER VARYING(50)  NOT NULL,
    thousand_unit        INTEGER                 NOT NULL DEFAULT 1000,
    price                NUMERIC(12,2)           NOT NULL,
    state                BOOLEAN                 NOT NULL DEFAULT TRUE,
    min_threshold_units  INTEGER                 NOT NULL,
    min_thousand         NUMERIC(10,2)           NOT NULL,
    decimal_threshold    NUMERIC(3,2)            NOT NULL,
    gripper_flip_price   NUMERIC(12,2),
    square_flip_price    NUMERIC(12,2),
    is_default           BOOLEAN                 NOT NULL DEFAULT FALSE,
    creation_date        DATE                    NOT NULL DEFAULT CURRENT_DATE,
    CONSTRAINT thousand_rates_pkey PRIMARY KEY (thousand_rate_id),
    CONSTRAINT thousand_rates_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT thousand_rates_name_company_unique UNIQUE (company_id, name),
    CONSTRAINT thousand_rates_thousand_unit_check CHECK (thousand_unit > 0),
    CONSTRAINT thousand_rates_price_check CHECK (price >= 0),
    CONSTRAINT thousand_rates_min_threshold_units_check CHECK (min_threshold_units > 0),
    CONSTRAINT thousand_rates_min_thousand_check CHECK (min_thousand > 0),
    CONSTRAINT thousand_rates_decimal_threshold_check CHECK (decimal_threshold >= 0 AND decimal_threshold <= 1),
    CONSTRAINT thousand_rates_gripper_flip_price_check CHECK (gripper_flip_price IS NULL OR gripper_flip_price >= 0),
    CONSTRAINT thousand_rates_square_flip_price_check CHECK (square_flip_price IS NULL OR square_flip_price >= 0)
);

-- 28.1 ÍNDICES TARIFAS POR MILLAR
CREATE INDEX idx_thousand_rates_company_id ON indicolors.thousand_rates (company_id);
CREATE INDEX idx_thousand_rates_name ON indicolors.thousand_rates (name);
CREATE INDEX idx_thousand_rates_state ON indicolors.thousand_rates (state);
CREATE INDEX idx_thousand_rates_company_state ON indicolors.thousand_rates (company_id, state);
CREATE INDEX idx_thousand_rates_color_category ON indicolors.thousand_rates (color_category);
CREATE UNIQUE INDEX idx_thousand_rates_one_default_per_company_color
    ON indicolors.thousand_rates (company_id, lower(trim(color_category)))
    WHERE is_default = TRUE;

-- 28.2 COMENTARIOS TARIFAS POR MILLAR
COMMENT ON TABLE indicolors.thousand_rates IS 'Catálogo de Tarifas por millar (ej. Color básico), con reglas de millar y volteo, usadas al configurar órdenes de producción';
COMMENT ON COLUMN indicolors.thousand_rates.thousand_rate_id IS 'Identificador único de la tarifa por millar';
COMMENT ON COLUMN indicolors.thousand_rates.company_id IS 'Identificador de la empresa dueña de la tarifa';
COMMENT ON COLUMN indicolors.thousand_rates.name IS 'Nombre de la tarifa (ej. Color básico)';
COMMENT ON COLUMN indicolors.thousand_rates.color_category IS 'Categoría de color de la tarifa (ej. 1 COLOR, 2 COLORES)';
COMMENT ON COLUMN indicolors.thousand_rates.thousand_unit IS 'Unidad de millar sobre la que se calcula la tarifa (por defecto 1000)';
COMMENT ON COLUMN indicolors.thousand_rates.price IS 'Precio de la tarifa por millar';
COMMENT ON COLUMN indicolors.thousand_rates.state IS 'True=Activo, False=Inactivo';
COMMENT ON COLUMN indicolors.thousand_rates.min_threshold_units IS 'Cantidad mínima en unidades para aplicar reglas de cobro por millar';
COMMENT ON COLUMN indicolors.thousand_rates.min_thousand IS 'Millar mínimo de venta asociado a la tarifa';
COMMENT ON COLUMN indicolors.thousand_rates.decimal_threshold IS 'Umbral decimal: si la parte decimal es mayor a este valor, sube al entero siguiente más cercano; en caso contrario, conserva solo la parte entera';
COMMENT ON COLUMN indicolors.thousand_rates.gripper_flip_price IS 'Precio por millar con volteo por pinza; NULL si no aplica';
COMMENT ON COLUMN indicolors.thousand_rates.square_flip_price IS 'Precio por millar con volteo por escuadra; NULL si no aplica';
COMMENT ON COLUMN indicolors.thousand_rates.is_default IS 'True=tarifa por defecto para la categoría/empresa; False=no';
COMMENT ON COLUMN indicolors.thousand_rates.creation_date IS 'Fecha de registro de la tarifa en el sistema';
COMMENT ON INDEX indicolors.idx_thousand_rates_one_default_per_company_color IS
    'Como máximo una tarifa por defecto por empresa y categoría de color';

-- 28.3 PERMISOS TARIFAS POR MILLAR
GRANT ALL PRIVILEGES ON TABLE indicolors.thousand_rates TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.thousand_rates TO indicolors_app;

-- 28.4 DATOS SEMILLA TARIFAS POR MILLAR (company-seed-001)
INSERT INTO indicolors.thousand_rates (
    thousand_rate_id,
    company_id,
    name,
    color_category,
    thousand_unit,
    price,
    state,
    min_threshold_units,
    min_thousand,
    decimal_threshold,
    gripper_flip_price,
    square_flip_price,
    is_default,
    creation_date
)
SELECT
    v.thousand_rate_id,
    v.company_id,
    v.name,
    v.color_category,
    v.thousand_unit,
    v.price,
    v.state,
    v.min_threshold_units,
    v.min_thousand,
    v.decimal_threshold,
    v.gripper_flip_price,
    v.square_flip_price,
    v.is_default,
    v.creation_date
FROM (VALUES
    (
        'thousand-rate-seed-001', 'company-seed-001', U&'Color b\00E1sico', 'basico',
        1000, 17500.00::numeric, TRUE, 600, 500.00::numeric, 0.20::numeric,
        20000.00::numeric, 20000.00::numeric, TRUE, CURRENT_DATE
    ),
    (
        'thousand-rate-seed-002', 'company-seed-001', 'Pantone', 'pantone',
        1000, 50000.00::numeric, TRUE, 600, 500.00::numeric, 0.20::numeric,
        70000.00::numeric, 70000.00::numeric, TRUE, CURRENT_DATE
    )
) AS v(
    thousand_rate_id, company_id, name, color_category,
    thousand_unit, price, state, min_threshold_units, min_thousand, decimal_threshold,
    gripper_flip_price, square_flip_price, is_default, creation_date
)
WHERE NOT EXISTS (
    SELECT 1 FROM indicolors.thousand_rates t
    WHERE t.thousand_rate_id = v.thousand_rate_id
       OR (t.company_id = v.company_id AND lower(trim(t.name)) = lower(trim(v.name)))
       OR (
           v.is_default = TRUE
           AND t.company_id = v.company_id
           AND lower(trim(t.color_category)) = lower(trim(v.color_category))
           AND t.is_default = TRUE
       )
);

-- ============================================
-- MÓDULO: ÓRDENES DE PRODUCCIÓN (production-orders)
-- Especificaciones + Preprensa + Corte de papel + Impresión + Terminados + Acabados + Cobro
-- ============================================

-- ============================================
-- 29. CREAR TABLA ÓRDENES DE PRODUCCIÓN (núcleo: Especificaciones + control)
-- ============================================
CREATE TABLE indicolors.production_orders (
    production_order_id              CHARACTER VARYING(64)       NOT NULL DEFAULT gen_random_uuid()::text,
    company_id                       CHARACTER VARYING(64)       NOT NULL,
    order_number                     CHARACTER VARYING(20)       NOT NULL,
    version                          BIGINT                      NOT NULL DEFAULT 0,

    -- Especificaciones
    client_id                        CHARACTER VARYING(64)       NOT NULL,
    work_name                        CHARACTER VARYING(150)      NOT NULL,
    seller_id                        CHARACTER VARYING(64),
    order_date                       DATE                        NOT NULL DEFAULT CURRENT_DATE,
    requested_quantity               INTEGER                     NOT NULL,
    proposal_quantity_1              INTEGER,
    proposal_quantity_2              INTEGER,
    specifications_completed_at      TIMESTAMP WITHOUT TIME ZONE,
    -- Medida final de la pieza terminada (mm), sin sangrado
    final_width_mm                   NUMERIC(10,2),
    final_height_mm                  NUMERIC(10,2),

    -- Progreso de pasos que no tienen tabla 1:1 propia
    cutting_completed_at             TIMESTAMP WITHOUT TIME ZONE,
    printing_completed_at            TIMESTAMP WITHOUT TIME ZONE,
    finished_products_completed_at   TIMESTAMP WITHOUT TIME ZONE,
    finishing_processes_completed_at TIMESTAMP WITHOUT TIME ZONE,

    -- Corte de papel (globales del paso, pocos campos, se quedan en el núcleo)
    client_supplies_paper_default    BOOLEAN,
    rounding_margin                  INTEGER                     DEFAULT 2,

    -- Posición de trabajo de la orden completa (1 = siguiente). La heredan todas las etapas.
    priority_rank                    INTEGER                     NOT NULL,

    -- Congela estimado/precio al aprobar (1er IN_PROGRESS*)
    estimates_frozen_at              TIMESTAMP WITHOUT TIME ZONE,

    status                           CHARACTER VARYING(30)       NOT NULL DEFAULT 'PENDING',
    state                            BOOLEAN                     NOT NULL DEFAULT TRUE,
    created_at                       TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    updated_at                       TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    created_by                       CHARACTER VARYING(64),
    updated_by                       CHARACTER VARYING(64),

    CONSTRAINT production_orders_pkey PRIMARY KEY (production_order_id),
    CONSTRAINT production_orders_order_number_company_unique UNIQUE (company_id, order_number),
    CONSTRAINT production_orders_company_fk FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT production_orders_client_fk FOREIGN KEY (client_id) REFERENCES indicolors.clients (client_id),
    CONSTRAINT production_orders_seller_fk FOREIGN KEY (seller_id) REFERENCES indicolors.sellers (seller_id),
    CONSTRAINT production_orders_requested_quantity_check CHECK (requested_quantity > 0),
    CONSTRAINT production_orders_priority_rank_check CHECK (priority_rank > 0),
    CONSTRAINT production_orders_final_size_check CHECK (
        -- Ambos o ninguno (órdenes antiguas sin medida).
        ((final_width_mm IS NULL) = (final_height_mm IS NULL))
        AND (final_width_mm IS NULL OR final_width_mm > 0)
        AND (final_height_mm IS NULL OR final_height_mm > 0)
    ),
    CONSTRAINT production_orders_status_check CHECK (status IN (
        'PENDING',
        'PAUSED',
        'UNDER_REVIEW',
        'IN_PROGRESS',
        'IN_PROGRESS_PREPRESS',
        'IN_PROGRESS_CUTTING',
        'IN_PROGRESS_PRINTING',
        'IN_PROGRESS_FINISHED_PRODUCTS',
        'IN_PROGRESS_FINISHING',
        'COMPLETED',
        'ANULADA'
    ))
);

CREATE INDEX idx_production_orders_company_id ON indicolors.production_orders (company_id);
CREATE INDEX idx_production_orders_client_id ON indicolors.production_orders (client_id);
CREATE INDEX idx_production_orders_status ON indicolors.production_orders (status);
CREATE INDEX idx_production_orders_company_state ON indicolors.production_orders (company_id, state);
CREATE INDEX idx_production_orders_seller_id ON indicolors.production_orders (seller_id);
CREATE INDEX idx_production_orders_company_priority
    ON indicolors.production_orders (company_id, state, priority_rank);

COMMENT ON TABLE indicolors.production_orders IS 'Núcleo de la Orden de Producción: Especificaciones y control de flujo. Preprensa y Cobro viven en tablas 1:1 separadas por tamaño (production_order_prepress_details, production_order_billing_details)';

COMMENT ON COLUMN indicolors.production_orders.production_order_id IS 'Identificador único de la Orden de Producción';
COMMENT ON COLUMN indicolors.production_orders.company_id IS 'Identificador de la empresa dueña de la Orden de Producción';
COMMENT ON COLUMN indicolors.production_orders.order_number IS 'Consecutivo corto de la OP por compañía (ej. OP-1, OP-42), generado por el backend; único por compañía';
COMMENT ON COLUMN indicolors.production_orders.version IS 'Control de concurrencia optimista';
COMMENT ON COLUMN indicolors.production_orders.client_id IS 'Identificador del cliente para el que se genera la Orden de Producción';
COMMENT ON COLUMN indicolors.production_orders.work_name IS 'Nombre del trabajo o pieza a producir';
COMMENT ON COLUMN indicolors.production_orders.seller_id IS 'Identificador del vendedor asociado a la Orden de Producción';
COMMENT ON COLUMN indicolors.production_orders.order_date IS 'Fecha de creación/registro de la Orden de Producción';
COMMENT ON COLUMN indicolors.production_orders.requested_quantity IS 'Cantidad solicitada por el cliente';
COMMENT ON COLUMN indicolors.production_orders.proposal_quantity_1 IS 'Cantidad alterna de propuesta 1 para comparativo de costeo (opcional)';
COMMENT ON COLUMN indicolors.production_orders.proposal_quantity_2 IS 'Cantidad alterna de propuesta 2 para comparativo de costeo (opcional)';
COMMENT ON COLUMN indicolors.production_orders.specifications_completed_at IS 'Fecha/hora en que se completó el paso de Especificaciones';
COMMENT ON COLUMN indicolors.production_orders.final_width_mm IS 'Especificaciones: ancho final de la pieza terminada (mm), sin sangrado. NULL en órdenes antiguas';
COMMENT ON COLUMN indicolors.production_orders.final_height_mm IS 'Especificaciones: alto final de la pieza terminada (mm), sin sangrado. NULL en órdenes antiguas';
COMMENT ON COLUMN indicolors.production_orders.cutting_completed_at IS 'Fecha/hora en que se completó el paso de Corte de papel';
COMMENT ON COLUMN indicolors.production_orders.printing_completed_at IS 'Fecha/hora en que se completó el paso de Impresión';
COMMENT ON COLUMN indicolors.production_orders.finished_products_completed_at IS 'Fecha/hora en que se completó el paso de Terminados';
COMMENT ON COLUMN indicolors.production_orders.finishing_processes_completed_at IS 'Fecha/hora en que se completó el paso de Acabados';
COMMENT ON COLUMN indicolors.production_orders.client_supplies_paper_default IS 'Valor por defecto del paso Corte de papel: True=el cliente suministra el papel';
COMMENT ON COLUMN indicolors.production_orders.rounding_margin IS 'Margen de redondeo aplicado en los cálculos del paso de Corte de papel';
COMMENT ON COLUMN indicolors.production_orders.priority_rank IS 'Posición de trabajo de la orden completa. 1 es la siguiente en todas las etapas. La define el administrador; el operador la consulta.';
COMMENT ON COLUMN indicolors.production_orders.estimates_frozen_at IS
    'Momento en que se congeló el baseline de costos/precio al pasar por primera vez a IN_PROGRESS*. '
    'NULL = cotización aún editable para comparación estimada.';
COMMENT ON COLUMN indicolors.production_orders.status IS
    'Estado de planta (wire canónico: PENDING|UNDER_REVIEW|PAUSED|IN_PROGRESS|IN_PROGRESS_*|COMPLETED|ANULADA). '
    'COMPLETED (Finalizada) cuando Estación cumple el cupo de todas las etapas '
    '(evento de planta, complete-if-ready o cierre administrativo). '
    'Aliases legacy en español (p. ej. «En Proceso Impresión») se aceptan en lectura de Estación '
    'y admin-close-stages los reescribe a IN_PROGRESS_*. '
    'ANULADA es el cierre/anulación de la OP (antes CANCELLED). '
    'Aliases de entrada temporal en API: CANCELLED, CANCELED, CANCELADA, ANULADO → ANULADA.';
COMMENT ON COLUMN indicolors.production_orders.state IS 'True=Activa, False=Borrador eliminado (baja lógica)';
COMMENT ON COLUMN indicolors.production_orders.created_at IS 'Fecha y hora de creación del registro';
COMMENT ON COLUMN indicolors.production_orders.updated_at IS 'Fecha y hora de la última actualización del registro';
COMMENT ON COLUMN indicolors.production_orders.created_by IS 'Identificador del usuario que creó la Orden de Producción';
COMMENT ON COLUMN indicolors.production_orders.updated_by IS 'Identificador del usuario que hizo la última actualización';

GRANT ALL PRIVILEGES ON TABLE indicolors.production_orders TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.production_orders TO indicolors_app;

-- ============================================
-- 28.1 TURNO POR ETAPA DE UNA ORDEN EN PROCESO
-- ============================================
CREATE TABLE indicolors.production_order_stage_priorities (
    stage_priority_id    CHARACTER VARYING(64)       NOT NULL DEFAULT gen_random_uuid()::text,
    company_id           CHARACTER VARYING(64)       NOT NULL,
    production_order_id  CHARACTER VARYING(64)       NOT NULL,
    stage_code           CHARACTER VARYING(32)       NOT NULL,
    priority_rank        INTEGER                     NOT NULL,
    created_at           TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    updated_at           TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    created_by           CHARACTER VARYING(64),
    updated_by           CHARACTER VARYING(64),

    CONSTRAINT production_order_stage_priorities_pkey PRIMARY KEY (stage_priority_id),
    CONSTRAINT production_order_stage_priorities_order_stage_unique
        UNIQUE (company_id, production_order_id, stage_code),
    CONSTRAINT production_order_stage_priorities_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT production_order_stage_priorities_order_fk
        FOREIGN KEY (production_order_id) REFERENCES indicolors.production_orders (production_order_id) ON DELETE CASCADE,
    CONSTRAINT production_order_stage_priorities_rank_check CHECK (priority_rank > 0),
    CONSTRAINT production_order_stage_priorities_stage_check CHECK (stage_code IN (
        'preprensa',
        'corte-papel',
        'impresion',
        'terminados',
        'acabados'
    ))
);

CREATE INDEX idx_production_order_stage_priorities_queue
    ON indicolors.production_order_stage_priorities (company_id, stage_code, priority_rank);

COMMENT ON TABLE indicolors.production_order_stage_priorities IS 'Turno de trabajo por etapa de una orden en proceso. 1 es la siguiente en esa estación.';
COMMENT ON COLUMN indicolors.production_order_stage_priorities.stage_code IS 'Etapa: preprensa, corte-papel, impresion, terminados o acabados.';
COMMENT ON COLUMN indicolors.production_order_stage_priorities.priority_rank IS 'Posición en la cola de esa etapa. 1 es la siguiente.';

GRANT ALL PRIVILEGES ON TABLE indicolors.production_order_stage_priorities TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.production_order_stage_priorities TO indicolors_app;

-- ============================================
-- 29.0 CREAR TABLA SECUENCIA DE NÚMEROS DE OP (consecutivo atómico por empresa)
-- ============================================
CREATE TABLE indicolors.production_order_number_sequences (
    company_id  CHARACTER VARYING(64) NOT NULL,
    last_value  BIGINT                NOT NULL,
    CONSTRAINT production_order_number_sequences_pkey PRIMARY KEY (company_id),
    CONSTRAINT production_order_number_sequences_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT production_order_number_sequences_last_value_check CHECK (last_value >= 0)
);

COMMENT ON TABLE indicolors.production_order_number_sequences IS
    'Último consecutivo de order_number emitido por compañía; se incrementa de forma atómica al crear una OP';
COMMENT ON COLUMN indicolors.production_order_number_sequences.company_id IS
    'Identificador de la empresa dueña del contador';
COMMENT ON COLUMN indicolors.production_order_number_sequences.last_value IS
    'Último número asignado (el order_number expuesto es OP-{last_value})';

GRANT ALL PRIVILEGES ON TABLE indicolors.production_order_number_sequences TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.production_order_number_sequences TO indicolors_app;

-- ============================================
-- 29.1 CREAR TABLA DETALLE DE PREPRENSA (1:1 con production_orders)
-- ============================================
CREATE TABLE indicolors.production_order_prepress_details (
    production_order_id      CHARACTER VARYING(64)       NOT NULL,  -- mismo id que production_orders (1:1)
    company_id               CHARACTER VARYING(64)       NOT NULL,

    is_new_design            BOOLEAN,
    design_name              CHARACTER VARYING(150),
    existing_design_order_id CHARACTER VARYING(64),   -- self-FK a production_orders
    has_design_cost          BOOLEAN                     NOT NULL DEFAULT FALSE,
    design_cost              NUMERIC(12,2),
    client_supplies_plates   BOOLEAN,
    client_plate_type        CHARACTER VARYING(20),  -- client-supplies|existing-plate|new-plate
    new_plate_cost           NUMERIC(12,2),
    assembly_price_id        CHARACTER VARYING(64),
    assembly_price_name      CHARACTER VARYING(150),
    assembly_price_cost      NUMERIC(12,2),
    die_cut_line             BOOLEAN                     NOT NULL DEFAULT FALSE,
    uv_reserve               BOOLEAN                     NOT NULL DEFAULT FALSE,
    stamping                 BOOLEAN                     NOT NULL DEFAULT FALSE,
    embossing                BOOLEAN                     NOT NULL DEFAULT FALSE,
    total_plates_value       NUMERIC(12,2),
    prepress_discount_type   CHARACTER VARYING(10),  -- % | $
    prepress_discount_value  NUMERIC(12,2),
    prepress_completed_at    TIMESTAMP WITHOUT TIME ZONE,

    created_at               TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    updated_at               TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),

    CONSTRAINT production_order_prepress_details_pkey PRIMARY KEY (production_order_id),
    CONSTRAINT production_order_prepress_details_company_fk FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT production_order_prepress_details_order_fk FOREIGN KEY (production_order_id) REFERENCES indicolors.production_orders (production_order_id) ON DELETE CASCADE,
    CONSTRAINT production_order_prepress_details_existing_design_order_fk FOREIGN KEY (existing_design_order_id) REFERENCES indicolors.production_orders (production_order_id),
    CONSTRAINT production_order_prepress_details_assembly_price_fk FOREIGN KEY (assembly_price_id) REFERENCES indicolors.assembly_prices (assembly_price_id),
    CONSTRAINT production_order_prepress_details_client_plate_type_check CHECK (client_plate_type IS NULL OR client_plate_type IN ('client-supplies','existing-plate','new-plate'))
);

CREATE INDEX idx_production_order_prepress_details_company_id ON indicolors.production_order_prepress_details (company_id);
CREATE INDEX idx_production_order_prepress_details_existing_design_order ON indicolors.production_order_prepress_details (existing_design_order_id);
CREATE INDEX idx_production_order_prepress_details_assembly_price_id ON indicolors.production_order_prepress_details (assembly_price_id);

COMMENT ON TABLE indicolors.production_order_prepress_details IS 'Detalle de Preprensa, relación 1:1 con production_orders (misma PK)';

COMMENT ON COLUMN indicolors.production_order_prepress_details.production_order_id IS 'Identificador de la Orden de Producción (mismo id que production_orders, relación 1:1)';
COMMENT ON COLUMN indicolors.production_order_prepress_details.company_id IS 'Identificador de la empresa dueña del registro';
COMMENT ON COLUMN indicolors.production_order_prepress_details.is_new_design IS 'True=diseño nuevo, False=diseño existente reutilizado de otra OP';
COMMENT ON COLUMN indicolors.production_order_prepress_details.design_name IS 'Nombre del diseño, cuando is_new_design=true';
COMMENT ON COLUMN indicolors.production_order_prepress_details.existing_design_order_id IS 'Self-FK: OP origen del diseño reutilizado';
COMMENT ON COLUMN indicolors.production_order_prepress_details.has_design_cost IS 'True=el diseño tiene un costo adicional a cobrar';
COMMENT ON COLUMN indicolors.production_order_prepress_details.design_cost IS 'Costo del diseño, cuando has_design_cost=true';
COMMENT ON COLUMN indicolors.production_order_prepress_details.client_supplies_plates IS 'True=el cliente suministra las planchas';
COMMENT ON COLUMN indicolors.production_order_prepress_details.client_plate_type IS 'Origen de la plancha cuando el cliente no la suministra: client-supplies|existing-plate|new-plate';
COMMENT ON COLUMN indicolors.production_order_prepress_details.new_plate_cost IS 'Costo de la plancha nueva, cuando client_plate_type=new-plate';
COMMENT ON COLUMN indicolors.production_order_prepress_details.assembly_price_id IS 'Identificador de la tarifa de armado seleccionada (FK a assembly_prices)';
COMMENT ON COLUMN indicolors.production_order_prepress_details.assembly_price_name IS 'Snapshot del nombre de la tarifa de armado al momento de guardar';
COMMENT ON COLUMN indicolors.production_order_prepress_details.assembly_price_cost IS 'Snapshot del costo de la tarifa de armado al momento de guardar';
COMMENT ON COLUMN indicolors.production_order_prepress_details.die_cut_line IS 'True=incluye línea de corte/troquel';
COMMENT ON COLUMN indicolors.production_order_prepress_details.uv_reserve IS 'True=incluye Reserva UV';
COMMENT ON COLUMN indicolors.production_order_prepress_details.stamping IS 'True=incluye Estampado';
COMMENT ON COLUMN indicolors.production_order_prepress_details.embossing IS 'True=incluye Repujado/Relieve';
COMMENT ON COLUMN indicolors.production_order_prepress_details.total_plates_value IS 'Valor total de planchas de la Orden, calculado en servidor';
COMMENT ON COLUMN indicolors.production_order_prepress_details.prepress_discount_type IS 'Tipo de descuento de Preprensa: % | $';
COMMENT ON COLUMN indicolors.production_order_prepress_details.prepress_discount_value IS 'Valor del descuento de Preprensa';
COMMENT ON COLUMN indicolors.production_order_prepress_details.prepress_completed_at IS 'Fecha/hora en que se completó el paso de Preprensa';
COMMENT ON COLUMN indicolors.production_order_prepress_details.created_at IS 'Fecha y hora de creación del registro';
COMMENT ON COLUMN indicolors.production_order_prepress_details.updated_at IS 'Fecha y hora de la última actualización del registro';

GRANT ALL PRIVILEGES ON TABLE indicolors.production_order_prepress_details TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.production_order_prepress_details TO indicolors_app;

-- ============================================
-- 29.2 CREAR TABLA DETALLE DE COBRO (1:1 con production_orders)
-- ============================================
CREATE TABLE indicolors.production_order_billing_details (
    production_order_id        CHARACTER VARYING(64)       NOT NULL,  -- mismo id que production_orders (1:1)
    company_id                 CHARACTER VARYING(64)       NOT NULL,

    billing_discount_type      CHARACTER VARYING(10),   -- descuento global
    billing_discount_value     NUMERIC(12,2),
    client_costing_mode        CHARACTER VARYING(10),  -- exact | volume
    client_discount_type       CHARACTER VARYING(12),  -- flujo exact
    client_discount_value      NUMERIC(12,2),
    client_profitability_type  CHARACTER VARYING(12),
    client_profitability_value NUMERIC(12,2),
    client_volume_costing      JSONB,                  -- flujo volume: 3 propuestas
    delivery_start_date        DATE,
    delivery_end_date          DATE,
    advance_percentage         NUMERIC(5,2)                DEFAULT 50,
    client_signature_name      CHARACTER VARYING(150),
    bank_account_id            CHARACTER VARYING(64),
    billing_completed_at       TIMESTAMP WITHOUT TIME ZONE,

    created_at                 TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    updated_at                 TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),

    CONSTRAINT production_order_billing_details_pkey PRIMARY KEY (production_order_id),
    CONSTRAINT production_order_billing_details_company_fk FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT production_order_billing_details_order_fk FOREIGN KEY (production_order_id) REFERENCES indicolors.production_orders (production_order_id) ON DELETE CASCADE,
    CONSTRAINT production_order_billing_details_bank_account_fk FOREIGN KEY (bank_account_id) REFERENCES indicolors.bank_accounts (account_id),
    CONSTRAINT production_order_billing_details_client_costing_mode_check CHECK (client_costing_mode IS NULL OR client_costing_mode IN ('exact','volume'))
);

CREATE INDEX idx_production_order_billing_details_company_id ON indicolors.production_order_billing_details (company_id);
CREATE INDEX idx_production_order_billing_details_bank_account_id ON indicolors.production_order_billing_details (bank_account_id);

COMMENT ON TABLE indicolors.production_order_billing_details IS 'Detalle de Cobro, relación 1:1 con production_orders (misma PK)';

COMMENT ON COLUMN indicolors.production_order_billing_details.production_order_id IS 'Identificador de la Orden de Producción (mismo id que production_orders, relación 1:1)';
COMMENT ON COLUMN indicolors.production_order_billing_details.company_id IS 'Identificador de la empresa dueña del registro';
COMMENT ON COLUMN indicolors.production_order_billing_details.billing_discount_type IS 'Tipo del descuento global de Cobro: % | $';
COMMENT ON COLUMN indicolors.production_order_billing_details.billing_discount_value IS 'Valor del descuento global de Cobro';
COMMENT ON COLUMN indicolors.production_order_billing_details.client_costing_mode IS 'Modo de costeo al cliente: exact | volume';
COMMENT ON COLUMN indicolors.production_order_billing_details.client_discount_type IS 'Tipo de descuento al cliente en el modo exact';
COMMENT ON COLUMN indicolors.production_order_billing_details.client_discount_value IS 'Valor de descuento al cliente en el modo exact';
COMMENT ON COLUMN indicolors.production_order_billing_details.client_profitability_type IS 'Tipo de rentabilidad al cliente en el modo exact';
COMMENT ON COLUMN indicolors.production_order_billing_details.client_profitability_value IS 'Valor de rentabilidad al cliente en el modo exact';
COMMENT ON COLUMN indicolors.production_order_billing_details.client_volume_costing IS 'JSONB con las 3 propuestas de cantidad/descuento/rentabilidad del flujo "volume"';
COMMENT ON COLUMN indicolors.production_order_billing_details.delivery_start_date IS 'Fecha inicial estimada de entrega';
COMMENT ON COLUMN indicolors.production_order_billing_details.delivery_end_date IS 'Fecha final estimada de entrega';
COMMENT ON COLUMN indicolors.production_order_billing_details.advance_percentage IS 'Porcentaje de anticipo solicitado al cliente (por defecto 50%)';
COMMENT ON COLUMN indicolors.production_order_billing_details.client_signature_name IS 'Nombre de la persona que firma/autoriza en representación del cliente';
COMMENT ON COLUMN indicolors.production_order_billing_details.bank_account_id IS 'Identificador de la cuenta bancaria usada para el cobro (FK a bank_accounts)';
COMMENT ON COLUMN indicolors.production_order_billing_details.billing_completed_at IS 'Fecha/hora en que se completó el paso de Cobro';
COMMENT ON COLUMN indicolors.production_order_billing_details.created_at IS 'Fecha y hora de creación del registro';
COMMENT ON COLUMN indicolors.production_order_billing_details.updated_at IS 'Fecha y hora de la última actualización del registro';

GRANT ALL PRIVILEGES ON TABLE indicolors.production_order_billing_details TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.production_order_billing_details TO indicolors_app;

-- ============================================
-- 29.3 CREAR TABLA OPERADORES POR ETAPA (reemplaza 6 columnas repetidas del núcleo)
-- ============================================
CREATE TABLE indicolors.production_order_operators (
    production_order_operator_id CHARACTER VARYING(64)       NOT NULL DEFAULT gen_random_uuid()::text,
    company_id                   CHARACTER VARYING(64)       NOT NULL,
    production_order_id          CHARACTER VARYING(64)       NOT NULL,
    stage                        CHARACTER VARYING(32)       NOT NULL,  -- PREPRESS|CUTTING|PRINTING|FINISHED_PRODUCTS|FINISHING_PROCESSES|BILLING
    user_id                      CHARACTER VARYING(64)       NOT NULL,
    role_code                    CHARACTER VARYING(64),

    created_at                   TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    updated_at                   TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),

    CONSTRAINT production_order_operators_pkey PRIMARY KEY (production_order_operator_id),
    CONSTRAINT production_order_operators_order_stage_unique UNIQUE (production_order_id, stage),
    CONSTRAINT production_order_operators_company_fk FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT production_order_operators_order_fk FOREIGN KEY (production_order_id) REFERENCES indicolors.production_orders (production_order_id) ON DELETE CASCADE,
    CONSTRAINT production_order_operators_user_fk FOREIGN KEY (user_id) REFERENCES indicolors.users (user_id),
    CONSTRAINT production_order_operators_stage_check CHECK (stage IN ('PREPRESS','CUTTING','PRINTING','FINISHED_PRODUCTS','FINISHING_PROCESSES','BILLING'))
);

CREATE INDEX idx_production_order_operators_company_id ON indicolors.production_order_operators (company_id);
CREATE INDEX idx_production_order_operators_order_id ON indicolors.production_order_operators (production_order_id);
CREATE INDEX idx_production_order_operators_user_id ON indicolors.production_order_operators (user_id);

COMMENT ON TABLE indicolors.production_order_operators IS 'Operador asignado por cada etapa de la OP; máximo 1 operador por etapa (UNIQUE order_id, stage)';

COMMENT ON COLUMN indicolors.production_order_operators.production_order_operator_id IS 'Identificador único del registro de operador por etapa';
COMMENT ON COLUMN indicolors.production_order_operators.company_id IS 'Identificador de la empresa dueña del registro';
COMMENT ON COLUMN indicolors.production_order_operators.production_order_id IS 'Identificador de la Orden de Producción a la que pertenece el operador';
COMMENT ON COLUMN indicolors.production_order_operators.stage IS 'Etapa del wizard a la que corresponde el operador';
COMMENT ON COLUMN indicolors.production_order_operators.user_id IS 'Identificador del usuario/operador asignado a la etapa';
COMMENT ON COLUMN indicolors.production_order_operators.role_code IS 'Código de rol opcional del responsable (informativo; no obligatorio)';
COMMENT ON COLUMN indicolors.production_order_operators.created_at IS 'Fecha y hora de creación del registro';
COMMENT ON COLUMN indicolors.production_order_operators.updated_at IS 'Fecha y hora de la última actualización del registro';

GRANT ALL PRIVILEGES ON TABLE indicolors.production_order_operators TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.production_order_operators TO indicolors_app;

-- ============================================
-- 29.4 CREAR TABLA DESCUENTOS POR ETAPA (reemplaza 6 columnas repetidas del núcleo)
-- ============================================
CREATE TABLE indicolors.production_order_stage_discounts (
    production_order_stage_discount_id CHARACTER VARYING(64)       NOT NULL DEFAULT gen_random_uuid()::text,
    company_id                         CHARACTER VARYING(64)       NOT NULL,
    production_order_id                CHARACTER VARYING(64)       NOT NULL,
    stage                              CHARACTER VARYING(20)       NOT NULL,  -- CUTTING|FINISHED_PRODUCTS|FINISHING_PROCESSES (Preprensa y Cobro tienen su propio descuento en su tabla 1:1)
    discount_type                      CHARACTER VARYING(10),  -- % | $
    discount_value                     NUMERIC(12,2),

    created_at                         TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    updated_at                         TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),

    CONSTRAINT production_order_stage_discounts_pkey PRIMARY KEY (production_order_stage_discount_id),
    CONSTRAINT production_order_stage_discounts_order_stage_unique UNIQUE (production_order_id, stage),
    CONSTRAINT production_order_stage_discounts_company_fk FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT production_order_stage_discounts_order_fk FOREIGN KEY (production_order_id) REFERENCES indicolors.production_orders (production_order_id) ON DELETE CASCADE,
    CONSTRAINT production_order_stage_discounts_stage_check CHECK (stage IN ('CUTTING','FINISHED_PRODUCTS','FINISHING_PROCESSES')),
    CONSTRAINT production_order_stage_discounts_discount_type_check CHECK (discount_type IS NULL OR discount_type IN ('%','$'))
);

CREATE INDEX idx_production_order_stage_discounts_company_id ON indicolors.production_order_stage_discounts (company_id);
CREATE INDEX idx_production_order_stage_discounts_order_id ON indicolors.production_order_stage_discounts (production_order_id);

COMMENT ON TABLE indicolors.production_order_stage_discounts IS 'Descuento configurado por etapa (Corte, Terminados, Acabados); máximo 1 por etapa (UNIQUE order_id, stage). Preprensa y Cobro tienen su propio descuento dentro de production_order_prepress_details/billing_details por no repetirse';

COMMENT ON COLUMN indicolors.production_order_stage_discounts.production_order_stage_discount_id IS 'Identificador único del descuento por etapa';
COMMENT ON COLUMN indicolors.production_order_stage_discounts.company_id IS 'Identificador de la empresa dueña del registro';
COMMENT ON COLUMN indicolors.production_order_stage_discounts.production_order_id IS 'Identificador de la Orden de Producción a la que pertenece el descuento';
COMMENT ON COLUMN indicolors.production_order_stage_discounts.stage IS 'Etapa a la que corresponde el descuento: CUTTING|FINISHED_PRODUCTS|FINISHING_PROCESSES';
COMMENT ON COLUMN indicolors.production_order_stage_discounts.discount_type IS 'Tipo de descuento de la etapa: % | $';
COMMENT ON COLUMN indicolors.production_order_stage_discounts.discount_value IS 'Valor del descuento de la etapa';
COMMENT ON COLUMN indicolors.production_order_stage_discounts.created_at IS 'Fecha y hora de creación del registro';
COMMENT ON COLUMN indicolors.production_order_stage_discounts.updated_at IS 'Fecha y hora de la última actualización del registro';

GRANT ALL PRIVILEGES ON TABLE indicolors.production_order_stage_discounts TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.production_order_stage_discounts TO indicolors_app;

-- ============================================
-- 30. CREAR TABLA PLANCHAS DE LA ORDEN (Preprensa)
-- ============================================
CREATE TABLE indicolors.production_order_plates (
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

CREATE INDEX idx_production_order_plates_company_id ON indicolors.production_order_plates (company_id);
CREATE INDEX idx_production_order_plates_order_id ON indicolors.production_order_plates (production_order_id);
CREATE INDEX idx_production_order_plates_plate_type_id ON indicolors.production_order_plates (plate_type_id);
CREATE INDEX idx_production_order_plates_print_machine_id ON indicolors.production_order_plates (print_machine_id);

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

-- ============================================
-- 31. CREAR TABLA CORTE DE PAPEL DE LA ORDEN
-- ============================================
-- Tabla production_order_paper_rows (módulo production-orders).
-- DDL completo: todas las columnas en el CREATE (sin migraciones ADD COLUMN).

CREATE TABLE indicolors.production_order_paper_rows (
    production_order_paper_row_id CHARACTER VARYING(64)       NOT NULL DEFAULT gen_random_uuid()::text,
    company_id                    CHARACTER VARYING(64)       NOT NULL,
    production_order_id           CHARACTER VARYING(64)       NOT NULL,
    plate_id                      CHARACTER VARYING(64)       NOT NULL,
    parent_row_id                 CHARACTER VARYING(64),

    cut_row_key                   CHARACTER VARYING(50)       NOT NULL,
    is_missing_supply             BOOLEAN                     NOT NULL DEFAULT FALSE,
    missing_sheets_quantity       INTEGER,

    client_supplies_paper         BOOLEAN                     NOT NULL,

    paper_id                      CHARACTER VARYING(64),
    supplier_id                   CHARACTER VARYING(64),
    paper_name                    CHARACTER VARYING(80),
    paper_size                    CHARACTER VARYING(30),
    sheet_value                   NUMERIC(12,2),
    package_unit                  INTEGER,
    is_coated                     BOOLEAN,
    freight_per_sheet_snapshot    NUMERIC(12,2),
    price_date_snapshot           DATE,
    price_rule                    CHARACTER VARYING(20),
    pieces_per_sheet_snapshot     INTEGER,
    net_sheets                    NUMERIC(12,2),
    waste_sheets                  NUMERIC(12,2),
    total_sheets                  NUMERIC(12,2),
    cost_per_piece                NUMERIC(12,2),
    is_coated_snapshot            BOOLEAN,

    cut_layout_id                 CHARACTER VARYING(64),
    cut_layout_name               CHARACTER VARYING(80),
    cut_layout_size               CHARACTER VARYING(30),
    pieces_per_sheet              SMALLINT,
    cut_value                     NUMERIC(12,2),
    -- Cálculo automático de tamaños por pliego + tarifa de corte
    layout_mode                   CHARACTER VARYING(10)       NOT NULL DEFAULT 'MANUAL',
    cut_rate_id                   CHARACTER VARYING(64),
    trim_mm_snapshot              NUMERIC(6,2),
    -- Registro de Corte: datos con los que se cobró el corte por tramos (modo AUTO)
    cut_paper_type_id             CHARACTER VARYING(64),
    cut_breakdown                 JSONB,

    is_paper_cut                  BOOLEAN,
    delivered_sheets_by_client    INTEGER,
    manual_good_sizes             INTEGER,
    manual_surplus                INTEGER,

    calculated_sheets_count       INTEGER,
    total_paper_value             NUMERIC(12,2),
    total_cut_value               NUMERIC(12,2),
    planned_waste_percentage      NUMERIC(5,2)                NOT NULL DEFAULT 0,

    paper_remnant_id              CHARACTER VARYING(64),
    remnant_quantity_used         NUMERIC(12,2),
    -- Dual pricing: cobro lista (sheet_value / total_paper_value) vs costo planta del origen.
    plant_sheet_cost              NUMERIC(12,2),
    total_plant_paper_value       NUMERIC(12,2),

    created_at                    TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    updated_at                    TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),

    CONSTRAINT production_order_paper_rows_pkey PRIMARY KEY (production_order_paper_row_id),
    CONSTRAINT production_order_paper_rows_company_fk FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT production_order_paper_rows_order_fk FOREIGN KEY (production_order_id) REFERENCES indicolors.production_orders (production_order_id) ON DELETE CASCADE,
    CONSTRAINT production_order_paper_rows_plate_fk FOREIGN KEY (plate_id) REFERENCES indicolors.production_order_plates (production_order_plate_id),
    CONSTRAINT production_order_paper_rows_parent_row_fk FOREIGN KEY (parent_row_id) REFERENCES indicolors.production_order_paper_rows (production_order_paper_row_id),
    CONSTRAINT production_order_paper_rows_paper_fk FOREIGN KEY (paper_id) REFERENCES indicolors.papers (paper_id),
    CONSTRAINT production_order_paper_rows_supplier_fk FOREIGN KEY (supplier_id) REFERENCES indicolors.suppliers (supplier_id) ON DELETE SET NULL,
    CONSTRAINT production_order_paper_rows_cut_layout_fk FOREIGN KEY (cut_layout_id) REFERENCES indicolors.cut_layouts (cut_layout_id),
    CONSTRAINT production_order_paper_rows_planned_waste_percentage_check
        CHECK (planned_waste_percentage >= 0 AND planned_waste_percentage <= 100),
    CONSTRAINT production_order_paper_rows_price_rule_check
        CHECK (price_rule IS NULL OR price_rule IN ('PREFERRED', 'REPLACEMENT', 'BEST_COST')),
    CONSTRAINT production_order_paper_rows_remnant_qty_check
        CHECK (remnant_quantity_used IS NULL OR remnant_quantity_used >= 0),
    CONSTRAINT production_order_paper_rows_plant_sheet_cost_check
        CHECK (plant_sheet_cost IS NULL OR plant_sheet_cost >= 0),
    CONSTRAINT production_order_paper_rows_total_plant_paper_value_check
        CHECK (total_plant_paper_value IS NULL OR total_plant_paper_value >= 0),
    CONSTRAINT production_order_paper_rows_layout_mode_check
        CHECK (layout_mode IN ('MANUAL', 'AUTO')),
    CONSTRAINT production_order_paper_rows_trim_mm_snapshot_check
        CHECK (trim_mm_snapshot IS NULL OR trim_mm_snapshot >= 0)
);

CREATE INDEX idx_production_order_paper_rows_company_id ON indicolors.production_order_paper_rows (company_id);
CREATE INDEX idx_production_order_paper_rows_order_id ON indicolors.production_order_paper_rows (production_order_id);
CREATE INDEX idx_production_order_paper_rows_plate_id ON indicolors.production_order_paper_rows (plate_id);
CREATE INDEX idx_production_order_paper_rows_parent_row_id ON indicolors.production_order_paper_rows (parent_row_id);
CREATE INDEX idx_production_order_paper_rows_cut_row_key ON indicolors.production_order_paper_rows (cut_row_key);
CREATE INDEX idx_production_order_paper_rows_paper_id ON indicolors.production_order_paper_rows (paper_id);
CREATE INDEX idx_production_order_paper_rows_supplier_id ON indicolors.production_order_paper_rows (supplier_id);
CREATE INDEX idx_production_order_paper_rows_cut_layout_id ON indicolors.production_order_paper_rows (cut_layout_id);
CREATE INDEX idx_production_order_paper_rows_paper_remnant_id ON indicolors.production_order_paper_rows (paper_remnant_id);
CREATE INDEX idx_production_order_paper_rows_cut_rate_id ON indicolors.production_order_paper_rows (cut_rate_id);

COMMENT ON TABLE indicolors.production_order_paper_rows IS 'Corte de papel por plancha, 0..N filas (incluye filas de faltante cubierto por litografía)';
COMMENT ON COLUMN indicolors.production_order_paper_rows.paper_id IS 'Papel seleccionado del catálogo (FK a papers)';
COMMENT ON COLUMN indicolors.production_order_paper_rows.supplier_id IS 'Proveedor del precio usado para valor hoja en este corte';
COMMENT ON COLUMN indicolors.production_order_paper_rows.paper_name IS 'Snapshot del nombre del papel al momento de guardar';
COMMENT ON COLUMN indicolors.production_order_paper_rows.paper_size IS 'Snapshot del formato del papel al momento de guardar';
COMMENT ON COLUMN indicolors.production_order_paper_rows.layout_mode IS 'MANUAL = despiece del catálogo; AUTO = tamaños por pliego calculados desde el papel y el tamaño hoja de Preprensa';
COMMENT ON COLUMN indicolors.production_order_paper_rows.cut_rate_id IS 'Tarifa de corte aplicada en modo AUTO (FK cut_rates, se agrega en la migración de cut_rates); cut_value guarda el valor congelado';
COMMENT ON COLUMN indicolors.production_order_paper_rows.trim_mm_snapshot IS 'Refile por borde (mm) usado al calcular en modo AUTO (company_settings.cut_trim_mm al guardar)';
COMMENT ON COLUMN indicolors.production_order_paper_rows.cut_paper_type_id IS 'Tipo de papel usado para elegir la tarifa de corte (snapshot; NULL = Todos los tipos)';
COMMENT ON COLUMN indicolors.production_order_paper_rows.cut_breakdown IS 'Desglose del cobro de corte por tramos (tarifa, empaques, valor por empaque, subtotal, advertencias)';
COMMENT ON COLUMN indicolors.production_order_paper_rows.planned_waste_percentage IS 'Merma de corte aplicada (company_waste_settings u override de OP; no del waste sugerido del papel-despiece)';
COMMENT ON COLUMN indicolors.production_order_paper_rows.paper_remnant_id IS 'Remanente usado como origen del corte (opcional; FK paper_remnants)';
COMMENT ON COLUMN indicolors.production_order_paper_rows.remnant_quantity_used IS 'Unidades descontadas de quantity_available del remanente al guardar el corte';
COMMENT ON COLUMN indicolors.production_order_paper_rows.plant_sheet_cost IS 'Costo planta por hoja. Con remanente: unit_cost congelado. Sin remanente: igual a sheet_value';
COMMENT ON COLUMN indicolors.production_order_paper_rows.total_plant_paper_value IS 'Total costo planta de papel (hojas × plant_sheet_cost); distinto del cobro total_paper_value';
COMMENT ON COLUMN indicolors.production_order_paper_rows.created_at IS 'Fecha y hora de creación del registro';
COMMENT ON COLUMN indicolors.production_order_paper_rows.updated_at IS 'Fecha y hora de la última actualización del registro';

GRANT ALL PRIVILEGES ON TABLE indicolors.production_order_paper_rows TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.production_order_paper_rows TO indicolors_app;

-- ============================================
-- 31.1 PAPER_REMNANTS (remanentes; status sync con corte de papel; state legacy sync con AVAILABLE)
-- ============================================
CREATE TABLE indicolors.paper_remnants (
    paper_remnant_id             CHARACTER VARYING(64)       NOT NULL DEFAULT gen_random_uuid()::text,
    company_id                   CHARACTER VARYING(64)       NOT NULL,
    paper_id                     CHARACTER VARYING(64)       NOT NULL,
    width                        NUMERIC(10,2)               NOT NULL,
    height                       NUMERIC(10,2)               NOT NULL,
    unit                         CHARACTER VARYING(10)       NOT NULL DEFAULT 'cm',
    quantity_initial             NUMERIC(12,2)               NOT NULL,
    quantity_available           NUMERIC(12,2)               NOT NULL,
    unit_cost                    NUMERIC(12,2)               NOT NULL DEFAULT 0,
    source_production_order_id   CHARACTER VARYING(64),
    source_paper_row_id          CHARACTER VARYING(64),
    entry_date                   DATE                        NOT NULL DEFAULT CURRENT_DATE,
    note                         CHARACTER VARYING(500),
    status                       CHARACTER VARYING(40)       NOT NULL DEFAULT 'PENDING',
    state                        BOOLEAN                     NOT NULL DEFAULT FALSE,
    created_at                   TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    updated_at                   TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    CONSTRAINT paper_remnants_pkey PRIMARY KEY (paper_remnant_id),
    CONSTRAINT paper_remnants_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT paper_remnants_paper_fk
        FOREIGN KEY (paper_id) REFERENCES indicolors.papers (paper_id),
    CONSTRAINT paper_remnants_source_order_fk
        FOREIGN KEY (source_production_order_id)
            REFERENCES indicolors.production_orders (production_order_id) ON DELETE SET NULL,
    CONSTRAINT paper_remnants_source_paper_row_fk
        FOREIGN KEY (source_paper_row_id)
            REFERENCES indicolors.production_order_paper_rows (production_order_paper_row_id)
            ON DELETE SET NULL,
    CONSTRAINT paper_remnants_width_check CHECK (width > 0),
    CONSTRAINT paper_remnants_height_check CHECK (height > 0),
    CONSTRAINT paper_remnants_unit_check CHECK (unit IN ('cm', 'mm', 'in')),
    CONSTRAINT paper_remnants_quantity_initial_check CHECK (quantity_initial >= 0),
    CONSTRAINT paper_remnants_quantity_available_check
        CHECK (quantity_available >= 0 AND quantity_available <= quantity_initial),
    CONSTRAINT paper_remnants_unit_cost_check CHECK (unit_cost >= 0),
    CONSTRAINT paper_remnants_status_check CHECK (status IN (
        'PENDING', 'PAUSED', 'UNDER_REVIEW', 'IN_PROGRESS',
        'IN_PROGRESS_PREPRESS', 'IN_PROGRESS_CUTTING', 'IN_PROGRESS_PRINTING',
        'IN_PROGRESS_FINISHED_PRODUCTS', 'IN_PROGRESS_FINISHING',
        'AVAILABLE', 'ANULADA', 'INACTIVE'
    ))
);

CREATE INDEX idx_paper_remnants_company_id ON indicolors.paper_remnants (company_id);
CREATE INDEX idx_paper_remnants_paper_id ON indicolors.paper_remnants (paper_id);
CREATE INDEX idx_paper_remnants_company_state ON indicolors.paper_remnants (company_id, state);
CREATE INDEX idx_paper_remnants_company_status ON indicolors.paper_remnants (company_id, status);
CREATE INDEX idx_paper_remnants_source_order_id ON indicolors.paper_remnants (source_production_order_id);
CREATE INDEX idx_paper_remnants_source_order_status ON indicolors.paper_remnants (source_production_order_id, status);
CREATE INDEX idx_paper_remnants_source_paper_row_id ON indicolors.paper_remnants (source_paper_row_id);

COMMENT ON TABLE indicolors.paper_remnants IS
    'Remanentes reutilizables de corte: material del papel origen con medidas distintas al formato de compra';
COMMENT ON COLUMN indicolors.paper_remnants.paper_remnant_id IS 'Identificador único del remanente';
COMMENT ON COLUMN indicolors.paper_remnants.paper_id IS 'Papel de origen (identidad de material; FK a papers)';
COMMENT ON COLUMN indicolors.paper_remnants.width IS 'Ancho del remanente (no del pliego de compra)';
COMMENT ON COLUMN indicolors.paper_remnants.height IS 'Alto del remanente (no del pliego de compra)';
COMMENT ON COLUMN indicolors.paper_remnants.unit IS 'Unidad de medida del remanente: cm, mm o in';
COMMENT ON COLUMN indicolors.paper_remnants.quantity_initial IS 'Cantidad inicial de piezas/pliegos remanentes';
COMMENT ON COLUMN indicolors.paper_remnants.quantity_available IS 'Cantidad disponible restante';
COMMENT ON COLUMN indicolors.paper_remnants.unit_cost IS 'Costo unitario del remanente (0 si no se valoriza)';
COMMENT ON COLUMN indicolors.paper_remnants.source_production_order_id IS 'OP que generó el remanente (opcional)';
COMMENT ON COLUMN indicolors.paper_remnants.source_paper_row_id IS 'Fila de corte origen (opcional)';
COMMENT ON COLUMN indicolors.paper_remnants.entry_date IS 'Fecha de ingreso del remanente';
COMMENT ON COLUMN indicolors.paper_remnants.note IS 'Nota libre';
COMMENT ON COLUMN indicolors.paper_remnants.status IS
    'Estado del remanente (alineado a corte de papel de la OP origen, no al status global). '
    'Planta: PENDING / IN_PROGRESS_CUTTING / AVAILABLE. Tercerizado: PENDING / IN_PROGRESS / AVAILABLE. '
    'Alta sin OP → PENDING. OP ANULADA → ANULADA. INACTIVE = baja manual (el sync no la sobrescribe).';
COMMENT ON COLUMN indicolors.paper_remnants.state IS
    'Legacy: true si status=AVAILABLE (usable en corte); se mantiene sincronizado con status.';

GRANT ALL PRIVILEGES ON TABLE indicolors.paper_remnants TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.paper_remnants TO indicolors_app;

-- FK circular: production_order_paper_rows se crea antes que paper_remnants.
ALTER TABLE indicolors.production_order_paper_rows
    ADD CONSTRAINT production_order_paper_rows_paper_remnant_fk
        FOREIGN KEY (paper_remnant_id)
            REFERENCES indicolors.paper_remnants (paper_remnant_id)
            ON DELETE SET NULL;

-- 32. CREAR TABLA IMPRESIÓN DE LA ORDEN (1 por plancha)
-- ============================================
CREATE TABLE indicolors.production_order_print (
    production_order_print_id CHARACTER VARYING(64)       NOT NULL DEFAULT gen_random_uuid()::text,
    company_id                CHARACTER VARYING(64)       NOT NULL,
    production_order_id       CHARACTER VARYING(64)       NOT NULL,
    plate_id                  CHARACTER VARYING(64)       NOT NULL,

    client_supplies_sherpa    BOOLEAN,
    sherpa_test_price         NUMERIC(12,2),
    machine_output_value      NUMERIC(12,2),
    ink_estimation            JSONB,

    printing_discount_type    CHARACTER VARYING(10),
    printing_discount_value   NUMERIC(12,2),
    completed                 BOOLEAN                     NOT NULL DEFAULT FALSE,

    created_at                TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    updated_at                TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),

    CONSTRAINT production_order_print_pkey PRIMARY KEY (production_order_print_id),
    CONSTRAINT production_order_print_company_fk FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT production_order_print_order_fk FOREIGN KEY (production_order_id) REFERENCES indicolors.production_orders (production_order_id) ON DELETE CASCADE,
    CONSTRAINT production_order_print_plate_fk FOREIGN KEY (plate_id) REFERENCES indicolors.production_order_plates (production_order_plate_id),
    CONSTRAINT production_order_print_plate_unique UNIQUE (plate_id)
);

CREATE INDEX idx_production_order_print_company_id ON indicolors.production_order_print (company_id);
CREATE INDEX idx_production_order_print_order_id ON indicolors.production_order_print (production_order_id);
CREATE INDEX idx_prints_ink_estimation_gin ON indicolors.production_order_print USING gin (ink_estimation jsonb_path_ops);

COMMENT ON TABLE indicolors.production_order_print IS 'Configuración de impresión por plancha; máximo 1 registro por plancha (UNIQUE plate_id)';

COMMENT ON COLUMN indicolors.production_order_print.production_order_print_id IS 'Identificador único de la configuración de impresión';
COMMENT ON COLUMN indicolors.production_order_print.company_id IS 'Identificador de la empresa dueña del registro';
COMMENT ON COLUMN indicolors.production_order_print.production_order_id IS 'Identificador de la Orden de Producción a la que pertenece';
COMMENT ON COLUMN indicolors.production_order_print.plate_id IS 'Identificador de la plancha a la que pertenece (FK, único por plancha)';
COMMENT ON COLUMN indicolors.production_order_print.client_supplies_sherpa IS 'True=el cliente suministra la prueba Sherpa';
COMMENT ON COLUMN indicolors.production_order_print.sherpa_test_price IS 'Precio de la prueba Sherpa, cuando client_supplies_sherpa=false';
COMMENT ON COLUMN indicolors.production_order_print.machine_output_value IS 'Valor de salida de máquina';
COMMENT ON COLUMN indicolors.production_order_print.ink_estimation IS 'JSONB: metadatos numéricos de estimación de tintas + objectKey/previewObjectKey (sin Base64/data-URL)';
COMMENT ON COLUMN indicolors.production_order_print.printing_discount_type IS 'Tipo de descuento de Impresión para esta plancha: % | $';
COMMENT ON COLUMN indicolors.production_order_print.printing_discount_value IS 'Valor del descuento de Impresión para esta plancha';
COMMENT ON COLUMN indicolors.production_order_print.completed IS 'True=el paso de Impresión para esta plancha está finalizado';
COMMENT ON COLUMN indicolors.production_order_print.created_at IS 'Fecha y hora de creación del registro';
COMMENT ON COLUMN indicolors.production_order_print.updated_at IS 'Fecha y hora de la última actualización del registro';

GRANT ALL PRIVILEGES ON TABLE indicolors.production_order_print TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.production_order_print TO indicolors_app;

-- ============================================
-- 33. CREAR TABLA ENTRADAS TIRO/RETIRO DE IMPRESIÓN
-- ============================================
CREATE TABLE indicolors.production_order_print_entries (
    production_order_print_entry_id CHARACTER VARYING(64)       NOT NULL DEFAULT gen_random_uuid()::text,
    company_id                      CHARACTER VARYING(64)       NOT NULL,
    print_id                        CHARACTER VARYING(64)       NOT NULL,

    shots_ink_count                 SMALLINT                    NOT NULL,
    shots_inks                      JSONB                       NOT NULL,
    reverse_ink_count               SMALLINT                    NOT NULL,
    reverse_inks                    JSONB                       NOT NULL,
    shots_disabled_slots            JSONB                       NOT NULL DEFAULT '[]'::jsonb,  -- posiciones deshabilitadas (volteo)
    reverse_disabled_slots          JSONB                       NOT NULL DEFAULT '[]'::jsonb,

    -- Grupo Color básico
    basic_flip_type                 CHARACTER VARYING(20)       NOT NULL,  -- no-flip|gripper-flip|square-flip
    basic_thousand_rate_id          CHARACTER VARYING(64),
    basic_rate_name                 CHARACTER VARYING(150),
    basic_rate_price                NUMERIC(12,2),
    basic_rate_gripper_flip_price   NUMERIC(12,2),
    basic_rate_square_flip_price    NUMERIC(12,2),
    basic_calculated_thousands      NUMERIC(10,2),
    basic_printing_price            NUMERIC(12,2),

    -- Grupo Pantone
    pantone_flip_type               CHARACTER VARYING(20)       NOT NULL,
    client_supplies_pantone_ink     BOOLEAN,
    pantone_ink_charge_price        NUMERIC(12,2),
    pantone_thousand_rate_id        CHARACTER VARYING(64),
    pantone_rate_name               CHARACTER VARYING(150),
    pantone_rate_price              NUMERIC(12,2),
    pantone_rate_gripper_flip_price NUMERIC(12,2),
    pantone_rate_square_flip_price  NUMERIC(12,2),
    pantone_calculated_thousands    NUMERIC(10,2),
    pantone_printing_price          NUMERIC(12,2),

    -- Tarifas por millar de Impresión (primer tramo del grupo; FK a printing_thousand_rates se agrega con esa tabla)
    printing_thousand_rate_id         CHARACTER VARYING(64),  -- Color básico
    pantone_printing_thousand_rate_id CHARACTER VARYING(64),  -- Pantone

    created_at                      TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),

    CONSTRAINT production_order_print_entries_pkey PRIMARY KEY (production_order_print_entry_id),
    CONSTRAINT production_order_print_entries_company_fk FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT production_order_print_entries_print_fk FOREIGN KEY (print_id) REFERENCES indicolors.production_order_print (production_order_print_id) ON DELETE CASCADE,
    CONSTRAINT production_order_print_entries_basic_rate_fk FOREIGN KEY (basic_thousand_rate_id) REFERENCES indicolors.thousand_rates (thousand_rate_id),
    CONSTRAINT production_order_print_entries_pantone_rate_fk FOREIGN KEY (pantone_thousand_rate_id) REFERENCES indicolors.thousand_rates (thousand_rate_id),
    CONSTRAINT production_order_print_entries_basic_flip_check CHECK (basic_flip_type IN ('no-flip','gripper-flip','square-flip')),
    CONSTRAINT production_order_print_entries_pantone_flip_check CHECK (pantone_flip_type IN ('no-flip','gripper-flip','square-flip'))
);

CREATE INDEX idx_production_order_print_entries_company_id ON indicolors.production_order_print_entries (company_id);
CREATE INDEX idx_production_order_print_entries_print_id ON indicolors.production_order_print_entries (print_id);
CREATE INDEX idx_production_order_print_entries_basic_thousand_rate_id ON indicolors.production_order_print_entries (basic_thousand_rate_id);
CREATE INDEX idx_production_order_print_entries_pantone_thousand_rate_id ON indicolors.production_order_print_entries (pantone_thousand_rate_id);
CREATE INDEX idx_production_order_print_entries_printing_rate ON indicolors.production_order_print_entries (printing_thousand_rate_id);
CREATE INDEX idx_print_entries_pantone_printing_rate ON indicolors.production_order_print_entries (pantone_printing_thousand_rate_id);

COMMENT ON TABLE indicolors.production_order_print_entries IS 'Entradas de tiro/retiro por registro de impresión, 0..N por plancha';

COMMENT ON COLUMN indicolors.production_order_print_entries.production_order_print_entry_id IS 'Identificador único de la entrada de tiro/retiro';
COMMENT ON COLUMN indicolors.production_order_print_entries.company_id IS 'Identificador de la empresa dueña del registro';
COMMENT ON COLUMN indicolors.production_order_print_entries.print_id IS 'Identificador del registro de impresión al que pertenece la entrada (FK a production_order_print)';
COMMENT ON COLUMN indicolors.production_order_print_entries.shots_ink_count IS 'Cantidad de tintas usadas en el tiro (frente)';
COMMENT ON COLUMN indicolors.production_order_print_entries.shots_inks IS 'JSONB: lista de tintas usadas en el tiro (frente)';
COMMENT ON COLUMN indicolors.production_order_print_entries.reverse_ink_count IS 'Cantidad de tintas usadas en el retiro (reverso)';
COMMENT ON COLUMN indicolors.production_order_print_entries.reverse_inks IS 'JSONB: lista de tintas usadas en el retiro (reverso)';
COMMENT ON COLUMN indicolors.production_order_print_entries.shots_disabled_slots IS 'JSONB: posiciones (desde 0) de los colores de tiro deshabilitados en la OP (con volteo); no se cobran';
COMMENT ON COLUMN indicolors.production_order_print_entries.reverse_disabled_slots IS 'JSONB: posiciones (desde 0) de los colores de retiro deshabilitados en la OP (con volteo); no se cobran';
COMMENT ON COLUMN indicolors.production_order_print_entries.basic_flip_type IS 'Tipo de volteo del grupo Color básico: no-flip|gripper-flip|square-flip';
COMMENT ON COLUMN indicolors.production_order_print_entries.basic_thousand_rate_id IS 'Identificador de la tarifa por millar del grupo básico (FK a thousand_rates)';
COMMENT ON COLUMN indicolors.production_order_print_entries.basic_rate_name IS 'Snapshot del nombre de la tarifa del grupo básico al momento de guardar';
COMMENT ON COLUMN indicolors.production_order_print_entries.basic_rate_price IS 'Snapshot del precio de la tarifa del grupo básico al momento de guardar';
COMMENT ON COLUMN indicolors.production_order_print_entries.basic_rate_gripper_flip_price IS 'Snapshot de thousand_rates.gripper_flip_price al momento de guardar';
COMMENT ON COLUMN indicolors.production_order_print_entries.basic_rate_square_flip_price IS 'Snapshot de thousand_rates.square_flip_price al momento de guardar';
COMMENT ON COLUMN indicolors.production_order_print_entries.basic_calculated_thousands IS 'Millares calculados para el grupo básico, calculado en servidor';
COMMENT ON COLUMN indicolors.production_order_print_entries.basic_printing_price IS 'Precio de impresión del grupo básico, calculado en servidor';
COMMENT ON COLUMN indicolors.production_order_print_entries.pantone_flip_type IS 'Tipo de volteo del grupo Pantone: no-flip|gripper-flip|square-flip';
COMMENT ON COLUMN indicolors.production_order_print_entries.client_supplies_pantone_ink IS 'Decisión de suministro de tinta Pantone, capturada por entrada (no por plancha)';
COMMENT ON COLUMN indicolors.production_order_print_entries.pantone_ink_charge_price IS 'Precio cobrado por tinta Pantone, cuando el cliente no la suministra';
COMMENT ON COLUMN indicolors.production_order_print_entries.pantone_thousand_rate_id IS 'Identificador de la tarifa por millar del grupo Pantone (FK a thousand_rates)';
COMMENT ON COLUMN indicolors.production_order_print_entries.pantone_rate_name IS 'Snapshot del nombre de la tarifa del grupo Pantone al momento de guardar';
COMMENT ON COLUMN indicolors.production_order_print_entries.pantone_rate_price IS 'Snapshot del precio de la tarifa del grupo Pantone al momento de guardar';
COMMENT ON COLUMN indicolors.production_order_print_entries.pantone_rate_gripper_flip_price IS 'Snapshot de thousand_rates.gripper_flip_price para el grupo Pantone';
COMMENT ON COLUMN indicolors.production_order_print_entries.pantone_rate_square_flip_price IS 'Snapshot de thousand_rates.square_flip_price para el grupo Pantone';
COMMENT ON COLUMN indicolors.production_order_print_entries.pantone_calculated_thousands IS 'Millares calculados para el grupo Pantone, calculado en servidor';
COMMENT ON COLUMN indicolors.production_order_print_entries.pantone_printing_price IS 'Precio de impresión del grupo Pantone, calculado en servidor';
COMMENT ON COLUMN indicolors.production_order_print_entries.printing_thousand_rate_id IS 'Primer tramo de la tarifa por millar de Impresión usada para Color básico (FK printing_thousand_rates)';
COMMENT ON COLUMN indicolors.production_order_print_entries.pantone_printing_thousand_rate_id IS 'Primer tramo de la tarifa por millar de Impresión usada para Pantone (FK printing_thousand_rates)';
COMMENT ON COLUMN indicolors.production_order_print_entries.created_at IS 'Fecha y hora de creación del registro';

GRANT ALL PRIVILEGES ON TABLE indicolors.production_order_print_entries TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.production_order_print_entries TO indicolors_app;

-- ============================================
-- 34. CREAR TABLA REGISTROS DE TERMINADOS/ACABADOS (1 por plancha x tipo)
-- ============================================
CREATE TABLE indicolors.production_order_postpress_records (
    production_order_postpress_record_id CHARACTER VARYING(64)       NOT NULL DEFAULT gen_random_uuid()::text,
    company_id                           CHARACTER VARYING(64)       NOT NULL,
    production_order_id                  CHARACTER VARYING(64)       NOT NULL,
    plate_id                             CHARACTER VARYING(64)       NOT NULL,

    type                                 CHARACTER VARYING(20)       NOT NULL, -- FINISHED_PRODUCT | FINISHING_PROCESS
    completed                            BOOLEAN                     NOT NULL DEFAULT FALSE,

    created_at                           TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    updated_at                           TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),

    CONSTRAINT production_order_postpress_records_pkey PRIMARY KEY (production_order_postpress_record_id),
    CONSTRAINT production_order_postpress_records_company_fk FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT production_order_postpress_records_order_fk FOREIGN KEY (production_order_id) REFERENCES indicolors.production_orders (production_order_id) ON DELETE CASCADE,
    CONSTRAINT production_order_postpress_records_plate_fk FOREIGN KEY (plate_id) REFERENCES indicolors.production_order_plates (production_order_plate_id),
    CONSTRAINT production_order_postpress_records_type_check CHECK (type IN ('FINISHED_PRODUCT','FINISHING_PROCESS')),
    CONSTRAINT production_order_postpress_records_plate_type_unique UNIQUE (plate_id, type)
);

CREATE INDEX idx_production_order_postpress_records_company_id ON indicolors.production_order_postpress_records (company_id);
CREATE INDEX idx_production_order_postpress_records_order_id ON indicolors.production_order_postpress_records (production_order_id);
CREATE INDEX idx_production_order_postpress_records_type ON indicolors.production_order_postpress_records (type);

COMMENT ON TABLE indicolors.production_order_postpress_records IS 'Registro de Terminados o Acabados por plancha, discriminado por type; máximo 1 por plancha y tipo';

COMMENT ON COLUMN indicolors.production_order_postpress_records.production_order_postpress_record_id IS 'Identificador único del registro de Terminados/Acabados';
COMMENT ON COLUMN indicolors.production_order_postpress_records.company_id IS 'Identificador de la empresa dueña del registro';
COMMENT ON COLUMN indicolors.production_order_postpress_records.production_order_id IS 'Identificador de la Orden de Producción a la que pertenece';
COMMENT ON COLUMN indicolors.production_order_postpress_records.plate_id IS 'Identificador de la plancha a la que pertenece el registro (FK a production_order_plates)';
COMMENT ON COLUMN indicolors.production_order_postpress_records.type IS 'Tipo de registro: FINISHED_PRODUCT (Terminados) | FINISHING_PROCESS (Acabados)';
COMMENT ON COLUMN indicolors.production_order_postpress_records.completed IS 'True=el registro de Terminados/Acabados para esta plancha está finalizado';
COMMENT ON COLUMN indicolors.production_order_postpress_records.created_at IS 'Fecha y hora de creación del registro';
COMMENT ON COLUMN indicolors.production_order_postpress_records.updated_at IS 'Fecha y hora de la última actualización del registro';

GRANT ALL PRIVILEGES ON TABLE indicolors.production_order_postpress_records TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.production_order_postpress_records TO indicolors_app;

-- ============================================
-- 35. CREAR TABLA LÍNEAS DE TERMINADOS/ACABADOS
-- ============================================
CREATE TABLE indicolors.production_order_postpress_lines (
    production_order_postpress_line_id CHARACTER VARYING(64)       NOT NULL DEFAULT gen_random_uuid()::text,
    company_id                         CHARACTER VARYING(64)       NOT NULL,
    record_id                          CHARACTER VARYING(64)       NOT NULL,

    catalog_item_id                    CHARACTER VARYING(64),  -- FK lógica a finished_products o finishing_processes según el type del record padre
    item_name                          CHARACTER VARYING(150),
    source                             CHARACTER VARYING(15)       NOT NULL,  -- catalog | quick-access

    value_per_cm2                      NUMERIC(12,4),
    min_cost                           NUMERIC(12,2),
    area_factor                        NUMERIC(10,4),
    good_sizes                         INTEGER,
    calculated_price                   NUMERIC(12,2),
    charged_price                      NUMERIC(12,2),
    applied_min_cost                   BOOLEAN                     NOT NULL DEFAULT FALSE,

    positive                           BOOLEAN,  -- solo type=FINISHED_PRODUCT (Reserva UV)
    cliche                             BOOLEAN,  -- solo type=FINISHED_PRODUCT (Estampado)

    pricing_mode                       CHARACTER VARYING(10)       NOT NULL DEFAULT 'CM2',  -- CM2 | THOUSAND
    thousand_rate_id                   CHARACTER VARYING(64),  -- FK a postpress_thousand_rates (se agrega con esa tabla)

    created_at                         TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),

    CONSTRAINT production_order_postpress_lines_pkey PRIMARY KEY (production_order_postpress_line_id),
    CONSTRAINT production_order_postpress_lines_company_fk FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT production_order_postpress_lines_record_fk FOREIGN KEY (record_id) REFERENCES indicolors.production_order_postpress_records (production_order_postpress_record_id) ON DELETE CASCADE,
    CONSTRAINT production_order_postpress_lines_source_check CHECK (source IN ('catalog','quick-access')),
    CONSTRAINT production_order_postpress_lines_pricing_mode_check CHECK (pricing_mode IN ('CM2','THOUSAND'))
);

CREATE INDEX idx_production_order_postpress_lines_company_id ON indicolors.production_order_postpress_lines (company_id);
CREATE INDEX idx_production_order_postpress_lines_record_id ON indicolors.production_order_postpress_lines (record_id);
CREATE INDEX idx_production_order_postpress_lines_catalog_item_id ON indicolors.production_order_postpress_lines (catalog_item_id);

COMMENT ON TABLE indicolors.production_order_postpress_lines IS 'Líneas de costeo confirmadas dentro de un registro de Terminados/Acabados, 0..N por registro';

COMMENT ON COLUMN indicolors.production_order_postpress_lines.production_order_postpress_line_id IS 'Identificador único de la línea de costeo';
COMMENT ON COLUMN indicolors.production_order_postpress_lines.company_id IS 'Identificador de la empresa dueña del registro';
COMMENT ON COLUMN indicolors.production_order_postpress_lines.record_id IS 'Identificador del registro de Terminados/Acabados al que pertenece la línea (FK a production_order_postpress_records)';
COMMENT ON COLUMN indicolors.production_order_postpress_lines.catalog_item_id IS 'Referencia lógica a finished_products.finished_product_id o finishing_processes.finishing_process_id, según el type del registro padre; validar en el Service, no hay FK física por ser polimórfico';
COMMENT ON COLUMN indicolors.production_order_postpress_lines.item_name IS 'Snapshot del nombre del ítem de catálogo al momento de guardar';
COMMENT ON COLUMN indicolors.production_order_postpress_lines.source IS 'Origen de selección del ítem: catalog (select completo) | quick-access (acceso rápido)';
COMMENT ON COLUMN indicolors.production_order_postpress_lines.value_per_cm2 IS 'Snapshot del valor por cm² del ítem de catálogo';
COMMENT ON COLUMN indicolors.production_order_postpress_lines.min_cost IS 'Snapshot del costo mínimo del ítem de catálogo';
COMMENT ON COLUMN indicolors.production_order_postpress_lines.area_factor IS 'Factor de área usado en el cálculo del precio';
COMMENT ON COLUMN indicolors.production_order_postpress_lines.good_sizes IS 'Cantidad de piezas buenas sobre las que se calcula el costeo';
COMMENT ON COLUMN indicolors.production_order_postpress_lines.calculated_price IS 'Precio calculado en servidor antes de aplicar el costo mínimo';
COMMENT ON COLUMN indicolors.production_order_postpress_lines.charged_price IS 'Precio finalmente cobrado (igual a calculated_price o a min_cost si aplica)';
COMMENT ON COLUMN indicolors.production_order_postpress_lines.applied_min_cost IS 'True si se cobró el costo mínimo del catálogo en vez del precio calculado';
COMMENT ON COLUMN indicolors.production_order_postpress_lines.positive IS 'Solo aplica cuando el registro padre es type=FINISHED_PRODUCT y el ítem es Reserva UV';
COMMENT ON COLUMN indicolors.production_order_postpress_lines.cliche IS 'Solo aplica cuando el registro padre es type=FINISHED_PRODUCT y el ítem es Estampado';
COMMENT ON COLUMN indicolors.production_order_postpress_lines.pricing_mode IS 'Modo de cobro de la línea: CM2 (área × valor cm² × tamaños buenos) o THOUSAND (Tarifas por millar por tramos)';
COMMENT ON COLUMN indicolors.production_order_postpress_lines.thousand_rate_id IS 'Primer tramo de la tarifa por millar usada (pricing_mode=THOUSAND); NULL en CM2';
COMMENT ON COLUMN indicolors.production_order_postpress_lines.created_at IS 'Fecha y hora de creación del registro';

GRANT ALL PRIVILEGES ON TABLE indicolors.production_order_postpress_lines TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.production_order_postpress_lines TO indicolors_app;

-- ============================================
-- 35.1 ETAPAS TERCERIZADAS DE LA ORDEN (brokered / outside work)
-- ============================================
CREATE TABLE indicolors.production_order_outsourced_stages (
    production_order_outsourced_stage_id CHARACTER VARYING(64)       NOT NULL DEFAULT gen_random_uuid()::text,
    company_id                           CHARACTER VARYING(64)       NOT NULL,
    production_order_id                  CHARACTER VARYING(64)       NOT NULL,
    stage                                CHARACTER VARYING(30)       NOT NULL,
    enabled                              BOOLEAN                     NOT NULL DEFAULT TRUE,
    vendor_cost                          NUMERIC(14,2)               NOT NULL DEFAULT 0,
    markup_percent                       NUMERIC(8,2)                NOT NULL DEFAULT 0,
    sell_price                           NUMERIC(14,2)               NOT NULL DEFAULT 0,
    supplier_id                          CHARACTER VARYING(64),
    supplier_name                        CHARACTER VARYING(200),

    quoted_at                            DATE,
    quantity                             INTEGER                     NOT NULL DEFAULT 0,
    cost_responsible_user_id             CHARACTER VARYING(64),
    cost_responsible_user_name           CHARACTER VARYING(200),
    quote_valid_until                    DATE,

    sent_at                              DATE,
    sent_description                     CHARACTER VARYING(1000),
    expected_return_at                   DATE,

    received_at                          DATE,
    received_by_user_id                  CHARACTER VARYING(64),
    fulfillment_status                   CHARACTER VARYING(20)       NOT NULL DEFAULT 'PENDING',

    created_at                           TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    updated_at                           TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),

    CONSTRAINT production_order_outsourced_stages_pkey PRIMARY KEY (production_order_outsourced_stage_id),
    CONSTRAINT production_order_outsourced_stages_order_stage_unique UNIQUE (production_order_id, stage),
    CONSTRAINT production_order_outsourced_stages_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT production_order_outsourced_stages_order_fk
        FOREIGN KEY (production_order_id) REFERENCES indicolors.production_orders (production_order_id) ON DELETE CASCADE,
    CONSTRAINT production_order_outsourced_stages_stage_check CHECK (
        stage IN ('PREPRESS', 'CUTTING', 'PRINTING', 'FINISHED_PRODUCTS', 'FINISHING_PROCESSES')
    ),
    CONSTRAINT production_order_outsourced_stages_vendor_cost_check CHECK (vendor_cost >= 0),
    CONSTRAINT production_order_outsourced_stages_markup_check CHECK (markup_percent >= 0),
    CONSTRAINT production_order_outsourced_stages_sell_price_check CHECK (sell_price >= 0),
    CONSTRAINT production_order_outsourced_stages_quantity_check CHECK (quantity >= 0),
    CONSTRAINT production_order_outsourced_stages_fulfillment_check CHECK (
        fulfillment_status IN ('PENDING', 'DISPATCHED', 'IN_PROGRESS', 'COMPLETED')
    )
);

CREATE INDEX idx_production_order_outsourced_stages_company_id
    ON indicolors.production_order_outsourced_stages (company_id);
CREATE INDEX idx_production_order_outsourced_stages_order_id
    ON indicolors.production_order_outsourced_stages (production_order_id);
CREATE INDEX idx_production_order_outsourced_stages_fulfillment
    ON indicolors.production_order_outsourced_stages (company_id, fulfillment_status)
    WHERE enabled = TRUE;

COMMENT ON TABLE indicolors.production_order_outsourced_stages IS
    'Etapa ejecutada por proveedor externo; cobro al cliente = sell_price (costo × markup). Ciclo PENDING→DISPATCHED→IN_PROGRESS→COMPLETED. Máximo 1 por etapa.';
COMMENT ON COLUMN indicolors.production_order_outsourced_stages.stage IS
    'PREPRESS|CUTTING|PRINTING|FINISHED_PRODUCTS|FINISHING_PROCESSES';
COMMENT ON COLUMN indicolors.production_order_outsourced_stages.vendor_cost IS
    'Costo pactado con el proveedor (COP)';
COMMENT ON COLUMN indicolors.production_order_outsourced_stages.markup_percent IS
    'Markup % sobre vendor_cost';
COMMENT ON COLUMN indicolors.production_order_outsourced_stages.sell_price IS
    'Cobro al cliente de la etapa; si enabled, sustituye el cobro interno en totalToCharge';
COMMENT ON COLUMN indicolors.production_order_outsourced_stages.supplier_id IS
    'Id del proveedor en directorio (opcional)';
COMMENT ON COLUMN indicolors.production_order_outsourced_stages.quoted_at IS
    'Fecha del acuerdo/registro de cotización con el proveedor';
COMMENT ON COLUMN indicolors.production_order_outsourced_stages.quantity IS
    'Cantidad a tercerizar (unidades de la etapa)';
COMMENT ON COLUMN indicolors.production_order_outsourced_stages.cost_responsible_user_id IS
    'Usuario de la litografía que autoriza/gestiona el costo con el proveedor';
COMMENT ON COLUMN indicolors.production_order_outsourced_stages.quote_valid_until IS
    'Fecha límite de vigencia de la cotización del proveedor';
COMMENT ON COLUMN indicolors.production_order_outsourced_stages.sent_at IS
    'Fecha de envío/entrega del trabajo al proveedor';
COMMENT ON COLUMN indicolors.production_order_outsourced_stages.sent_description IS
    'Qué se entrega de la etapa al proveedor';
COMMENT ON COLUMN indicolors.production_order_outsourced_stages.expected_return_at IS
    'Fecha límite esperada de retorno del proveedor';
COMMENT ON COLUMN indicolors.production_order_outsourced_stages.received_at IS
    'Fecha en que producción/admin registra la recepción del trabajo';
COMMENT ON COLUMN indicolors.production_order_outsourced_stages.received_by_user_id IS
    'Usuario (producción/admin) que registró la recepción';
COMMENT ON COLUMN indicolors.production_order_outsourced_stages.fulfillment_status IS
    'PENDING=pendiente; DISPATCHED=envío proveedor; IN_PROGRESS=en proceso proveedor; COMPLETED=finalizado proveedor';

GRANT ALL PRIVILEGES ON TABLE indicolors.production_order_outsourced_stages TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.production_order_outsourced_stages TO indicolors_app;

-- ============================================
-- 35.1 PRODUCTION_ORDER_OUTSOURCED_ITEM_USAGES
-- Tercerización por plancha (preprensa/corte/impresión) o plancha × ítem (terminados/acabados).
-- Varios ítems pueden compartir el mismo proveedor con costo/markup independientes.
-- En preprensa/corte/impresión: una fila por plancha (catalog_item_id = '__plate__').
-- El agregado por etapa sigue en production_order_outsourced_stages.
-- ============================================
CREATE TABLE indicolors.production_order_outsourced_item_usages (
    production_order_outsourced_item_usage_id CHARACTER VARYING(64)       NOT NULL DEFAULT gen_random_uuid()::text,
    company_id                                CHARACTER VARYING(64)       NOT NULL,
    production_order_id                       CHARACTER VARYING(64)       NOT NULL,
    phase                                     CHARACTER VARYING(20)       NOT NULL,
    plate_id                                  CHARACTER VARYING(64)       NOT NULL,
    catalog_item_id                           CHARACTER VARYING(64)       NOT NULL,
    catalog_item_name_snapshot                CHARACTER VARYING(150),
    supplier_id                               CHARACTER VARYING(64)       NOT NULL,
    supplier_name                             CHARACTER VARYING(200),
    vendor_cost                               NUMERIC(14,2)               NOT NULL DEFAULT 0,
    markup_percent                            NUMERIC(8,2)                NOT NULL DEFAULT 0,
    sell_price                                NUMERIC(14,2)               NOT NULL DEFAULT 0,
    created_at                                TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    updated_at                                TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),

    CONSTRAINT production_order_outsourced_item_usages_pkey
        PRIMARY KEY (production_order_outsourced_item_usage_id),
    CONSTRAINT production_order_outsourced_item_usages_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT production_order_outsourced_item_usages_order_fk
        FOREIGN KEY (production_order_id) REFERENCES indicolors.production_orders (production_order_id) ON DELETE CASCADE,
    CONSTRAINT production_order_outsourced_item_usages_phase_check
        CHECK (phase IN ('preprensa', 'corte-papel', 'impresion', 'terminados', 'acabados')),
    CONSTRAINT production_order_outsourced_item_usages_vendor_cost_check CHECK (vendor_cost >= 0),
    CONSTRAINT production_order_outsourced_item_usages_markup_check CHECK (markup_percent >= 0),
    CONSTRAINT production_order_outsourced_item_usages_sell_price_check CHECK (sell_price >= 0)
);

CREATE UNIQUE INDEX uq_production_order_outsourced_item_usage_slot
    ON indicolors.production_order_outsourced_item_usages (production_order_id, phase, plate_id, catalog_item_id);

CREATE INDEX idx_production_order_outsourced_item_usages_company_id
    ON indicolors.production_order_outsourced_item_usages (company_id);
CREATE INDEX idx_production_order_outsourced_item_usages_order_id
    ON indicolors.production_order_outsourced_item_usages (production_order_id);
CREATE INDEX idx_production_order_outsourced_item_usages_phase
    ON indicolors.production_order_outsourced_item_usages (production_order_id, phase);
CREATE INDEX idx_production_order_outsourced_item_usages_plate
    ON indicolors.production_order_outsourced_item_usages (production_order_id, phase, plate_id);

COMMENT ON TABLE indicolors.production_order_outsourced_item_usages IS
    'Tercerización cotizada por plancha (preprensa/corte/impresión) o plancha×ítem (terminados/acabados). El cobro agregado vive en production_order_outsourced_stages.';
COMMENT ON COLUMN indicolors.production_order_outsourced_item_usages.phase IS
    'preprensa|corte-papel|impresion|terminados|acabados (mismo dominio que machine_usage.phase)';
COMMENT ON COLUMN indicolors.production_order_outsourced_item_usages.plate_id IS
    'Plancha / corteRowKey (también en preprensa, corte e impresión)';
COMMENT ON COLUMN indicolors.production_order_outsourced_item_usages.catalog_item_id IS
    'Id de catálogo del terminado/acabado, o ''__plate__'' cuando el slot es solo por plancha';
COMMENT ON COLUMN indicolors.production_order_outsourced_item_usages.catalog_item_name_snapshot IS
    'Etiqueta UI del ítem al cotizar (plancha · nombre)';
COMMENT ON COLUMN indicolors.production_order_outsourced_item_usages.supplier_id IS
    'Id del proveedor en directorio';
COMMENT ON COLUMN indicolors.production_order_outsourced_item_usages.vendor_cost IS
    'Costo pactado con el proveedor para este ítem (COP)';
COMMENT ON COLUMN indicolors.production_order_outsourced_item_usages.markup_percent IS
    'Markup % sobre vendor_cost';
COMMENT ON COLUMN indicolors.production_order_outsourced_item_usages.sell_price IS
    'Cobro al cliente del ítem = vendor_cost × (1 + markup_percent/100)';

GRANT ALL PRIVILEGES ON TABLE indicolors.production_order_outsourced_item_usages TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.production_order_outsourced_item_usages TO indicolors_app;

-- ============================================
-- MÓDULO ESTACIÓN — Bitácora operativa de planta
-- Ver: PROMPT_BASE_DATOS_ESTACION_COMPLETO.md
-- ============================================

-- ============================================
-- 36. CREAR TABLA BITÁCORA OPERATIVA DE ESTACIÓN (append-only, fuente de verdad)
-- ============================================
CREATE TABLE indicolors.station_operation_events (
    station_operation_event_id   CHARACTER VARYING(64)       NOT NULL DEFAULT gen_random_uuid()::text,
    company_id                   CHARACTER VARYING(64)       NOT NULL,
    production_order_id          CHARACTER VARYING(64),
    client_id                    CHARACTER VARYING(64),
    user_id                      CHARACTER VARYING(64)       NOT NULL,
    actor_user_id                CHARACTER VARYING(64)       NOT NULL,
    actor_name                   CHARACTER VARYING(255),
    work_name                    CHARACTER VARYING(150),
    phase                        CHARACTER VARYING(32)       NOT NULL,
    process_key                  CHARACTER VARYING(128)      NOT NULL,
    catalog_item_kind            CHARACTER VARYING(16),  -- terminado | acabado
    catalog_item_id              CHARACTER VARYING(64),  -- FK lógica a production_order_postpress_lines.catalog_item_id (catálogo maestro); no hay FK física, ver comentario de columna
    catalog_item_label           CHARACTER VARYING(255),
    event_type                   CHARACTER VARYING(32)       NOT NULL,  -- asignacion|cambio_estado_orden|entrega_parcial|entrega_total|avance_unidades|marca_horario|inicio_fase|fin_fase|paro|reanudacion
    occurred_at                  TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    units                        INTEGER,
    pause_reason                 CHARACTER VARYING(64),
    note                         TEXT,
    production_status_snapshot   CHARACTER VARYING(64),
    order_status_snapshot        CHARACTER VARYING(64),
    is_shift_event                BOOLEAN                     NOT NULL DEFAULT FALSE,

    created_at                   TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),

    CONSTRAINT station_operation_events_pkey PRIMARY KEY (station_operation_event_id),
    CONSTRAINT station_operation_events_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT station_operation_events_order_fk
        FOREIGN KEY (production_order_id) REFERENCES indicolors.production_orders (production_order_id),
    CONSTRAINT station_operation_events_client_fk
        FOREIGN KEY (client_id) REFERENCES indicolors.clients (client_id),
    CONSTRAINT station_operation_events_user_fk
        FOREIGN KEY (user_id) REFERENCES indicolors.users (user_id),
    CONSTRAINT station_operation_events_actor_user_fk
        FOREIGN KEY (actor_user_id) REFERENCES indicolors.users (user_id),
    CONSTRAINT station_operation_events_order_or_shift_check
        CHECK (production_order_id IS NOT NULL OR is_shift_event = TRUE),
    CONSTRAINT station_operation_events_event_type_check CHECK (
        event_type IN (
            'asignacion', 'cambio_estado_orden', 'entrega_parcial', 'entrega_total',
            'avance_unidades', 'marca_horario', 'inicio_fase', 'fin_fase',
            'paro', 'reanudacion'
        )
    ),
    CONSTRAINT station_operation_events_catalog_item_kind_check
        CHECK (catalog_item_kind IS NULL OR catalog_item_kind IN ('terminado', 'acabado'))
);

CREATE INDEX idx_station_operation_events_company_id ON indicolors.station_operation_events (company_id);
CREATE INDEX idx_station_operation_events_order_time ON indicolors.station_operation_events (company_id, production_order_id, occurred_at DESC);
CREATE INDEX idx_station_operation_events_user_time ON indicolors.station_operation_events (company_id, user_id, occurred_at DESC);
CREATE INDEX idx_station_operation_events_client_time ON indicolors.station_operation_events (company_id, client_id, occurred_at DESC);
CREATE INDEX idx_station_operation_events_process ON indicolors.station_operation_events (production_order_id, process_key, occurred_at DESC);
CREATE INDEX idx_station_operation_events_catalog_item ON indicolors.station_operation_events (production_order_id, catalog_item_kind, catalog_item_id, occurred_at DESC)
    WHERE catalog_item_id IS NOT NULL;
CREATE INDEX idx_station_operation_events_event_type ON indicolors.station_operation_events (company_id, event_type, occurred_at DESC);
CREATE INDEX idx_station_operation_events_shift ON indicolors.station_operation_events (company_id, user_id, occurred_at DESC)
    WHERE is_shift_event = TRUE;
CREATE INDEX idx_station_operation_events_occurred_at_brin
    ON indicolors.station_operation_events USING BRIN (occurred_at);

COMMENT ON TABLE indicolors.station_operation_events IS 'Bitácora operativa append-only del módulo Estación: cada fila es un hecho ocurrido en planta (avance, pausa, entrega, jornada). No admite UPDATE ni DELETE en producción; correcciones = nuevo evento con note explicativa';

COMMENT ON COLUMN indicolors.station_operation_events.station_operation_event_id IS
    'Identificador único del evento (UUID en texto)';
COMMENT ON COLUMN indicolors.station_operation_events.company_id IS 'Identificador de la empresa dueña del evento';
COMMENT ON COLUMN indicolors.station_operation_events.production_order_id IS 'Identificador de la Orden de Producción asociada; NULL solo si is_shift_event = TRUE (jornada sin OP)';
COMMENT ON COLUMN indicolors.station_operation_events.client_id IS 'Snapshot del cliente de la OP al momento de insertar; obligatorio si hay OP';
COMMENT ON COLUMN indicolors.station_operation_events.user_id IS 'Operario asignado al proceso sobre el que ocurre el evento';
COMMENT ON COLUMN indicolors.station_operation_events.actor_user_id IS 'Usuario que ejecutó la acción (tomado del JWT), puede diferir del operario asignado';
COMMENT ON COLUMN indicolors.station_operation_events.actor_name IS 'Snapshot del nombre del actor al momento de insertar (reportes históricos)';
COMMENT ON COLUMN indicolors.station_operation_events.work_name IS 'Snapshot del nombre del trabajo/pieza de la OP al momento de insertar';
COMMENT ON COLUMN indicolors.station_operation_events.phase IS 'Etapa del wizard sobre la que ocurre el evento (preprensa, corte-papel, impresion, terminados, acabados, jornada)';
COMMENT ON COLUMN indicolors.station_operation_events.process_key IS 'Clave exacta del proceso o ítem: nombre de fase, fase plural de catálogo, terminado:{catalogItemId}, acabado:{catalogItemId} o jornada. El catalogItemId es el id del catálogo maestro (mismo valor que production_order_postpress_lines.catalog_item_id), no el id de production_order_postpress_records';
COMMENT ON COLUMN indicolors.station_operation_events.catalog_item_kind IS 'Tipo de ítem de catálogo cuando process_key referencia uno: terminado | acabado';
COMMENT ON COLUMN indicolors.station_operation_events.catalog_item_id IS 'Referencia lógica al catálogo maestro de Terminados/Acabados (mismo valor que production_order_postpress_lines.catalog_item_id); sin FK física por no ser una tabla única de origen, validar en el Service que exista al menos una línea de la OP con este catalog_item_id';
COMMENT ON COLUMN indicolors.station_operation_events.catalog_item_label IS 'Snapshot de la etiqueta del ítem de catálogo al momento de insertar';
COMMENT ON COLUMN indicolors.station_operation_events.event_type IS 'Tipo de hecho operativo registrado';
COMMENT ON COLUMN indicolors.station_operation_events.occurred_at IS 'Fecha/hora del hecho operativo (puede venir del cliente; el backend valida que no sea futuro lejano)';
COMMENT ON COLUMN indicolors.station_operation_events.units IS 'Unidades involucradas; solo aplica en avance_unidades, entrega_parcial y entrega_total';
COMMENT ON COLUMN indicolors.station_operation_events.pause_reason IS 'Motivo de la pausa; solo aplica en paro y marca_horario';
COMMENT ON COLUMN indicolors.station_operation_events.note IS 'Nota libre; usada también para explicar correcciones sobre eventos previos';
COMMENT ON COLUMN indicolors.station_operation_events.production_status_snapshot IS 'Snapshot del estado de producción en planta al momento del evento';
COMMENT ON COLUMN indicolors.station_operation_events.order_status_snapshot IS 'Snapshot de production_orders.status al momento del evento';
COMMENT ON COLUMN indicolors.station_operation_events.is_shift_event IS 'True=evento de jornada laboral sin OP asociada (orderId = __jornada__ en el SPA)';
COMMENT ON COLUMN indicolors.station_operation_events.created_at IS 'Fecha y hora de persistencia del registro (distinta de occurred_at)';

GRANT ALL PRIVILEGES ON TABLE indicolors.station_operation_events TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.station_operation_events TO indicolors_app;

-- ============================================
-- 37. CREAR TABLA INTERVALOS DE OPERACIÓN DE ESTACIÓN (derivada, para reportes de tiempo)
-- ============================================
CREATE TABLE indicolors.station_operation_intervals (
    station_operation_interval_id CHARACTER VARYING(64)       NOT NULL DEFAULT gen_random_uuid()::text,
    company_id                    CHARACTER VARYING(64)       NOT NULL,
    production_order_id           CHARACTER VARYING(64),
    client_id                     CHARACTER VARYING(64),
    user_id                       CHARACTER VARYING(64)       NOT NULL,
    process_key                   CHARACTER VARYING(128),
    phase                         CHARACTER VARYING(32),
    catalog_item_id               CHARACTER VARYING(64),  -- FK lógica a production_order_postpress_lines.catalog_item_id (catálogo maestro); no hay FK física
    interval_kind                 CHARACTER VARYING(16)       NOT NULL,  -- labor | pause | shift
    started_at                    TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    ended_at                      TIMESTAMP WITHOUT TIME ZONE,
    duration_ms                   BIGINT,
    pause_reason                  CHARACTER VARYING(64),
    note                          TEXT,
    opened_by_event_id            CHARACTER VARYING(64)       NOT NULL,
    closed_by_event_id            CHARACTER VARYING(64),
    is_open                       BOOLEAN                     NOT NULL DEFAULT TRUE,

    created_at                    TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),

    CONSTRAINT station_operation_intervals_pkey PRIMARY KEY (station_operation_interval_id),
    CONSTRAINT station_operation_intervals_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT station_operation_intervals_order_fk
        FOREIGN KEY (production_order_id) REFERENCES indicolors.production_orders (production_order_id),
    CONSTRAINT station_operation_intervals_client_fk
        FOREIGN KEY (client_id) REFERENCES indicolors.clients (client_id),
    CONSTRAINT station_operation_intervals_user_fk
        FOREIGN KEY (user_id) REFERENCES indicolors.users (user_id),
    CONSTRAINT station_operation_intervals_opened_by_event_fk
        FOREIGN KEY (opened_by_event_id) REFERENCES indicolors.station_operation_events (station_operation_event_id),
    CONSTRAINT station_operation_intervals_closed_by_event_fk
        FOREIGN KEY (closed_by_event_id) REFERENCES indicolors.station_operation_events (station_operation_event_id),
    CONSTRAINT station_operation_intervals_kind_check
        CHECK (interval_kind IN ('labor', 'pause', 'shift')),
    CONSTRAINT station_operation_intervals_duration_check
        CHECK (duration_ms IS NULL OR duration_ms >= 0),
    CONSTRAINT station_operation_intervals_open_consistency_check
        CHECK (is_open = FALSE OR (ended_at IS NULL AND closed_by_event_id IS NULL))
);

CREATE INDEX idx_station_operation_intervals_user_range ON indicolors.station_operation_intervals (company_id, user_id, started_at, ended_at);
CREATE INDEX idx_station_operation_intervals_order_process ON indicolors.station_operation_intervals (production_order_id, process_key, started_at)
    WHERE production_order_id IS NOT NULL;
CREATE INDEX idx_station_operation_intervals_catalog_item ON indicolors.station_operation_intervals (production_order_id, catalog_item_id, started_at)
    WHERE catalog_item_id IS NOT NULL;
CREATE INDEX idx_station_operation_intervals_open ON indicolors.station_operation_intervals (company_id, user_id, is_open)
    WHERE is_open = TRUE;
CREATE INDEX idx_station_operation_intervals_started_at_brin
    ON indicolors.station_operation_intervals USING BRIN (started_at);

COMMENT ON TABLE indicolors.station_operation_intervals IS 'Intervalos de labor/pausa/jornada materializados a partir de station_operation_events, para reportes de tiempo sin recalcular en cada request. Se puebla en la misma transacción del evento (servicio de aplicación) o vía trigger';

COMMENT ON COLUMN indicolors.station_operation_intervals.station_operation_interval_id IS
    'Identificador único del intervalo (UUID en texto)';
COMMENT ON COLUMN indicolors.station_operation_intervals.company_id IS 'Identificador de la empresa dueña del intervalo';
COMMENT ON COLUMN indicolors.station_operation_intervals.production_order_id IS 'Identificador de la Orden de Producción asociada; NULL en intervalos de jornada (shift)';
COMMENT ON COLUMN indicolors.station_operation_intervals.client_id IS 'Snapshot del cliente de la OP asociada';
COMMENT ON COLUMN indicolors.station_operation_intervals.user_id IS 'Operario dueño del intervalo';
COMMENT ON COLUMN indicolors.station_operation_intervals.process_key IS 'Clave del proceso o ítem al que pertenece el intervalo (ver process_key en station_operation_events)';
COMMENT ON COLUMN indicolors.station_operation_intervals.phase IS 'Etapa del wizard a la que pertenece el intervalo';
COMMENT ON COLUMN indicolors.station_operation_intervals.catalog_item_id IS 'Referencia lógica al catálogo maestro de Terminados/Acabados (mismo valor que production_order_postpress_lines.catalog_item_id); sin FK física, validar en el Service';
COMMENT ON COLUMN indicolors.station_operation_intervals.interval_kind IS 'Tipo de intervalo: labor (trabajo activo) | pause (paro) | shift (jornada)';
COMMENT ON COLUMN indicolors.station_operation_intervals.started_at IS 'Inicio del intervalo';
COMMENT ON COLUMN indicolors.station_operation_intervals.ended_at IS 'Fin del intervalo; NULL mientras is_open = TRUE';
COMMENT ON COLUMN indicolors.station_operation_intervals.duration_ms IS 'Duración en milisegundos, calculada al cerrar el intervalo';
COMMENT ON COLUMN indicolors.station_operation_intervals.pause_reason IS 'Motivo de la pausa; solo aplica cuando interval_kind = pause';
COMMENT ON COLUMN indicolors.station_operation_intervals.note IS 'Nota libre asociada al intervalo';
COMMENT ON COLUMN indicolors.station_operation_intervals.opened_by_event_id IS
    'Evento de station_operation_events que abrió el intervalo';
COMMENT ON COLUMN indicolors.station_operation_intervals.closed_by_event_id IS
    'Evento de station_operation_events que cerró el intervalo';
COMMENT ON COLUMN indicolors.station_operation_intervals.is_open IS 'True=el intervalo sigue abierto (sin ended_at ni closed_by_event_id)';
COMMENT ON COLUMN indicolors.station_operation_intervals.created_at IS 'Fecha y hora de creación del registro';

GRANT ALL PRIVILEGES ON TABLE indicolors.station_operation_intervals TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.station_operation_intervals TO indicolors_app;

-- ============================================
-- 38. CREAR TABLA PROGRESO AGREGADO DE PROCESO DE ESTACIÓN (opcional, performance de inbox)
-- ============================================
CREATE TABLE indicolors.station_process_progress (
    company_id            CHARACTER VARYING(64)       NOT NULL,
    production_order_id   CHARACTER VARYING(64)       NOT NULL,
    process_key           CHARACTER VARYING(128)      NOT NULL,
    user_id               CHARACTER VARYING(64)       NOT NULL,
    phase                 CHARACTER VARYING(32)       NOT NULL,
    catalog_item_id       CHARACTER VARYING(64),  -- FK lógica a production_order_postpress_lines.catalog_item_id (catálogo maestro); no hay FK física
    total_units           INTEGER                     NOT NULL DEFAULT 0,
    completed_units       INTEGER                     NOT NULL DEFAULT 0,
    delivered_units       INTEGER                     NOT NULL DEFAULT 0,
    status                CHARACTER VARYING(16)       NOT NULL DEFAULT 'pendiente',
    last_event_at         TIMESTAMP WITHOUT TIME ZONE,

    created_at             TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    updated_at             TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),

    CONSTRAINT station_process_progress_pkey PRIMARY KEY (production_order_id, process_key),
    CONSTRAINT station_process_progress_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT station_process_progress_order_fk
        FOREIGN KEY (production_order_id) REFERENCES indicolors.production_orders (production_order_id) ON DELETE CASCADE,
    CONSTRAINT station_process_progress_user_fk
        FOREIGN KEY (user_id) REFERENCES indicolors.users (user_id),
    CONSTRAINT station_process_progress_status_check
        CHECK (status IN ('pendiente', 'en-proceso', 'terminado')),
    CONSTRAINT station_process_progress_units_check
        CHECK (total_units >= 0 AND completed_units >= 0 AND delivered_units >= 0)
);

CREATE INDEX idx_station_process_progress_user ON indicolors.station_process_progress (company_id, user_id, status);
CREATE INDEX idx_station_process_progress_company_id ON indicolors.station_process_progress (company_id);

COMMENT ON TABLE indicolors.station_process_progress IS 'Agregados de progreso por proceso/ítem de una OP, para inbox y listados rápidos; se recalcula desde station_operation_events y se actualiza en la misma transacción que inserta el evento. Opcional en v1: la UI puede calcular desde eventos si esta tabla no existe';

COMMENT ON COLUMN indicolors.station_process_progress.company_id IS 'Identificador de la empresa dueña del registro';
COMMENT ON COLUMN indicolors.station_process_progress.production_order_id IS 'Identificador de la Orden de Producción a la que pertenece el proceso';
COMMENT ON COLUMN indicolors.station_process_progress.process_key IS 'Clave del proceso o ítem agregado (ver process_key en station_operation_events)';
COMMENT ON COLUMN indicolors.station_process_progress.user_id IS 'Operario asignado al proceso';
COMMENT ON COLUMN indicolors.station_process_progress.phase IS 'Etapa del wizard a la que pertenece el proceso';
COMMENT ON COLUMN indicolors.station_process_progress.catalog_item_id IS 'Referencia lógica al catálogo maestro de Terminados/Acabados (mismo valor que production_order_postpress_lines.catalog_item_id); sin FK física, validar en el Service';
COMMENT ON COLUMN indicolors.station_process_progress.total_units IS 'Unidades totales esperadas para el proceso/ítem';
COMMENT ON COLUMN indicolors.station_process_progress.completed_units IS 'Unidades procesadas acumuladas (avance_unidades)';
COMMENT ON COLUMN indicolors.station_process_progress.delivered_units IS 'Unidades entregadas acumuladas (entrega_parcial/entrega_total)';
COMMENT ON COLUMN indicolors.station_process_progress.status IS 'Estado agregado del proceso/ítem: pendiente | en-proceso | terminado';
COMMENT ON COLUMN indicolors.station_process_progress.last_event_at IS 'occurred_at del último evento que actualizó este agregado';
COMMENT ON COLUMN indicolors.station_process_progress.created_at IS 'Fecha y hora de creación del registro';
COMMENT ON COLUMN indicolors.station_process_progress.updated_at IS 'Fecha y hora de la última actualización del registro';

GRANT ALL PRIVILEGES ON TABLE indicolors.station_process_progress TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.station_process_progress TO indicolors_app;

-- Agregado de cantidad disponible por OP (módulo Estación). Una fila por orden.
CREATE TABLE indicolors.station_order_progress (
    company_id            CHARACTER VARYING(64)       NOT NULL,
    production_order_id   CHARACTER VARYING(64)       NOT NULL,
    cantidad_disponible   INTEGER                     NOT NULL DEFAULT 0,
    updated_at            TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),

    CONSTRAINT station_order_progress_pkey PRIMARY KEY (production_order_id),
    CONSTRAINT station_order_progress_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT station_order_progress_order_fk
        FOREIGN KEY (production_order_id) REFERENCES indicolors.production_orders (production_order_id) ON DELETE CASCADE,
    CONSTRAINT station_order_progress_cantidad_check
        CHECK (cantidad_disponible >= 0)
);

CREATE INDEX idx_station_order_progress_company
    ON indicolors.station_order_progress (company_id, cantidad_disponible);

COMMENT ON TABLE indicolors.station_order_progress IS
    'Agregado de cantidad disponible para entrega comercial por OP. cantidad_disponible = MIN(unidades procesadas por proceso real de la OP); no resta pedidos OPE. Se recalcula en escrituras (AVANCE, tercerización, cierre), no en GET.';

COMMENT ON COLUMN indicolors.station_order_progress.company_id IS 'Empresa dueña del registro (multi-tenant)';
COMMENT ON COLUMN indicolors.station_order_progress.production_order_id IS 'OP (PK; una fila por orden)';
COMMENT ON COLUMN indicolors.station_order_progress.cantidad_disponible IS
    'Unidades disponibles para pedidos comerciales (≥ 0). GET /list y GET /get leen este valor persistido.';
COMMENT ON COLUMN indicolors.station_order_progress.updated_at IS 'Última actualización del agregado';

GRANT ALL PRIVILEGES ON TABLE indicolors.station_order_progress TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.station_order_progress TO indicolors_app;

-- ============================================
-- MÓDULO PEDIDOS / CUENTAS POR COBRAR / ABONOS
-- Continuación de Script_Crear_BD.sql (después de la sección 38,
-- station_order_progress). Sigue exactamente las mismas convenciones:
-- ids CHARACTER VARYING(64) con gen_random_uuid()::text, company_id en
-- todas las tablas, TIMESTAMP WITHOUT TIME ZONE, comentarios y GRANTs
-- explícitos por tabla.
--
-- Principio de diseño (igual que Estación): las tablas nuevas NO
-- modifican production_orders ni las tablas de Estación. order_deliveries
-- y order_payments son ledgers append-only (fuente de verdad);
-- accounts_receivable es una tabla DERIVADA que se mantiene
-- sincronizada con triggers, en la misma transacción del INSERT, para
-- que nunca pueda desincronizarse por un olvido en el backend.
-- customer_orders es la cabecera 1:1 del pedido comercial (ODP-{n}), creada
-- al pasar la OP a IN_PROGRESS* (distinta de production_orders).
-- ============================================

-- ============================================
-- 38.0 CREAR TABLA SECUENCIA DE NÚMEROS ODP DE PEDIDO (customer_orders.odp_number)
-- ============================================
CREATE TABLE indicolors.customer_orders_number_sequences (
    company_id  CHARACTER VARYING(64) NOT NULL,
    last_value  BIGINT                NOT NULL DEFAULT 0,
    CONSTRAINT customer_orders_number_sequences_pkey PRIMARY KEY (company_id),
    CONSTRAINT customer_orders_number_sequences_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT customer_orders_number_sequences_last_value_check CHECK (last_value >= 0)
);

COMMENT ON TABLE indicolors.customer_orders_number_sequences IS
    'Último consecutivo de odp_number emitido por compañía; se incrementa al crear un pedido comercial (customer_orders)';
COMMENT ON COLUMN indicolors.customer_orders_number_sequences.company_id IS
    'Identificador de la empresa dueña del contador';
COMMENT ON COLUMN indicolors.customer_orders_number_sequences.last_value IS
    'Último número asignado (el odp_number expuesto es ODP-{last_value})';

GRANT ALL PRIVILEGES ON TABLE indicolors.customer_orders_number_sequences TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.customer_orders_number_sequences TO indicolors_app;

-- ============================================
-- 38.0b CREAR TABLA PEDIDOS COMERCIALES (customer_orders) — 1:1 con production_orders
-- ============================================
CREATE TABLE indicolors.customer_orders (
    customer_order_id              CHARACTER VARYING(64)       NOT NULL DEFAULT gen_random_uuid()::text,
    company_id            CHARACTER VARYING(64)       NOT NULL,
    odp_number            CHARACTER VARYING(32)       NOT NULL,
    production_order_id   CHARACTER VARYING(64)       NOT NULL,
    client_id             CHARACTER VARYING(64)       NOT NULL,
    created_at            TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    created_by            CHARACTER VARYING(64)       NOT NULL,

    CONSTRAINT customer_orders_pkey PRIMARY KEY (customer_order_id),
    CONSTRAINT customer_orders_odp_number_company_unique UNIQUE (company_id, odp_number),
    CONSTRAINT customer_orders_production_order_unique UNIQUE (production_order_id),
    CONSTRAINT customer_orders_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT customer_orders_production_order_fk
        FOREIGN KEY (production_order_id) REFERENCES indicolors.production_orders (production_order_id),
    CONSTRAINT customer_orders_client_fk
        FOREIGN KEY (client_id) REFERENCES indicolors.clients (client_id),
    CONSTRAINT customer_orders_created_by_fk
        FOREIGN KEY (created_by) REFERENCES indicolors.users (user_id),
    CONSTRAINT customer_orders_odp_number_format_check
        CHECK (odp_number ~ '^ODP-[0-9]+$')
);

CREATE INDEX idx_customer_orders_company_id
    ON indicolors.customer_orders (company_id);
CREATE INDEX idx_customer_orders_client_id
    ON indicolors.customer_orders (company_id, client_id);

COMMENT ON TABLE indicolors.customer_orders IS
    'Cabecera de pedido comercial (1:1 con production_orders). Distinto de la OP de planta. Se crea cuando la OP entra a IN_PROGRESS*; no es el ledger de entregas';
COMMENT ON COLUMN indicolors.customer_orders.customer_order_id IS
    'Identificador único (UUID) del pedido comercial';
COMMENT ON COLUMN indicolors.customer_orders.company_id IS
    'Identificador de la empresa dueña del registro';
COMMENT ON COLUMN indicolors.customer_orders.odp_number IS
    'Consecutivo corto del pedido por compañía (ej. ODP-1, ODP-42), generado por el backend; único por compañía';
COMMENT ON COLUMN indicolors.customer_orders.production_order_id IS
    'OP de planta asociada (1:1, forzado por UNIQUE)';
COMMENT ON COLUMN indicolors.customer_orders.client_id IS
    'Cliente snapshot desde production_orders.client_id al crear el pedido';
COMMENT ON COLUMN indicolors.customer_orders.created_at IS
    'Fecha y hora de creación del pedido';
COMMENT ON COLUMN indicolors.customer_orders.created_by IS
    'Usuario que disparó la transición a progreso (y por tanto la creación del pedido)';

GRANT ALL PRIVILEGES ON TABLE indicolors.customer_orders TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.customer_orders TO indicolors_app;

-- ============================================
-- 38.1 CREAR TABLA SECUENCIA DE NÚMEROS ENT DE ENTREGA (consecutivo atómico por empresa)
-- ============================================
CREATE TABLE indicolors.order_delivery_number_sequences (
    company_id  CHARACTER VARYING(64) NOT NULL,
    last_value  BIGINT                NOT NULL DEFAULT 0,
    CONSTRAINT order_delivery_number_sequences_pkey PRIMARY KEY (company_id),
    CONSTRAINT order_delivery_number_sequences_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT order_delivery_number_sequences_last_value_check CHECK (last_value >= 0)
);

COMMENT ON TABLE indicolors.order_delivery_number_sequences IS
    'Consecutivo ENT-{n} por compañía para delivery_number (entregas / reversiones). '
    'Serie propia, distinta de customer_orders_number_sequences (ODP de pedidos) '
    'y de accounts_receivable_number_sequences (CXC).';
COMMENT ON COLUMN indicolors.order_delivery_number_sequences.company_id IS
    'Identificador de la empresa dueña del contador';
COMMENT ON COLUMN indicolors.order_delivery_number_sequences.last_value IS
    'Último número asignado (delivery_number = ENT-{last_value})';

GRANT ALL PRIVILEGES ON TABLE indicolors.order_delivery_number_sequences TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.order_delivery_number_sequences TO indicolors_app;

-- ============================================
-- 39. CREAR TABLA ENTREGAS DE PEDIDO (append-only, fuente de verdad comercial)
-- ============================================
CREATE TABLE indicolors.order_deliveries (
    order_delivery_id     CHARACTER VARYING(64)       NOT NULL DEFAULT gen_random_uuid()::text,
    company_id            CHARACTER VARYING(64)       NOT NULL,
    delivery_number       CHARACTER VARYING(32)       NOT NULL,
    production_order_id   CHARACTER VARYING(64)       NOT NULL,
    client_id             CHARACTER VARYING(64)       NOT NULL,
    seller_id             CHARACTER VARYING(64),

    movement_type         CHARACTER VARYING(16)       NOT NULL DEFAULT 'entrega',  -- entrega | reversion
    delivery_type         CHARACTER VARYING(16)       NOT NULL,  -- parcial | total (subtipo, aplica a ambos movement_type)
    reversed_delivery_id  CHARACTER VARYING(64),  -- obligatorio si movement_type='reversion'
    quantity_delivered    INTEGER                     NOT NULL,
    unit_price            NUMERIC(12,2)               NOT NULL DEFAULT 0,
    total_value           NUMERIC(14,2)               NOT NULL DEFAULT 0,
    available_before      INTEGER                     NOT NULL DEFAULT 0,  -- calculado por trigger, no lo envía el cliente

    work_name_snapshot    CHARACTER VARYING(150),
    client_name_snapshot  CHARACTER VARYING(200),

    delivered_at          TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    delivered_by          CHARACTER VARYING(64)       NOT NULL,
    notes                 TEXT,

    created_at            TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),

    CONSTRAINT order_deliveries_pkey PRIMARY KEY (order_delivery_id),
    CONSTRAINT order_deliveries_delivery_number_company_unique UNIQUE (company_id, delivery_number),
    CONSTRAINT order_deliveries_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT order_deliveries_order_fk
        FOREIGN KEY (production_order_id) REFERENCES indicolors.production_orders (production_order_id),
    CONSTRAINT order_deliveries_client_fk
        FOREIGN KEY (client_id) REFERENCES indicolors.clients (client_id),
    CONSTRAINT order_deliveries_seller_fk
        FOREIGN KEY (seller_id) REFERENCES indicolors.sellers (seller_id),
    CONSTRAINT order_deliveries_delivered_by_fk
        FOREIGN KEY (delivered_by) REFERENCES indicolors.users (user_id),
    CONSTRAINT order_deliveries_reversed_fk
        FOREIGN KEY (reversed_delivery_id) REFERENCES indicolors.order_deliveries (order_delivery_id),
    CONSTRAINT order_deliveries_type_check
        CHECK (delivery_type IN ('parcial', 'total')),
    CONSTRAINT order_deliveries_movement_type_check
        CHECK (movement_type IN ('entrega', 'reversion')),
    CONSTRAINT order_deliveries_reversion_ref_check
        CHECK (movement_type <> 'reversion' OR reversed_delivery_id IS NOT NULL),
    CONSTRAINT order_deliveries_entrega_no_ref_check
        CHECK (movement_type <> 'entrega' OR reversed_delivery_id IS NULL),
    CONSTRAINT order_deliveries_quantity_check
        CHECK (quantity_delivered > 0),
    CONSTRAINT order_deliveries_unit_price_check
        CHECK (unit_price >= 0),
    CONSTRAINT order_deliveries_available_before_check
        CHECK (available_before >= 0),
    CONSTRAINT order_deliveries_delivery_number_format_check
        CHECK (delivery_number ~ '^ENT-[0-9]+$')
);

CREATE INDEX idx_order_deliveries_company_id ON indicolors.order_deliveries (company_id);
CREATE INDEX idx_order_deliveries_order_time ON indicolors.order_deliveries (company_id, production_order_id, delivered_at DESC);
CREATE INDEX idx_order_deliveries_client_time ON indicolors.order_deliveries (company_id, client_id, delivered_at DESC);
CREATE INDEX idx_order_deliveries_seller_time ON indicolors.order_deliveries (company_id, seller_id, delivered_at DESC)
    WHERE seller_id IS NOT NULL;
CREATE INDEX idx_order_deliveries_delivery_number ON indicolors.order_deliveries (company_id, delivery_number);

-- Una sola reversión activa por entrega original (append-only: no se
-- puede anular dos veces la misma entrega).
CREATE UNIQUE INDEX uq_order_deliveries_reversed_once
    ON indicolors.order_deliveries (company_id, reversed_delivery_id)
    WHERE reversed_delivery_id IS NOT NULL;

COMMENT ON TABLE indicolors.order_deliveries IS 'Bitácora append-only de entregas comerciales (parciales/totales) y sus reversiones (movement_type=reversion) de una OP a su cliente/representante. No admite UPDATE ni DELETE en producción; correcciones = nueva fila (reversión) con notes explicativa';

COMMENT ON COLUMN indicolors.order_deliveries.order_delivery_id IS 'Identificador único de la entrega o de su reversión';
COMMENT ON COLUMN indicolors.order_deliveries.company_id IS 'Identificador de la empresa dueña del registro';
COMMENT ON COLUMN indicolors.order_deliveries.delivery_number IS
    'Consecutivo de entrega por compañía (ENT-{n}), generado por el backend; '
    'serie propia distinta de customer_orders.odp_number (ODP) y de cxc_number (CXC). '
    'Único por compañía; cada reversión también recibe el suyo.';
COMMENT ON COLUMN indicolors.order_deliveries.production_order_id IS 'Identificador de la Orden de Producción entregada';
COMMENT ON COLUMN indicolors.order_deliveries.client_id IS 'Cliente que recibe la entrega (snapshot desde production_orders.client_id)';
COMMENT ON COLUMN indicolors.order_deliveries.seller_id IS 'Representante/vendedor asociado a la entrega, si aplica';
COMMENT ON COLUMN indicolors.order_deliveries.movement_type IS 'entrega=movimiento normal que suma disponibilidad entregada | reversion=anulación de una entrega previa que la resta (append-only, nunca UPDATE/DELETE)';
COMMENT ON COLUMN indicolors.order_deliveries.delivery_type IS 'parcial=entrega parcial de unidades | total=entrega final que cierra la OP comercialmente; en una reversión describe el subtipo de la entrega original que se anula';
COMMENT ON COLUMN indicolors.order_deliveries.reversed_delivery_id IS 'order_delivery_id de la entrega original que se anula; obligatorio si movement_type=reversion, y solo puede apuntar a una fila con movement_type=entrega que aún no haya sido revertida';
COMMENT ON COLUMN indicolors.order_deliveries.quantity_delivered IS 'Unidades del movimiento (> 0); en una reversión es la misma cantidad de la entrega original que se está anulando, el trigger la resta';
COMMENT ON COLUMN indicolors.order_deliveries.unit_price IS 'Precio unitario snapshot usado para valorizar esta entrega';
COMMENT ON COLUMN indicolors.order_deliveries.total_value IS 'quantity_delivered * unit_price, calculado por el backend al insertar; en una reversión debe igualar el total_value de la entrega original';
COMMENT ON COLUMN indicolors.order_deliveries.available_before IS 'Unidades disponibles para entrega justo antes de este movimiento; lo calcula el trigger de validación, no lo envía el cliente';
COMMENT ON COLUMN indicolors.order_deliveries.work_name_snapshot IS 'Snapshot de production_orders.work_name al momento de insertar';
COMMENT ON COLUMN indicolors.order_deliveries.client_name_snapshot IS 'Snapshot de clients.name al momento de insertar';
COMMENT ON COLUMN indicolors.order_deliveries.delivered_at IS 'Fecha/hora real de la entrega (puede venir del cliente)';
COMMENT ON COLUMN indicolors.order_deliveries.delivered_by IS 'Usuario que registró la entrega o la reversión';
COMMENT ON COLUMN indicolors.order_deliveries.notes IS 'Nota libre; usada también para explicar anulaciones';
COMMENT ON COLUMN indicolors.order_deliveries.created_at IS 'Fecha y hora de persistencia del registro';

GRANT ALL PRIVILEGES ON TABLE indicolors.order_deliveries TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.order_deliveries TO indicolors_app;

-- ============================================
-- 39.1 CREAR TABLA SECUENCIA DE NÚMEROS ABN (consecutivo atómico por empresa)
-- ============================================
CREATE TABLE indicolors.order_payment_number_sequences (
    company_id  CHARACTER VARYING(64) NOT NULL,
    last_value  BIGINT                NOT NULL DEFAULT 0,
    CONSTRAINT order_payment_number_sequences_pkey PRIMARY KEY (company_id),
    CONSTRAINT order_payment_number_sequences_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT order_payment_number_sequences_last_value_check CHECK (last_value >= 0)
);

COMMENT ON TABLE indicolors.order_payment_number_sequences IS
    'Consecutivo ABN-{n} por compañía para abonos_number (id del agregado de Abonos). '
    'Serie propia; distinta de order_liq_number_sequences (LIQ de movimientos).';
COMMENT ON COLUMN indicolors.order_payment_number_sequences.company_id IS
    'Identificador de la empresa dueña del contador';
COMMENT ON COLUMN indicolors.order_payment_number_sequences.last_value IS
    'Último ABN asignado (abonos_number = ABN-{last_value})';

GRANT ALL PRIVILEGES ON TABLE indicolors.order_payment_number_sequences TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.order_payment_number_sequences TO indicolors_app;

-- ============================================
-- 39.2 CREAR TABLA SECUENCIA LIQ (liquidaciones / payment_number)
-- ============================================
CREATE TABLE indicolors.order_liq_number_sequences (
    company_id  CHARACTER VARYING(64) NOT NULL,
    last_value  BIGINT                NOT NULL DEFAULT 0,
    CONSTRAINT order_liq_number_sequences_pkey PRIMARY KEY (company_id),
    CONSTRAINT order_liq_number_sequences_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT order_liq_number_sequences_last_value_check CHECK (last_value >= 0)
);

COMMENT ON TABLE indicolors.order_liq_number_sequences IS
    'Consecutivo LIQ-{n} por compañía para payment_number (liquidaciones / movimientos). '
    'Serie propia, distinta de order_payment_number_sequences (ABN de cuentas).';
COMMENT ON COLUMN indicolors.order_liq_number_sequences.company_id IS
    'Identificador de la empresa dueña del contador';
COMMENT ON COLUMN indicolors.order_liq_number_sequences.last_value IS
    'Último LIQ asignado (payment_number = LIQ-{last_value})';

GRANT ALL PRIVILEGES ON TABLE indicolors.order_liq_number_sequences TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.order_liq_number_sequences TO indicolors_app;

-- ============================================
-- 39.3 CREAR TABLA SECUENCIA RC (recibos de caja de cliente / receipt_number)
-- ============================================
CREATE TABLE indicolors.order_rc_number_sequences (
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

-- ============================================
-- 40. CREAR TABLA ABONOS DE PEDIDO (append-only, ledger de liquidaciones)
-- ============================================
-- Abonos/pagos append-only (módulo Pedidos / Abonos).
-- Tipos de liquidación: abono | anticipo | retencion | reversion (Opción A, listo para FE).

CREATE TABLE indicolors.order_payments (
    order_payment_id      CHARACTER VARYING(64)       NOT NULL DEFAULT gen_random_uuid()::text,
    company_id            CHARACTER VARYING(64)       NOT NULL,
    payment_number        CHARACTER VARYING(32)       NOT NULL,
    -- Recibo de caja RC-{n}: agrupa las LIQ de un mismo pago repartido entre varias CxC del cliente.
    receipt_number        CHARACTER VARYING(32),
    production_order_id   CHARACTER VARYING(64)       NOT NULL,
    client_id             CHARACTER VARYING(64)       NOT NULL,

    payment_type          CHARACTER VARYING(16)       NOT NULL DEFAULT 'abono',
    payment_concept       CHARACTER VARYING(16)       NOT NULL DEFAULT 'entrega',
    amount                NUMERIC(14,2)               NOT NULL,
    payment_method        CHARACTER VARYING(32)       NOT NULL,
    reference             CHARACTER VARYING(100),
    reversed_payment_id   CHARACTER VARYING(64),

    withholding_type      CHARACTER VARYING(32),
    withholding_base      NUMERIC(14,2),
    withholding_rate      NUMERIC(8,4),
    certificate_ref       CHARACTER VARYING(100),

    -- Reserva para facturación electrónica (imputación futura; sin FK aún).
    -- Distinto de order_cxc_documents (CxC = factura de cartera).
    invoice_id            CHARACTER VARYING(64),

    paid_at               TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    registered_by         CHARACTER VARYING(64)       NOT NULL,
    notes                 TEXT,

    created_at            TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),

    CONSTRAINT order_payments_pkey PRIMARY KEY (order_payment_id),
    CONSTRAINT order_payments_payment_number_company_unique UNIQUE (company_id, payment_number),
    CONSTRAINT order_payments_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT order_payments_order_fk
        FOREIGN KEY (production_order_id) REFERENCES indicolors.production_orders (production_order_id),
    CONSTRAINT order_payments_client_fk
        FOREIGN KEY (client_id) REFERENCES indicolors.clients (client_id),
    CONSTRAINT order_payments_registered_by_fk
        FOREIGN KEY (registered_by) REFERENCES indicolors.users (user_id),
    CONSTRAINT order_payments_reversed_fk
        FOREIGN KEY (reversed_payment_id) REFERENCES indicolors.order_payments (order_payment_id),
    CONSTRAINT order_payments_type_check
        CHECK (payment_type IN ('abono', 'anticipo', 'retencion', 'reversion')),
    CONSTRAINT order_payments_payment_concept_check
        CHECK (payment_concept IN ('entrega', 'extra')),
    CONSTRAINT order_payments_amount_check
        CHECK (amount > 0),
    CONSTRAINT order_payments_method_check
        CHECK (payment_method IN ('efectivo', 'transferencia', 'cheque', 'tarjeta', 'otro', 'retencion')),
    CONSTRAINT order_payments_reversion_ref_check
        CHECK (payment_type <> 'reversion' OR reversed_payment_id IS NOT NULL),
    CONSTRAINT order_payments_non_reversion_no_ref_check
        CHECK (payment_type = 'reversion' OR reversed_payment_id IS NULL),
    CONSTRAINT order_payments_retencion_method_check
        CHECK (payment_type <> 'retencion' OR payment_method = 'retencion'),
    CONSTRAINT order_payments_cash_method_check
        CHECK (payment_type NOT IN ('abono', 'anticipo')
              OR payment_method IN ('efectivo', 'transferencia', 'cheque', 'tarjeta', 'otro')),
    CONSTRAINT order_payments_retencion_fields_check
        CHECK (payment_type <> 'retencion' OR withholding_type IS NOT NULL),
    CONSTRAINT order_payments_withholding_type_check
        CHECK (withholding_type IS NULL
               OR withholding_type IN ('retefuente', 'reteiva', 'reteica', 'otro')),
    CONSTRAINT order_payments_withholding_base_check
        CHECK (withholding_base IS NULL OR withholding_base >= 0),
    CONSTRAINT order_payments_withholding_rate_check
        CHECK (withholding_rate IS NULL OR withholding_rate >= 0),
    CONSTRAINT order_payments_payment_number_format_check
        CHECK (payment_number ~ '^LIQ-[0-9]+$'),
    CONSTRAINT order_payments_receipt_number_format_check
        CHECK (receipt_number IS NULL OR receipt_number ~ '^RC-[0-9]+$')
);

CREATE INDEX idx_order_payments_company_id ON indicolors.order_payments (company_id);
CREATE INDEX idx_order_payments_order_time ON indicolors.order_payments (company_id, production_order_id, paid_at DESC);
CREATE INDEX idx_order_payments_client_time ON indicolors.order_payments (company_id, client_id, paid_at DESC);
CREATE INDEX idx_order_payments_payment_number ON indicolors.order_payments (company_id, payment_number);
CREATE INDEX idx_order_payments_invoice_id ON indicolors.order_payments (company_id, invoice_id)
    WHERE invoice_id IS NOT NULL;
CREATE INDEX idx_order_payments_receipt_number ON indicolors.order_payments (company_id, receipt_number)
    WHERE receipt_number IS NOT NULL;
CREATE UNIQUE INDEX uq_order_payments_reversed_once
    ON indicolors.order_payments (company_id, reversed_payment_id)
    WHERE reversed_payment_id IS NOT NULL;

COMMENT ON TABLE indicolors.order_payments IS
    'Bitácora append-only de liquidaciones (abono/anticipo/retencion) y reversiones contra una OP. Nunca UPDATE/DELETE; anular = nueva fila reversion';

COMMENT ON COLUMN indicolors.order_payments.order_payment_id IS 'Identificador único del movimiento de pago';
COMMENT ON COLUMN indicolors.order_payments.company_id IS 'Identificador de la empresa dueña del registro';
COMMENT ON COLUMN indicolors.order_payments.payment_number IS
    'Consecutivo corto por compañía (LIQ-{n}), generado por el backend. '
    'Serie distinta de abonos_number (ABN-{n}) del agregado.';
COMMENT ON COLUMN indicolors.order_payments.receipt_number IS
    'Recibo de caja (RC-{n}) que agrupa las liquidaciones de un mismo pago del cliente repartido entre '
    'varias CxC. NULL = liquidación registrada desde una sola OP. Las reversiones copian el RC del original.';
COMMENT ON COLUMN indicolors.order_payments.production_order_id IS 'Orden de Producción contra la que se liquida';
COMMENT ON COLUMN indicolors.order_payments.client_id IS 'Cliente snapshot desde production_orders.client_id';
COMMENT ON COLUMN indicolors.order_payments.payment_type IS
    'abono=caja | anticipo=saldo a favor/pasivo operativo | retencion=liquidación fiscal sin caja | reversion=anulación';
COMMENT ON COLUMN indicolors.order_payments.payment_concept IS
    'Concepto de aplicación del pago: entrega (valor ENT/CxC entrega) o extra (ADN/CxC extra). Default entrega.';
COMMENT ON COLUMN indicolors.order_payments.amount IS 'Monto del movimiento, siempre positivo; el signo lo aplica el trigger según payment_type';
COMMENT ON COLUMN indicolors.order_payments.payment_method IS
    'Canal de caja, o retencion cuando payment_type=retencion';
COMMENT ON COLUMN indicolors.order_payments.reference IS 'Número de transferencia, cheque o comprobante, si aplica';
COMMENT ON COLUMN indicolors.order_payments.reversed_payment_id IS
    'order_payment_id del movimiento que se anula; obligatorio si payment_type=reversion';
COMMENT ON COLUMN indicolors.order_payments.withholding_type IS
    'Tipo de retención sufrida (retefuente|reteiva|reteica|otro); obligatorio si payment_type=retencion';
COMMENT ON COLUMN indicolors.order_payments.withholding_base IS 'Base gravable usada para calcular la retención';
COMMENT ON COLUMN indicolors.order_payments.withholding_rate IS 'Porcentaje aplicado (ej. 2.5000 = 2.5%)';
COMMENT ON COLUMN indicolors.order_payments.certificate_ref IS 'Número/referencia del certificado de retención';
COMMENT ON COLUMN indicolors.order_payments.invoice_id IS
    'Reserva para imputación a factura electrónica (nullable hasta FE)';
COMMENT ON COLUMN indicolors.order_payments.paid_at IS 'Fecha/hora real del cobro/liquidación';
COMMENT ON COLUMN indicolors.order_payments.registered_by IS 'Usuario que registró el movimiento';
COMMENT ON COLUMN indicolors.order_payments.notes IS 'Nota libre asociada al movimiento';
COMMENT ON COLUMN indicolors.order_payments.created_at IS 'Fecha y hora de persistencia del registro';

GRANT ALL PRIVILEGES ON TABLE indicolors.order_payments TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.order_payments TO indicolors_app;

-- ============================================
-- 40.1 CREAR TABLA SECUENCIA DE NÚMEROS CXC (consecutivo atómico por empresa)
-- ============================================
CREATE TABLE indicolors.accounts_receivable_number_sequences (
    company_id  CHARACTER VARYING(64) NOT NULL,
    last_value  BIGINT                NOT NULL DEFAULT 0,
    CONSTRAINT accounts_receivable_number_sequences_pkey PRIMARY KEY (company_id),
    CONSTRAINT accounts_receivable_number_sequences_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT accounts_receivable_number_sequences_last_value_check CHECK (last_value >= 0)
);

COMMENT ON TABLE indicolors.accounts_receivable_number_sequences IS
    'Último consecutivo de cxc_number emitido por compañía; se incrementa de forma atómica al crear una Cuenta por cobrar';
COMMENT ON COLUMN indicolors.accounts_receivable_number_sequences.company_id IS
    'Identificador de la empresa dueña del contador';
COMMENT ON COLUMN indicolors.accounts_receivable_number_sequences.last_value IS
    'Último número asignado (el cxc_number expuesto es CXC-{last_value})';

GRANT ALL PRIVILEGES ON TABLE indicolors.accounts_receivable_number_sequences TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.accounts_receivable_number_sequences TO indicolors_app;

-- ============================================
-- 40.2 FUNCIÓN — Siguiente cxc_number atómico por empresa
-- ============================================
-- accounts_receivable la inserta un trigger (no el backend), por eso el número
-- visible no puede asignarse antes del INSERT como en OP/ODP/ABN: esta
-- función hace el UPSERT atómico sobre accounts_receivable_number_sequences y
-- devuelve 'CXC-{n}'. Solo debe invocarse en la rama de INSERT de los
-- triggers de sincronización (nunca en la rama de UPDATE).
CREATE OR REPLACE FUNCTION indicolors.fn_next_cxc_number(p_company_id CHARACTER VARYING)
RETURNS CHARACTER VARYING AS $$
DECLARE
    v_next BIGINT;
BEGIN
    INSERT INTO indicolors.accounts_receivable_number_sequences (company_id, last_value)
    VALUES (p_company_id, 1)
    ON CONFLICT (company_id) DO UPDATE
        SET last_value = indicolors.accounts_receivable_number_sequences.last_value + 1
    RETURNING last_value INTO v_next;

    RETURN 'CXC-' || v_next;
END;
$$ LANGUAGE plpgsql;

COMMENT ON FUNCTION indicolors.fn_next_cxc_number(CHARACTER VARYING) IS 'Incrementa de forma atómica accounts_receivable_number_sequences para la compañía dada y devuelve el siguiente cxc_number (CXC-{n})';

-- ============================================
-- fn_next_abonos_number (ABN-{n}; serie propia de cuentas, distinta de LIQ)
-- ============================================
-- abonos_number (id del agregado de Abonos) = ABN-{n}.
-- Usa order_payment_number_sequences; payment_number usa order_liq_number_sequences (LIQ-{n}).
-- Lo consumen los triggers de accounts_receivable vía fn_next_abonos_number (no el backend).

CREATE OR REPLACE FUNCTION indicolors.fn_next_abonos_number(p_company_id CHARACTER VARYING)
RETURNS CHARACTER VARYING AS $$
DECLARE
    v_next BIGINT;
BEGIN
    INSERT INTO indicolors.order_payment_number_sequences (company_id, last_value)
    VALUES (p_company_id, 1)
    ON CONFLICT (company_id) DO UPDATE
        SET last_value = indicolors.order_payment_number_sequences.last_value + 1
    RETURNING last_value INTO v_next;

    RETURN 'ABN-' || v_next;
END;
$$ LANGUAGE plpgsql;

COMMENT ON FUNCTION indicolors.fn_next_abonos_number(CHARACTER VARYING) IS
    'Reserva el siguiente ABN-{n} de order_payment_number_sequences para abonos_number (agregado). '
    'Serie propia de cuentas; distinta de LIQ-{n} (order_liq_number_sequences / payment_number).';


-- ============================================
-- 41. CREAR TABLA CUENTAS POR COBRAR (derivada, se mantiene por trigger)
-- ============================================
-- Agregado derivado de cuentas por cobrar por OP (solo escrito por triggers).
-- Incluye vencimiento (due_date) para aging/alertas; listo para que FE fije due_date después.

CREATE TABLE indicolors.accounts_receivable (
    accounts_receivable_id CHARACTER VARYING(64)       NOT NULL DEFAULT gen_random_uuid()::text,
    company_id             CHARACTER VARYING(64)       NOT NULL,
    cxc_number             CHARACTER VARYING(32),
    abonos_number          CHARACTER VARYING(32)       NOT NULL,
    production_order_id    CHARACTER VARYING(64)       NOT NULL,
    client_id              CHARACTER VARYING(64)       NOT NULL,

    total_units            INTEGER                     NOT NULL DEFAULT 0,
    delivered_units        INTEGER                     NOT NULL DEFAULT 0,
    pending_units          INTEGER                     NOT NULL DEFAULT 0,

    total_owed             NUMERIC(14,2)               NOT NULL DEFAULT 0,
    total_paid             NUMERIC(14,2)               NOT NULL DEFAULT 0,
    total_remaining        NUMERIC(14,2)               NOT NULL DEFAULT 0,

    total_cash_paid        NUMERIC(14,2)               NOT NULL DEFAULT 0,
    total_withheld         NUMERIC(14,2)               NOT NULL DEFAULT 0,
    total_advance_paid     NUMERIC(14,2)               NOT NULL DEFAULT 0,

    opened_at              TIMESTAMP WITHOUT TIME ZONE,
    due_date               DATE,
    payment_term_days      INTEGER                     NOT NULL DEFAULT 0,

    status                 CHARACTER VARYING(16)       NOT NULL DEFAULT 'pendiente',
    last_delivery_at       TIMESTAMP WITHOUT TIME ZONE,
    last_payment_number    CHARACTER VARYING(32),
    last_payment_at        TIMESTAMP WITHOUT TIME ZONE,

    updated_at             TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),

    CONSTRAINT accounts_receivable_pkey PRIMARY KEY (accounts_receivable_id),
    CONSTRAINT accounts_receivable_production_order_unique UNIQUE (production_order_id),
    CONSTRAINT accounts_receivable_cxc_number_company_unique UNIQUE (company_id, cxc_number),
    CONSTRAINT accounts_receivable_abonos_number_company_unique UNIQUE (company_id, abonos_number),
    CONSTRAINT accounts_receivable_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT accounts_receivable_order_fk
        FOREIGN KEY (production_order_id) REFERENCES indicolors.production_orders (production_order_id) ON DELETE CASCADE,
    CONSTRAINT accounts_receivable_client_fk
        FOREIGN KEY (client_id) REFERENCES indicolors.clients (client_id),
    CONSTRAINT accounts_receivable_status_check
        CHECK (status IN ('pendiente', 'parcial', 'pagado', 'anulado')),
    CONSTRAINT accounts_receivable_units_check
        CHECK (total_units >= 0 AND delivered_units >= 0 AND pending_units >= 0),
    CONSTRAINT accounts_receivable_payment_term_days_check
        CHECK (payment_term_days >= 0),
    CONSTRAINT accounts_receivable_cxc_number_format_check
        CHECK (cxc_number ~ '^CXC-[0-9]+$'),
    CONSTRAINT accounts_receivable_abonos_number_format_check
        CHECK (abonos_number ~ '^ABN-[0-9]+$')
);

CREATE INDEX idx_accounts_receivable_company ON indicolors.accounts_receivable (company_id, status);
CREATE INDEX idx_accounts_receivable_client ON indicolors.accounts_receivable (company_id, client_id);
CREATE INDEX idx_accounts_receivable_cxc_number ON indicolors.accounts_receivable (company_id, cxc_number);
CREATE INDEX idx_accounts_receivable_abonos_number ON indicolors.accounts_receivable (company_id, abonos_number);
CREATE INDEX idx_accounts_receivable_due_date
    ON indicolors.accounts_receivable (company_id, due_date)
    WHERE total_remaining > 0 AND due_date IS NOT NULL;

COMMENT ON TABLE indicolors.accounts_receivable IS
    'Agregado por OP para CxC: saldos, desglose de liquidación y vencimiento. Solo triggers; nunca edición manual desde backend';

COMMENT ON COLUMN indicolors.accounts_receivable.accounts_receivable_id IS 'Identificador único (UUID) de la Cuenta por cobrar';
COMMENT ON COLUMN indicolors.accounts_receivable.company_id IS 'Identificador de la empresa dueña del registro';
COMMENT ON COLUMN indicolors.accounts_receivable.cxc_number IS 'Consecutivo CXC-{n}; null hasta la 1ª entrega. Lo asigna el trigger al abrir cartera.';
COMMENT ON COLUMN indicolors.accounts_receivable.abonos_number IS
    'Id de negocio del agregado de Abonos (ABN-{n}). 1:1 con la OP/pedido. Inmutable. '
    'Serie propia (order_payment_number_sequences), distinta de payment_number (LIQ-{n}). '
    '≠ last_payment_number.';
COMMENT ON COLUMN indicolors.accounts_receivable.production_order_id IS 'OP asociada (1:1)';
COMMENT ON COLUMN indicolors.accounts_receivable.client_id IS 'Cliente de la OP';
COMMENT ON COLUMN indicolors.accounts_receivable.total_units IS 'Unidades totales de la OP (snapshot requested_quantity)';
COMMENT ON COLUMN indicolors.accounts_receivable.delivered_units IS 'Unidades entregadas netas';
COMMENT ON COLUMN indicolors.accounts_receivable.pending_units IS 'total_units - delivered_units, nunca negativo';
COMMENT ON COLUMN indicolors.accounts_receivable.total_owed IS
    'Valor acumulado de lo entregado (cartera CxC por entregas). API Abonos expone amountToCollect '
    '(totalToCharge + ADN vigentes) en totalOwed.';
COMMENT ON COLUMN indicolors.accounts_receivable.total_paid IS 'Suma neta de liquidaciones (abono+anticipo+retencion - reversiones)';
COMMENT ON COLUMN indicolors.accounts_receivable.total_remaining IS
    'En BD: total_owed(entregas) - total_paid. API Abonos: amountToCollect(OP) - total_paid (puede ser negativo).';
COMMENT ON COLUMN indicolors.accounts_receivable.total_cash_paid IS 'Suma neta de abonos en caja (abono - reversiones de abono)';
COMMENT ON COLUMN indicolors.accounts_receivable.total_withheld IS 'Suma neta de retenciones sufridas';
COMMENT ON COLUMN indicolors.accounts_receivable.total_advance_paid IS 'Suma neta de anticipos aplicados/registrados';
COMMENT ON COLUMN indicolors.accounts_receivable.opened_at IS
    'Fecha/hora de la primera entrega que abrió la CxC (delivered_at). Se fija una sola vez; no se actualiza con entregas posteriores ni se limpia al revertir (valor histórico).';
COMMENT ON COLUMN indicolors.accounts_receivable.due_date IS
    'Fecha límite de pago (opened_at::date + payment_term_days). FE podrá actualizarla al emitir factura';
COMMENT ON COLUMN indicolors.accounts_receivable.payment_term_days IS
    'Días de crédito snapshot desde clients.credit_days al abrir la CxC';
COMMENT ON COLUMN indicolors.accounts_receivable.status IS
    'pendiente|parcial|pagado|anulado (estado de liquidación; el aging se calcula aparte con due_date)';
COMMENT ON COLUMN indicolors.accounts_receivable.last_delivery_at IS 'delivered_at de la última entrega';
COMMENT ON COLUMN indicolors.accounts_receivable.last_payment_number IS
    'Último payment_number (LIQ-{n}) vigente de la OP. Null si no hay liquidaciones netas. '
    'No es el id del agregado de Abonos (abonos_number = ABN-{n}).';
COMMENT ON COLUMN indicolors.accounts_receivable.last_payment_at IS
    'paid_at del último abono/anticipo/retención vigente (no reversión). Null si no hay liquidaciones netas.';
COMMENT ON COLUMN indicolors.accounts_receivable.updated_at IS 'Última actualización del agregado';

GRANT ALL PRIVILEGES ON TABLE indicolors.accounts_receivable TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.accounts_receivable TO indicolors_app;

-- ============================================
-- 41.1 CREAR TABLA SECUENCIA ADN (adicionales negociados)
-- ============================================
CREATE TABLE indicolors.order_negotiated_addition_number_sequences (
    company_id  CHARACTER VARYING(64) NOT NULL,
    last_value  BIGINT                NOT NULL DEFAULT 0,
    CONSTRAINT order_negotiated_addition_number_sequences_pkey PRIMARY KEY (company_id),
    CONSTRAINT order_negotiated_addition_number_sequences_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT order_negotiated_addition_number_sequences_last_value_check CHECK (last_value >= 0)
);

COMMENT ON TABLE indicolors.order_negotiated_addition_number_sequences IS
    'Consecutivo ADN-{n} por compañía para adicionales negociados de una OP.';
COMMENT ON COLUMN indicolors.order_negotiated_addition_number_sequences.company_id IS
    'Identificador de la empresa dueña del contador';
COMMENT ON COLUMN indicolors.order_negotiated_addition_number_sequences.last_value IS
    'Último ADN asignado (addition_number = ADN-{last_value})';

GRANT ALL PRIVILEGES ON TABLE indicolors.order_negotiated_addition_number_sequences TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.order_negotiated_addition_number_sequences TO indicolors_app;

-- ============================================
-- 41.2 CREAR TABLA ADICIONALES NEGOCIADOS
-- ============================================
CREATE TABLE indicolors.order_negotiated_additions (
    order_negotiated_addition_id CHARACTER VARYING(64)       NOT NULL DEFAULT gen_random_uuid()::text,
    company_id                   CHARACTER VARYING(64)       NOT NULL,
    addition_number              CHARACTER VARYING(32)       NOT NULL,
    production_order_id          CHARACTER VARYING(64)       NOT NULL,
    client_id                    CHARACTER VARYING(64)       NOT NULL,

    movement_type                CHARACTER VARYING(16)       NOT NULL DEFAULT 'registro',
    concept                      CHARACTER VARYING(200)      NOT NULL,
    change_reason                CHARACTER VARYING(32)       NOT NULL,
    amount                       NUMERIC(14,2)               NOT NULL,
    schedule_impact_days         INTEGER                     NOT NULL DEFAULT 0,
    approved_by_client_name      CHARACTER VARYING(150)      NOT NULL,
    approval_channel             CHARACTER VARYING(32)       NOT NULL,
    approval_reference           CHARACTER VARYING(120),
    approved_at                  TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    reversed_addition_id         CHARACTER VARYING(64),

    registered_by                CHARACTER VARYING(64)       NOT NULL,
    notes                        TEXT,
    created_at                   TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    voided_at                    TIMESTAMP WITHOUT TIME ZONE,
    voided_by                    CHARACTER VARYING(64),

    CONSTRAINT order_negotiated_additions_pkey PRIMARY KEY (order_negotiated_addition_id),
    CONSTRAINT order_negotiated_additions_number_company_unique UNIQUE (company_id, addition_number),
    CONSTRAINT order_negotiated_additions_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT order_negotiated_additions_order_fk
        FOREIGN KEY (production_order_id) REFERENCES indicolors.production_orders (production_order_id),
    CONSTRAINT order_negotiated_additions_client_fk
        FOREIGN KEY (client_id) REFERENCES indicolors.clients (client_id),
    CONSTRAINT order_negotiated_additions_registered_by_fk
        FOREIGN KEY (registered_by) REFERENCES indicolors.users (user_id),
    CONSTRAINT order_negotiated_additions_reversed_fk
        FOREIGN KEY (reversed_addition_id) REFERENCES indicolors.order_negotiated_additions (order_negotiated_addition_id),
    CONSTRAINT order_negotiated_additions_voided_by_fk
        FOREIGN KEY (voided_by) REFERENCES indicolors.users (user_id),
    CONSTRAINT order_negotiated_additions_type_check
        CHECK (movement_type IN ('registro', 'anulacion')),
    CONSTRAINT order_negotiated_additions_amount_check
        CHECK (amount > 0),
    CONSTRAINT order_negotiated_additions_concept_check
        CHECK (char_length(btrim(concept)) > 0),
    CONSTRAINT order_negotiated_additions_approver_check
        CHECK (char_length(btrim(approved_by_client_name)) > 0),
    CONSTRAINT order_negotiated_additions_reason_check
        CHECK (change_reason IN ('solicitud_cliente', 'condicion_no_prevista', 'ajuste_planta', 'otro')),
    CONSTRAINT order_negotiated_additions_channel_check
        CHECK (approval_channel IN ('correo', 'whatsapp', 'firma', 'otro')),
    CONSTRAINT order_negotiated_additions_schedule_days_check
        CHECK (schedule_impact_days >= 0),
    CONSTRAINT order_negotiated_additions_reversion_ref_check
        CHECK (movement_type <> 'anulacion' OR reversed_addition_id IS NOT NULL),
    CONSTRAINT order_negotiated_additions_non_reversion_no_ref_check
        CHECK (movement_type = 'anulacion' OR reversed_addition_id IS NULL),
    CONSTRAINT order_negotiated_additions_number_format_check
        CHECK (addition_number ~ '^ADN-[0-9]+$')
);

CREATE INDEX idx_order_negotiated_additions_company_id
    ON indicolors.order_negotiated_additions (company_id);
CREATE INDEX idx_order_negotiated_additions_order_time
    ON indicolors.order_negotiated_additions (company_id, production_order_id, approved_at DESC);
CREATE UNIQUE INDEX uq_order_negotiated_additions_reversed_once
    ON indicolors.order_negotiated_additions (company_id, reversed_addition_id)
    WHERE reversed_addition_id IS NOT NULL;

COMMENT ON TABLE indicolors.order_negotiated_additions IS
    'Cambios de alcance negociados con el cliente. Un ADN por adicional. Anular llena voided_at en la misma fila y no asigna otro consecutivo.';
COMMENT ON COLUMN indicolors.order_negotiated_additions.order_negotiated_addition_id IS 'Identificador único del movimiento';
COMMENT ON COLUMN indicolors.order_negotiated_additions.company_id IS 'Empresa dueña del registro';
COMMENT ON COLUMN indicolors.order_negotiated_additions.addition_number IS 'Consecutivo ADN-{n} por compañía';
COMMENT ON COLUMN indicolors.order_negotiated_additions.production_order_id IS 'OP a la que se suma el adicional';
COMMENT ON COLUMN indicolors.order_negotiated_additions.client_id IS 'Cliente snapshot desde production_orders.client_id';
COMMENT ON COLUMN indicolors.order_negotiated_additions.movement_type IS 'registro = alcance aprobado | anulacion = legado (preferir voided_at)';
COMMENT ON COLUMN indicolors.order_negotiated_additions.concept IS 'Qué cambió de alcance (lo que el cliente aprueba)';
COMMENT ON COLUMN indicolors.order_negotiated_additions.change_reason IS
    'Por qué cambió el alcance: solicitud_cliente | condicion_no_prevista | ajuste_planta | otro';
COMMENT ON COLUMN indicolors.order_negotiated_additions.amount IS 'Monto que el cliente paga por ese cambio; siempre positivo';
COMMENT ON COLUMN indicolors.order_negotiated_additions.schedule_impact_days IS
    'Días que se suman a la entrega. 0 si el plazo no cambia';
COMMENT ON COLUMN indicolors.order_negotiated_additions.approved_by_client_name IS 'Persona del cliente que aprobó el cambio';
COMMENT ON COLUMN indicolors.order_negotiated_additions.approval_channel IS
    'Medio escrito de la aprobación: correo | whatsapp | firma | otro';
COMMENT ON COLUMN indicolors.order_negotiated_additions.approval_reference IS
    'Referencia del mensaje, correo o documento con el que el cliente aprobó';
COMMENT ON COLUMN indicolors.order_negotiated_additions.approved_at IS 'Fecha/hora en que el cliente aprobó';
COMMENT ON COLUMN indicolors.order_negotiated_additions.reversed_addition_id IS 'Movimiento registro que se anula (legado; preferir voided_at)';
COMMENT ON COLUMN indicolors.order_negotiated_additions.registered_by IS 'Usuario que registró el movimiento';
COMMENT ON COLUMN indicolors.order_negotiated_additions.notes IS 'Nota libre';
COMMENT ON COLUMN indicolors.order_negotiated_additions.created_at IS 'Fecha y hora de persistencia';
COMMENT ON COLUMN indicolors.order_negotiated_additions.voided_at IS
    'Fecha en que se anuló este ADN. NULL = vigente y suma a lo que el cliente paga.';
COMMENT ON COLUMN indicolors.order_negotiated_additions.voided_by IS
    'Usuario que anuló el adicional';

GRANT ALL PRIVILEGES ON TABLE indicolors.order_negotiated_additions TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.order_negotiated_additions TO indicolors_app;

-- ============================================
-- 41.3 CREAR TABLA DOCUMENTOS CxC (factura de cartera)
-- ============================================
-- En producto CxC = factura. 1 ENT → 1 CxC entrega; ADN facturado → CxC extra.
-- accounts_receivable queda como shell ABN / agregados legacy (1:1 OP).

CREATE TABLE indicolors.order_cxc_documents (
    cxc_document_id       CHARACTER VARYING(64)       NOT NULL DEFAULT gen_random_uuid()::text,
    company_id            CHARACTER VARYING(64)       NOT NULL,
    cxc_number            CHARACTER VARYING(32)       NOT NULL,
    production_order_id   CHARACTER VARYING(64)       NOT NULL,
    customer_order_id     CHARACTER VARYING(64),
    client_id             CHARACTER VARYING(64)       NOT NULL,

    concept               CHARACTER VARYING(16)       NOT NULL,
    source_delivery_id    CHARACTER VARYING(64),
    source_addition_id    CHARACTER VARYING(64),

    total                 NUMERIC(14,2)               NOT NULL,
    status                CHARACTER VARYING(16)       NOT NULL DEFAULT 'pendiente',

    issued_at             TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    due_date              DATE,
    payment_term_days     INTEGER                     NOT NULL DEFAULT 0,

    created_at            TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    updated_at            TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),

    CONSTRAINT order_cxc_documents_pkey PRIMARY KEY (cxc_document_id),
    CONSTRAINT order_cxc_documents_number_company_unique UNIQUE (company_id, cxc_number),
    CONSTRAINT order_cxc_documents_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT order_cxc_documents_order_fk
        FOREIGN KEY (production_order_id) REFERENCES indicolors.production_orders (production_order_id),
    CONSTRAINT order_cxc_documents_customer_order_fk
        FOREIGN KEY (customer_order_id) REFERENCES indicolors.customer_orders (customer_order_id),
    CONSTRAINT order_cxc_documents_client_fk
        FOREIGN KEY (client_id) REFERENCES indicolors.clients (client_id),
    CONSTRAINT order_cxc_documents_delivery_fk
        FOREIGN KEY (source_delivery_id) REFERENCES indicolors.order_deliveries (order_delivery_id),
    CONSTRAINT order_cxc_documents_addition_fk
        FOREIGN KEY (source_addition_id)
            REFERENCES indicolors.order_negotiated_additions (order_negotiated_addition_id),
    CONSTRAINT order_cxc_documents_concept_check
        CHECK (concept IN ('entrega', 'extra')),
    CONSTRAINT order_cxc_documents_status_check
        CHECK (status IN ('pendiente', 'parcial', 'pagada', 'anulada')),
    CONSTRAINT order_cxc_documents_total_check
        CHECK (total > 0),
    CONSTRAINT order_cxc_documents_payment_term_days_check
        CHECK (payment_term_days >= 0),
    CONSTRAINT order_cxc_documents_cxc_number_format_check
        CHECK (cxc_number ~ '^CXC-[0-9]+$'),
    CONSTRAINT order_cxc_documents_entrega_source_check
        CHECK (concept <> 'entrega' OR source_delivery_id IS NOT NULL),
    CONSTRAINT order_cxc_documents_extra_source_check
        CHECK (concept <> 'extra' OR source_addition_id IS NOT NULL),
    CONSTRAINT order_cxc_documents_entrega_no_addition_check
        CHECK (concept <> 'entrega' OR source_addition_id IS NULL),
    CONSTRAINT order_cxc_documents_extra_no_delivery_check
        CHECK (concept <> 'extra' OR source_delivery_id IS NULL)
);

CREATE UNIQUE INDEX uq_order_cxc_documents_delivery
    ON indicolors.order_cxc_documents (company_id, source_delivery_id)
    WHERE source_delivery_id IS NOT NULL AND status <> 'anulada';
CREATE UNIQUE INDEX uq_order_cxc_documents_addition
    ON indicolors.order_cxc_documents (company_id, source_addition_id)
    WHERE source_addition_id IS NOT NULL AND status <> 'anulada';
CREATE INDEX idx_order_cxc_documents_company_id
    ON indicolors.order_cxc_documents (company_id);
CREATE INDEX idx_order_cxc_documents_company_status
    ON indicolors.order_cxc_documents (company_id, status);
CREATE INDEX idx_order_cxc_documents_order
    ON indicolors.order_cxc_documents (company_id, production_order_id, issued_at DESC);
CREATE INDEX idx_order_cxc_documents_client
    ON indicolors.order_cxc_documents (company_id, client_id, issued_at DESC);
CREATE INDEX idx_order_cxc_documents_cxc_number
    ON indicolors.order_cxc_documents (company_id, cxc_number);
CREATE INDEX idx_order_cxc_documents_due_date
    ON indicolors.order_cxc_documents (company_id, due_date)
    WHERE status IN ('pendiente', 'parcial') AND due_date IS NOT NULL;

COMMENT ON TABLE indicolors.order_cxc_documents IS
    'Documento de cartera CxC (en producto = factura). 1 ENT → 1 CxC entrega; ADN facturado → CxC extra. '
    'Serie CXC-{n} vía fn_next_cxc_number. Distinto del shell accounts_receivable (ABN 1:1 OP).';

COMMENT ON COLUMN indicolors.order_cxc_documents.cxc_document_id IS 'Identificador único del documento CxC';
COMMENT ON COLUMN indicolors.order_cxc_documents.company_id IS 'Identificador de la empresa dueña del registro';
COMMENT ON COLUMN indicolors.order_cxc_documents.cxc_number IS
    'Número visible CXC-{n}. Misma serie que el legado accounts_receivable.cxc_number.';
COMMENT ON COLUMN indicolors.order_cxc_documents.production_order_id IS 'Orden de Producción a la que pertenece el documento';
COMMENT ON COLUMN indicolors.order_cxc_documents.customer_order_id IS 'Pedido comercial (customer_orders) asociado, si aplica';
COMMENT ON COLUMN indicolors.order_cxc_documents.client_id IS 'Cliente snapshot desde production_orders.client_id';
COMMENT ON COLUMN indicolors.order_cxc_documents.concept IS
    'entrega = valor de entrega ENT; extra = adicional negociado ADN del cobro OP.';
COMMENT ON COLUMN indicolors.order_cxc_documents.source_delivery_id IS
    'order_delivery_id de la ENT que originó la CxC; obligatorio si concept=entrega';
COMMENT ON COLUMN indicolors.order_cxc_documents.source_addition_id IS
    'order_negotiated_addition_id del ADN facturado; obligatorio si concept=extra';
COMMENT ON COLUMN indicolors.order_cxc_documents.total IS
    'Total del documento; no se reduce por pagos. El saldo sale de aplicaciones.';
COMMENT ON COLUMN indicolors.order_cxc_documents.status IS
    'pendiente | parcial | pagada | anulada';
COMMENT ON COLUMN indicolors.order_cxc_documents.issued_at IS 'Fecha/hora de emisión del documento CxC';
COMMENT ON COLUMN indicolors.order_cxc_documents.due_date IS
    'Fecha de vencimiento (Net N desde issued_at según payment_term_days); NULL si contado';
COMMENT ON COLUMN indicolors.order_cxc_documents.payment_term_days IS
    'Días de crédito (Net N) al emitir; 0 = contado';
COMMENT ON COLUMN indicolors.order_cxc_documents.created_at IS 'Fecha y hora de persistencia del registro';
COMMENT ON COLUMN indicolors.order_cxc_documents.updated_at IS 'Última actualización del documento (p. ej. status)';

GRANT ALL PRIVILEGES ON TABLE indicolors.order_cxc_documents TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.order_cxc_documents TO indicolors_app;

-- ============================================
-- 41.4 CREAR TABLA APLICACIONES DE PAGO (LIQ → CxC / saldo a favor)
-- ============================================

CREATE TABLE indicolors.order_payment_applications (
    application_id         CHARACTER VARYING(64)       NOT NULL DEFAULT gen_random_uuid()::text,
    company_id             CHARACTER VARYING(64)       NOT NULL,
    payment_id             CHARACTER VARYING(64)       NOT NULL,
    production_order_id    CHARACTER VARYING(64)       NOT NULL,
    customer_order_id      CHARACTER VARYING(64),
    cxc_document_id        CHARACTER VARYING(64),
    amount                 NUMERIC(14,2)               NOT NULL,
    origin_application_id  CHARACTER VARYING(64),
    status                 CHARACTER VARYING(16)       NOT NULL DEFAULT 'activo',
    applied_at             TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    created_at             TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),

    CONSTRAINT order_payment_applications_pkey PRIMARY KEY (application_id),
    CONSTRAINT order_payment_applications_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT order_payment_applications_payment_fk
        FOREIGN KEY (payment_id) REFERENCES indicolors.order_payments (order_payment_id),
    CONSTRAINT order_payment_applications_order_fk
        FOREIGN KEY (production_order_id) REFERENCES indicolors.production_orders (production_order_id),
    CONSTRAINT order_payment_applications_customer_order_fk
        FOREIGN KEY (customer_order_id) REFERENCES indicolors.customer_orders (customer_order_id),
    CONSTRAINT order_payment_applications_cxc_fk
        FOREIGN KEY (cxc_document_id) REFERENCES indicolors.order_cxc_documents (cxc_document_id),
    CONSTRAINT order_payment_applications_origin_fk
        FOREIGN KEY (origin_application_id)
            REFERENCES indicolors.order_payment_applications (application_id),
    CONSTRAINT order_payment_applications_amount_check
        CHECK (amount > 0),
    CONSTRAINT order_payment_applications_status_check
        CHECK (status IN ('activo', 'reversado')),
    CONSTRAINT order_payment_applications_consume_favor_check
        CHECK (origin_application_id IS NULL OR cxc_document_id IS NOT NULL)
);

CREATE INDEX idx_order_payment_applications_company_id
    ON indicolors.order_payment_applications (company_id);
CREATE INDEX idx_order_payment_applications_payment
    ON indicolors.order_payment_applications (company_id, payment_id);
CREATE INDEX idx_order_payment_applications_order
    ON indicolors.order_payment_applications (company_id, production_order_id, applied_at DESC);
CREATE INDEX idx_order_payment_applications_cxc
    ON indicolors.order_payment_applications (company_id, cxc_document_id)
    WHERE cxc_document_id IS NOT NULL;
CREATE INDEX idx_order_payment_applications_favor
    ON indicolors.order_payment_applications (company_id, production_order_id)
    WHERE cxc_document_id IS NULL AND status = 'activo';

COMMENT ON TABLE indicolors.order_payment_applications IS
    'Aplicación de un LIQ: a una CxC (cxc_document_id) o saldo a favor del pedido (NULL). '
    'Consumo de favor → CxC usa origin_application_id. Suma apps activas del pago = payment.amount.';

COMMENT ON COLUMN indicolors.order_payment_applications.application_id IS
    'Identificador único de la aplicación de pago';
COMMENT ON COLUMN indicolors.order_payment_applications.company_id IS
    'Identificador de la empresa dueña del registro';
COMMENT ON COLUMN indicolors.order_payment_applications.payment_id IS
    'order_payment_id (LIQ) que se aplica';
COMMENT ON COLUMN indicolors.order_payment_applications.production_order_id IS
    'Orden de Producción contra la que se aplica el LIQ';
COMMENT ON COLUMN indicolors.order_payment_applications.customer_order_id IS
    'Pedido comercial (customer_orders) asociado, si aplica';
COMMENT ON COLUMN indicolors.order_payment_applications.cxc_document_id IS
    'NULL = saldo a favor del pedido (anticipo/pasivo). NOT NULL = aplicado a esa CxC.';
COMMENT ON COLUMN indicolors.order_payment_applications.amount IS
    'Monto aplicado, siempre positivo';
COMMENT ON COLUMN indicolors.order_payment_applications.origin_application_id IS
    'Si se consume saldo a favor hacia una CxC, apunta a la app de favor de origen.';
COMMENT ON COLUMN indicolors.order_payment_applications.status IS
    'activo = vigente en saldos | reversado = anulado (append-only vía nueva fila o marca)';
COMMENT ON COLUMN indicolors.order_payment_applications.applied_at IS
    'Fecha/hora en que se registró la aplicación';
COMMENT ON COLUMN indicolors.order_payment_applications.created_at IS
    'Fecha y hora de persistencia del registro';

GRANT ALL PRIVILEGES ON TABLE indicolors.order_payment_applications TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.order_payment_applications TO indicolors_app;

-- ============================================
-- 42-44. TRIGGERS CxC / Abonos (validación entregas + sync entrega/pago)
-- ============================================
-- Triggers del módulo Pedidos / CxC / Abonos (sin CREATE TABLE).
-- Estrategia CXC/Abonos: ABN al crear pedido (shell cxc null); CXC en 1ª entrega;
-- abonos_number vía fn_next_abonos_number (ABN-{n}); payment_number = LIQ-{n} (serie aparte);
-- los UPDATE posteriores nunca regeneran abonos_number.
-- due_date / payment_term_days se fijan al abrir deuda (1ª entrega) desde clients.credit_days.
-- API Abonos: totalOwed/totalRemaining se calculan en lectura como amountToCollect(OP) − totalPaid
-- (amountToCollect = totalToCharge + suma vigente de order_negotiated_additions; voided_at IS NULL).
-- DB total_owed sigue siendo valor acumulado de entregas para cartera CxC por entregas.
-- Depende de: order_deliveries, order_payments, accounts_receivable, station_order_progress,
-- clients, customer_orders, accounts_receivable_number_sequences / fn_next_cxc_number,
-- order_payment_number_sequences / fn_next_abonos_number,
-- order_liq_number_sequences (LIQ),
-- order_negotiated_addition_number_sequences / order_negotiated_additions.

CREATE OR REPLACE FUNCTION indicolors.fn_validate_delivery()
RETURNS TRIGGER AS $$
DECLARE
    v_processed     INTEGER;
    v_delivered     INTEGER;
    v_available     INTEGER;
    v_orig          indicolors.order_deliveries%ROWTYPE;
BEGIN
    IF NEW.movement_type = 'entrega' THEN
        SELECT cantidad_disponible INTO v_processed
        FROM indicolors.station_order_progress
        WHERE production_order_id = NEW.production_order_id;

        SELECT delivered_units INTO v_delivered
        FROM indicolors.accounts_receivable
        WHERE production_order_id = NEW.production_order_id;

        v_available := COALESCE(v_processed, 0) - COALESCE(v_delivered, 0);
        NEW.available_before := v_available;

        IF NEW.quantity_delivered > v_available THEN
            RAISE EXCEPTION
                'No se puede entregar % unidades: solo hay % disponibles para la OP %',
                NEW.quantity_delivered, v_available, NEW.production_order_id;
        END IF;
    ELSE
        SELECT * INTO v_orig
        FROM indicolors.order_deliveries
        WHERE order_delivery_id = NEW.reversed_delivery_id;

        IF NOT FOUND THEN
            RAISE EXCEPTION 'La entrega a anular % no existe', NEW.reversed_delivery_id;
        END IF;

        IF v_orig.movement_type <> 'entrega' THEN
            RAISE EXCEPTION 'Solo se puede anular una entrega original, no otra reversión (%)', NEW.reversed_delivery_id;
        END IF;

        IF v_orig.production_order_id <> NEW.production_order_id
           OR v_orig.company_id <> NEW.company_id THEN
            RAISE EXCEPTION 'La reversión debe pertenecer a la misma OP y compañía que la entrega original %', NEW.reversed_delivery_id;
        END IF;

        IF EXISTS (
            SELECT 1 FROM indicolors.order_deliveries
            WHERE reversed_delivery_id = NEW.reversed_delivery_id
        ) THEN
            RAISE EXCEPTION 'La entrega % ya fue anulada previamente', NEW.reversed_delivery_id;
        END IF;

        IF NEW.quantity_delivered <> v_orig.quantity_delivered
           OR NEW.total_value <> v_orig.total_value THEN
            RAISE EXCEPTION
                'La reversión debe anular exactamente la entrega original: % unidades por %',
                v_orig.quantity_delivered, v_orig.total_value;
        END IF;

        -- Abonos se aplican sobre amountToCollect de la OP (API: totalToCharge + ADN), no sobre valor entregado:
        -- no se valida total_paid vs total_owed de entregas al anular.

        SELECT cantidad_disponible INTO v_processed
        FROM indicolors.station_order_progress
        WHERE production_order_id = NEW.production_order_id;

        SELECT delivered_units INTO v_delivered
        FROM indicolors.accounts_receivable
        WHERE production_order_id = NEW.production_order_id;

        NEW.available_before := COALESCE(v_processed, 0) - COALESCE(v_delivered, 0);
    END IF;

    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_deliveries_validate ON indicolors.order_deliveries;
CREATE TRIGGER trg_deliveries_validate
    BEFORE INSERT ON indicolors.order_deliveries
    FOR EACH ROW
    EXECUTE FUNCTION indicolors.fn_validate_delivery();

COMMENT ON FUNCTION indicolors.fn_validate_delivery() IS
    'entrega: calcula available_before y rechaza si quantity_delivered supera lo disponible. reversion: valida entrega original (Abonos usa amountToCollect OP, no bloquea por total_paid vs valor entregado)';


-- ---------------------------------------------------------------------------
-- Al INSERT en customer_orders: shell accounts_receivable con ABN (cxc null).
-- ---------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION indicolors.fn_ensure_abonos_account_on_customer_order()
RETURNS TRIGGER AS $$
DECLARE
    v_exists      BOOLEAN;
    v_term_days   INTEGER;
    v_total_units INTEGER;
BEGIN
    SELECT EXISTS (
        SELECT 1 FROM indicolors.accounts_receivable
        WHERE production_order_id = NEW.production_order_id
    ) INTO v_exists;

    IF v_exists THEN
        RETURN NEW;
    END IF;

    SELECT COALESCE(credit_days, 0) INTO v_term_days
    FROM indicolors.clients
    WHERE client_id = NEW.client_id;

    SELECT COALESCE(requested_quantity, 0) INTO v_total_units
    FROM indicolors.production_orders
    WHERE production_order_id = NEW.production_order_id;

    INSERT INTO indicolors.accounts_receivable (
        cxc_number, abonos_number, company_id, production_order_id, client_id,
        total_units, delivered_units, pending_units,
        total_owed, total_paid, total_remaining,
        total_cash_paid, total_withheld, total_advance_paid,
        opened_at, due_date, payment_term_days,
        status, updated_at
    )
    VALUES (
        NULL,
        indicolors.fn_next_abonos_number(NEW.company_id),
        NEW.company_id,
        NEW.production_order_id,
        NEW.client_id,
        COALESCE(v_total_units, 0),
        0,
        GREATEST(COALESCE(v_total_units, 0), 0),
        0, 0, 0,
        0, 0, 0,
        NULL, NULL, COALESCE(v_term_days, 0),
        'pendiente', now()
    );

    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_customer_orders_ensure_abonos_account ON indicolors.customer_orders;
CREATE TRIGGER trg_customer_orders_ensure_abonos_account
    AFTER INSERT ON indicolors.customer_orders
    FOR EACH ROW
    EXECUTE FUNCTION indicolors.fn_ensure_abonos_account_on_customer_order();

COMMENT ON FUNCTION indicolors.fn_ensure_abonos_account_on_customer_order() IS
    'Tras crear pedido comercial: inserta shell accounts_receivable con abonos_number=ABN-{n} '
    '(cxc_number null hasta la 1ª entrega). Idempotente por production_order_id.';

-- ---------------------------------------------------------------------------
-- Sync entrega: asigna CXC si la cuenta shell aún no tiene; no regenera ABN.
-- ---------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION indicolors.fn_sync_accounts_receivable_delivery()
RETURNS TRIGGER AS $$
DECLARE
    v_total_units INTEGER;
    v_exists      BOOLEAN;
    v_sign        INTEGER;
    v_term_days   INTEGER;
BEGIN
    v_sign := CASE WHEN NEW.movement_type = 'reversion' THEN -1 ELSE 1 END;

    SELECT requested_quantity INTO v_total_units
    FROM indicolors.production_orders
    WHERE production_order_id = NEW.production_order_id;

    SELECT EXISTS (
        SELECT 1 FROM indicolors.accounts_receivable WHERE production_order_id = NEW.production_order_id
    ) INTO v_exists;

    IF NOT v_exists THEN
        SELECT COALESCE(credit_days, 0) INTO v_term_days
        FROM indicolors.clients
        WHERE client_id = NEW.client_id;

        INSERT INTO indicolors.accounts_receivable (
            cxc_number, abonos_number, company_id, production_order_id, client_id,
            total_units, delivered_units, pending_units,
            total_owed, total_paid, total_remaining,
            total_cash_paid, total_withheld, total_advance_paid,
            opened_at, due_date, payment_term_days,
            status, last_delivery_at, updated_at
        )
        VALUES (
            indicolors.fn_next_cxc_number(NEW.company_id),
            indicolors.fn_next_abonos_number(NEW.company_id),
            NEW.company_id, NEW.production_order_id, NEW.client_id,
            COALESCE(v_total_units, NEW.quantity_delivered),
            NEW.quantity_delivered,
            GREATEST(COALESCE(v_total_units, NEW.quantity_delivered) - NEW.quantity_delivered, 0),
            NEW.total_value, 0, NEW.total_value,
            0, 0, 0,
            NEW.delivered_at,
            (NEW.delivered_at::date + COALESCE(v_term_days, 0)),
            COALESCE(v_term_days, 0),
            'pendiente', NEW.delivered_at, now()
        );
    ELSE
        UPDATE indicolors.accounts_receivable SET
            cxc_number = CASE
                WHEN cxc_number IS NULL AND NEW.movement_type = 'entrega'
                    THEN indicolors.fn_next_cxc_number(NEW.company_id)
                ELSE cxc_number
            END,
            delivered_units  = delivered_units + v_sign * NEW.quantity_delivered,
            pending_units    = GREATEST(total_units - (delivered_units + v_sign * NEW.quantity_delivered), 0),
            total_owed       = total_owed + v_sign * NEW.total_value,
            total_remaining  = (total_owed + v_sign * NEW.total_value) - total_paid,
            opened_at        = CASE
                WHEN opened_at IS NULL AND NEW.movement_type = 'entrega' THEN NEW.delivered_at
                ELSE opened_at
            END,
            due_date         = CASE
                WHEN due_date IS NULL AND NEW.movement_type = 'entrega' THEN
                    (NEW.delivered_at::date + payment_term_days)
                ELSE due_date
            END,
            last_delivery_at = CASE WHEN NEW.movement_type = 'entrega' THEN NEW.delivered_at ELSE last_delivery_at END,
            updated_at       = now(),
            status = CASE
                WHEN (delivered_units + v_sign * NEW.quantity_delivered) = 0
                     AND (total_owed + v_sign * NEW.total_value) = 0
                     AND total_paid = 0 THEN 'anulado'
                WHEN total_paid >= (total_owed + v_sign * NEW.total_value)
                     AND (total_owed + v_sign * NEW.total_value) > 0 THEN 'pagado'
                WHEN total_paid > 0 THEN 'parcial'
                ELSE 'pendiente'
            END
        WHERE production_order_id = NEW.production_order_id;
    END IF;

    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

COMMENT ON FUNCTION indicolors.fn_sync_accounts_receivable_delivery() IS
    'Upsert CxC tras entrega/reversión; asigna cxc_number en apertura si la cuenta ABN ya existía sin CXC; '
    'opened_at/due_date solo en apertura; nunca regenera abonos_number';

-- ---------------------------------------------------------------------------
-- Sync pago: no crea CXC; usa ABN existente o crea shell con cxc null.
-- ---------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION indicolors.fn_sync_accounts_receivable_payment()
RETURNS TRIGGER AS $$
DECLARE
    v_signed_amount         NUMERIC(14,2);
    v_exists                BOOLEAN;
    v_orig_type             CHARACTER VARYING(16);
    v_bucket_type           CHARACTER VARYING(16);
    v_cash_delta            NUMERIC(14,2) := 0;
    v_withheld_delta        NUMERIC(14,2) := 0;
    v_advance_delta         NUMERIC(14,2) := 0;
    v_term_days             INTEGER;
    v_last_payment_number   CHARACTER VARYING(32);
    v_last_payment_at       TIMESTAMP WITHOUT TIME ZONE;
    v_total_units           INTEGER;
BEGIN
    v_signed_amount := CASE WHEN NEW.payment_type = 'reversion' THEN -NEW.amount ELSE NEW.amount END;

    IF NEW.payment_type = 'reversion' THEN
        SELECT payment_type INTO v_orig_type
        FROM indicolors.order_payments
        WHERE order_payment_id = NEW.reversed_payment_id;
        v_bucket_type := COALESCE(v_orig_type, 'abono');

        SELECT p.payment_number, p.paid_at
        INTO v_last_payment_number, v_last_payment_at
        FROM indicolors.order_payments p
        WHERE p.production_order_id = NEW.production_order_id
          AND p.payment_type <> 'reversion'
          AND NOT EXISTS (
              SELECT 1
              FROM indicolors.order_payments r
              WHERE r.reversed_payment_id = p.order_payment_id
                AND r.payment_type = 'reversion'
          )
        ORDER BY p.paid_at DESC, p.created_at DESC
        LIMIT 1;
    ELSE
        v_bucket_type := NEW.payment_type;
        v_last_payment_number := NEW.payment_number;
        v_last_payment_at := NEW.paid_at;
    END IF;

    IF v_bucket_type = 'retencion' THEN
        v_withheld_delta := v_signed_amount;
    ELSIF v_bucket_type = 'anticipo' THEN
        v_advance_delta := v_signed_amount;
    ELSE
        v_cash_delta := v_signed_amount;
    END IF;

    SELECT EXISTS (
        SELECT 1 FROM indicolors.accounts_receivable WHERE production_order_id = NEW.production_order_id
    ) INTO v_exists;

    IF NOT v_exists THEN
        SELECT COALESCE(credit_days, 0) INTO v_term_days
        FROM indicolors.clients
        WHERE client_id = NEW.client_id;

        SELECT COALESCE(requested_quantity, 0) INTO v_total_units
        FROM indicolors.production_orders
        WHERE production_order_id = NEW.production_order_id;

        INSERT INTO indicolors.accounts_receivable (
            cxc_number, abonos_number, company_id, production_order_id, client_id,
            total_units, delivered_units, pending_units,
            total_owed, total_paid, total_remaining,
            total_cash_paid, total_withheld, total_advance_paid,
            opened_at, due_date, payment_term_days,
            status, last_payment_number, last_payment_at, updated_at
        )
        VALUES (
            NULL,
            indicolors.fn_next_abonos_number(NEW.company_id),
            NEW.company_id, NEW.production_order_id, NEW.client_id,
            COALESCE(v_total_units, 0), 0, GREATEST(COALESCE(v_total_units, 0), 0),
            0, v_signed_amount, -v_signed_amount,
            v_cash_delta, v_withheld_delta, v_advance_delta,
            NULL, NULL, COALESCE(v_term_days, 0),
            'pendiente', v_last_payment_number, v_last_payment_at, now()
        );
    ELSE
        UPDATE indicolors.accounts_receivable SET
            total_paid           = total_paid + v_signed_amount,
            total_remaining      = total_owed - (total_paid + v_signed_amount),
            total_cash_paid      = total_cash_paid + v_cash_delta,
            total_withheld       = total_withheld + v_withheld_delta,
            total_advance_paid   = total_advance_paid + v_advance_delta,
            last_payment_number  = v_last_payment_number,
            last_payment_at      = v_last_payment_at,
            updated_at           = now(),
            status = CASE
                WHEN delivered_units = 0 AND total_owed = 0
                     AND (total_paid + v_signed_amount) = 0 THEN 'anulado'
                WHEN total_owed > 0
                     AND (total_paid + v_signed_amount) >= total_owed THEN 'pagado'
                WHEN (total_paid + v_signed_amount) > 0 THEN 'parcial'
                ELSE 'pendiente'
            END
        WHERE production_order_id = NEW.production_order_id;
    END IF;

    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

COMMENT ON FUNCTION indicolors.fn_sync_accounts_receivable_payment() IS
    'Upsert CxC/Abonos tras liquidación LIQ; no asigna cxc_number (queda null hasta 1ª entrega); '
    'actualiza last_payment_* y no regenera abonos_number';


DROP TRIGGER IF EXISTS trg_deliveries_sync_accounts_receivable ON indicolors.order_deliveries;
CREATE TRIGGER trg_deliveries_sync_accounts_receivable
    AFTER INSERT ON indicolors.order_deliveries
    FOR EACH ROW
    EXECUTE FUNCTION indicolors.fn_sync_accounts_receivable_delivery();

DROP TRIGGER IF EXISTS trg_payments_sync_accounts_receivable ON indicolors.order_payments;
CREATE TRIGGER trg_payments_sync_accounts_receivable
    AFTER INSERT ON indicolors.order_payments
    FOR EACH ROW
    EXECUTE FUNCTION indicolors.fn_sync_accounts_receivable_payment();

-- ============================================================================
-- MIGRACIÓN: COSTEO POR HORA-MÁQUINA Y CONTROL DE MERMAS/DESPERDICIOS
-- Continuación de Script_Crear_BD.sql. Se ejecuta DESPUÉS del script base
-- completo (requiere que existan: companies, users, production_orders,
-- production_order_paper_rows, production_order_prepress_details,
-- production_order_postpress_records, production_order_postpress_lines,
-- station_operation_events).
--
-- No modifica ni reordena nada del script original. Sigue exactamente las
-- mismas convenciones: ids CHARACTER VARYING(64) con gen_random_uuid()::text,
-- company_id en toda tabla, TIMESTAMP WITHOUT TIME ZONE, CONSTRAINT con
-- nombre explícito, índices explícitos, COMMENT ON TABLE/COLUMN, GRANT
-- explícito por tabla a indicolors_owner / indicolors_app.
--
-- Objetivo: dejar de costear las Órdenes de Producción solo por cantidad
-- solicitada + material, incorporando (1) el costo real de tener la
-- máquina prendida en cada fase y (2) las mermas/desperdicios valorizados,
-- para poder comparar costo cotizado vs. costo real y conocer la ganancia
-- neta real de cada OP.
-- ============================================================================

\connect inkcore;

-- ============================================================================
-- 50. CATÁLOGO DE MÁQUINAS (formulario "Nueva máquina")
-- ============================================================================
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
    ink_zones                  INTEGER,
    usable_width_mm            NUMERIC(10,3),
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
    CONSTRAINT machines_sheet_limits_pair_ck CHECK (
        ((max_sheet_width_mm IS NULL) = (max_sheet_height_mm IS NULL))
        AND ((min_sheet_width_mm IS NULL) = (min_sheet_height_mm IS NULL))
    ),
    CONSTRAINT machines_sheet_limits_order_ck CHECK (
        max_sheet_width_mm IS NULL
        OR min_sheet_width_mm IS NULL
        OR (
            LEAST(min_sheet_width_mm, min_sheet_height_mm) <= LEAST(max_sheet_width_mm, max_sheet_height_mm)
            AND GREATEST(min_sheet_width_mm, min_sheet_height_mm) <= GREATEST(max_sheet_width_mm, max_sheet_height_mm)
        )
    ),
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

-- Máquina de impresión de cada registro de planchas (sin ON DELETE: una máquina referenciada no se borra).
ALTER TABLE indicolors.production_order_plates
    ADD CONSTRAINT production_order_plates_print_machine_fk
        FOREIGN KEY (print_machine_id) REFERENCES indicolors.machines (machine_id);

GRANT ALL PRIVILEGES ON TABLE indicolors.machines TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.machines TO indicolors_app;

-- 50.0 DATOS SEMILLA MÁQUINAS (company-seed-001), una preferida por fase + CPC GTO VP 52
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

-- ============================================================================
-- 50.1 HISTORIAL DE COSTO/HORA POR MÁQUINA (auditoría de recálculo de tarifas)
-- ============================================================================
CREATE TABLE indicolors.machine_cost_history (
    machine_cost_history_id    CHARACTER VARYING(64)       NOT NULL DEFAULT gen_random_uuid()::text,
    company_id                 CHARACTER VARYING(64)       NOT NULL,
    machine_id                 CHARACTER VARYING(64)       NOT NULL,
    cost_per_hour              NUMERIC(12,2)                NOT NULL,
    purchase_cost               NUMERIC(14,2)                NOT NULL,
    annual_maintenance_cost     NUMERIC(14,2)                NOT NULL,
    monthly_operator_cost       NUMERIC(14,2)                NOT NULL,
    energy_cost_per_hour        NUMERIC(12,2)                NOT NULL,
    productive_hours_per_year   NUMERIC(10,2)                NOT NULL,
    effective_from              TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    changed_by                  CHARACTER VARYING(64),
    CONSTRAINT machine_cost_history_pkey PRIMARY KEY (machine_cost_history_id),
    CONSTRAINT machine_cost_history_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT machine_cost_history_machine_fk
        FOREIGN KEY (machine_id) REFERENCES indicolors.machines (machine_id) ON DELETE CASCADE,
    CONSTRAINT machine_cost_history_changed_by_fk
        FOREIGN KEY (changed_by) REFERENCES indicolors.users (user_id)
);

CREATE INDEX idx_machine_cost_history_company_id ON indicolors.machine_cost_history (company_id);
CREATE INDEX idx_machine_cost_history_machine_id ON indicolors.machine_cost_history (machine_id, effective_from DESC);

COMMENT ON TABLE indicolors.machine_cost_history IS 'Auditoría append-only de cada recálculo de costo/hora de una máquina; se recomienda recalcular tarifas al menos cada trimestre o cuando cambie un costo significativo';
COMMENT ON COLUMN indicolors.machine_cost_history.machine_cost_history_id IS 'Identificador único del registro histórico';
COMMENT ON COLUMN indicolors.machine_cost_history.company_id IS 'Identificador de la empresa dueña del registro';
COMMENT ON COLUMN indicolors.machine_cost_history.machine_id IS 'Identificador de la máquina (FK a machines)';
COMMENT ON COLUMN indicolors.machine_cost_history.cost_per_hour IS 'Snapshot del costo/hora resultante en ese momento';
COMMENT ON COLUMN indicolors.machine_cost_history.purchase_cost IS 'Snapshot del costo de adquisición en ese momento';
COMMENT ON COLUMN indicolors.machine_cost_history.annual_maintenance_cost IS 'Snapshot del mantenimiento anual en ese momento';
COMMENT ON COLUMN indicolors.machine_cost_history.monthly_operator_cost IS 'Snapshot del costo mensual del operario en ese momento';
COMMENT ON COLUMN indicolors.machine_cost_history.energy_cost_per_hour IS 'Snapshot del costo de energía por hora en ese momento';
COMMENT ON COLUMN indicolors.machine_cost_history.productive_hours_per_year IS 'Snapshot de las horas productivas al año en ese momento';
COMMENT ON COLUMN indicolors.machine_cost_history.effective_from IS 'Fecha/hora desde la que aplica este costo/hora';
COMMENT ON COLUMN indicolors.machine_cost_history.changed_by IS 'Usuario que generó el cambio (FK a users); NULL si fue un proceso automático';

GRANT ALL PRIVILEGES ON TABLE indicolors.machine_cost_history TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.machine_cost_history TO indicolors_app;

-- Trigger: cada vez que se crea una máquina o cambia cualquier componente de
-- su costo (y por lo tanto cost_per_hour, columna generada), se deja rastro
-- en machine_cost_history. No requiere que el backend se acuerde de hacerlo.
CREATE OR REPLACE FUNCTION indicolors.fn_log_machine_cost_history()
RETURNS TRIGGER AS $$
DECLARE
    v_changed_by CHARACTER VARYING(64);
    v_force TEXT;
BEGIN
    -- El backend fija estas variables de sesión (transaction-local) para
    -- atribuir el cambio y, en el recálculo trimestral, dejar auditoría
    -- aunque el costo/hora no haya variado.
    v_changed_by := NULLIF(current_setting('inkcore.changed_by', true), '');
    v_force := current_setting('inkcore.force_machine_cost_history', true);

    IF TG_OP = 'INSERT'
       OR NEW.cost_per_hour IS DISTINCT FROM OLD.cost_per_hour
       OR v_force = 'on'
    THEN
        INSERT INTO indicolors.machine_cost_history (
            company_id, machine_id, cost_per_hour, purchase_cost,
            annual_maintenance_cost, monthly_operator_cost,
            energy_cost_per_hour, productive_hours_per_year, changed_by
        )
        VALUES (
            NEW.company_id, NEW.machine_id, NEW.cost_per_hour, NEW.purchase_cost,
            NEW.annual_maintenance_cost, NEW.monthly_operator_cost,
            NEW.energy_cost_per_hour, NEW.productive_hours_per_year, v_changed_by
        );
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_machines_log_cost_history ON indicolors.machines;
CREATE TRIGGER trg_machines_log_cost_history
    AFTER INSERT OR UPDATE ON indicolors.machines
    FOR EACH ROW
    EXECUTE FUNCTION indicolors.fn_log_machine_cost_history();

COMMENT ON FUNCTION indicolors.fn_log_machine_cost_history() IS
    'Inserta un snapshot en machine_cost_history al crear una máquina o cuando cambia su cost_per_hour calculado';

-- ============================================================================
-- 50.2 USO DE MÁQUINA POR FASE DE LA ORDEN (Preprensa/Corte/Impresión/Terminados/Acabados)
-- ============================================================================
CREATE TABLE indicolors.production_order_machine_usage (
    production_order_machine_usage_id CHARACTER VARYING(64)       NOT NULL DEFAULT gen_random_uuid()::text,
    company_id                        CHARACTER VARYING(64)       NOT NULL,
    production_order_id               CHARACTER VARYING(64)       NOT NULL,
    phase                              CHARACTER VARYING(20)       NOT NULL,
    plate_id                          CHARACTER VARYING(64),
    catalog_item_id                   CHARACTER VARYING(64),
    catalog_item_name_snapshot        CHARACTER VARYING(150),
    machine_id                        CHARACTER VARYING(64)       NOT NULL,
    machine_name_snapshot             CHARACTER VARYING(150)      NOT NULL,
    cost_per_hour_snapshot            NUMERIC(12,2)               NOT NULL,
    estimated_setup_minutes           INTEGER                     NOT NULL DEFAULT 0,
    estimated_run_minutes             INTEGER                     NOT NULL DEFAULT 0,
    estimated_machine_cost            NUMERIC(12,2) GENERATED ALWAYS AS (
        ((estimated_setup_minutes + estimated_run_minutes) / 60.0) * cost_per_hour_snapshot
    ) STORED,
    actual_setup_minutes              INTEGER,
    actual_run_minutes                INTEGER,
    actual_machine_cost               NUMERIC(12,2) GENERATED ALWAYS AS (
        CASE
            WHEN actual_setup_minutes IS NULL AND actual_run_minutes IS NULL THEN NULL
            ELSE ((COALESCE(actual_setup_minutes, 0) + COALESCE(actual_run_minutes, 0)) / 60.0) * cost_per_hour_snapshot
        END
    ) STORED,
    planned_waste_percentage          NUMERIC(8,2),
    created_at                        TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    updated_at                        TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    CONSTRAINT production_order_machine_usage_pkey PRIMARY KEY (production_order_machine_usage_id),
    CONSTRAINT production_order_machine_usage_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT production_order_machine_usage_order_fk
        FOREIGN KEY (production_order_id) REFERENCES indicolors.production_orders (production_order_id) ON DELETE CASCADE,
    CONSTRAINT production_order_machine_usage_machine_fk
        FOREIGN KEY (machine_id) REFERENCES indicolors.machines (machine_id),
    CONSTRAINT production_order_machine_usage_phase_check
        CHECK (phase IN ('preprensa','corte-papel','impresion','terminados','acabados')),
    CONSTRAINT production_order_machine_usage_estimated_setup_check CHECK (estimated_setup_minutes >= 0),
    CONSTRAINT production_order_machine_usage_estimated_run_check CHECK (estimated_run_minutes >= 0),
    CONSTRAINT production_order_machine_usage_actual_setup_check CHECK (actual_setup_minutes IS NULL OR actual_setup_minutes >= 0),
    CONSTRAINT production_order_machine_usage_actual_run_check CHECK (actual_run_minutes IS NULL OR actual_run_minutes >= 0),
    CONSTRAINT production_order_machine_usage_planned_waste_check
        CHECK (planned_waste_percentage IS NULL OR planned_waste_percentage >= 0)
);

CREATE UNIQUE INDEX uq_production_order_machine_usage_item_slot
    ON indicolors.production_order_machine_usage (production_order_id, phase, plate_id, catalog_item_id)
    WHERE plate_id IS NOT NULL AND catalog_item_id IS NOT NULL;

CREATE UNIQUE INDEX uq_production_order_machine_usage_phase_machine
    ON indicolors.production_order_machine_usage (production_order_id, phase, machine_id)
    WHERE plate_id IS NULL AND catalog_item_id IS NULL;

CREATE INDEX idx_production_order_machine_usage_company_id ON indicolors.production_order_machine_usage (company_id);
CREATE INDEX idx_production_order_machine_usage_order_id ON indicolors.production_order_machine_usage (production_order_id);
CREATE INDEX idx_production_order_machine_usage_machine_id ON indicolors.production_order_machine_usage (machine_id);
CREATE INDEX idx_production_order_machine_usage_phase ON indicolors.production_order_machine_usage (production_order_id, phase);
CREATE INDEX idx_production_order_machine_usage_plate
    ON indicolors.production_order_machine_usage (production_order_id, phase, plate_id)
    WHERE plate_id IS NOT NULL;

COMMENT ON TABLE indicolors.production_order_machine_usage IS 'Uso de máquina por fase de una Orden de Producción (estimado al cotizar, real al cerrar la fase). Esta es la tabla que faltaba para dejar de costear solo por cantidad solicitada + material, y sí cargar el costo fijo real de la máquina en cada operación';
COMMENT ON COLUMN indicolors.production_order_machine_usage.production_order_machine_usage_id IS 'Identificador único del registro de uso de máquina';
COMMENT ON COLUMN indicolors.production_order_machine_usage.company_id IS 'Identificador de la empresa dueña del registro';
COMMENT ON COLUMN indicolors.production_order_machine_usage.production_order_id IS 'Identificador de la Orden de Producción a la que pertenece';
COMMENT ON COLUMN indicolors.production_order_machine_usage.phase IS 'Fase del wizard en la que se usó la máquina (mismo dominio que station_operation_events.phase)';
COMMENT ON COLUMN indicolors.production_order_machine_usage.plate_id IS 'Plancha / corteRowKey del postpress (terminados/acabados). NULL en preprensa, corte e impresión.';
COMMENT ON COLUMN indicolors.production_order_machine_usage.catalog_item_id IS 'Id de catálogo del terminado u operación de acabado. NULL fuera de esas fases.';
COMMENT ON COLUMN indicolors.production_order_machine_usage.catalog_item_name_snapshot IS 'Nombre del terminado/acabado al cotizar (solo UI / trazabilidad).';
COMMENT ON COLUMN indicolors.production_order_machine_usage.machine_id IS 'Identificador de la máquina usada (FK a machines)';
COMMENT ON COLUMN indicolors.production_order_machine_usage.machine_name_snapshot IS 'Snapshot del nombre de la máquina al momento de guardar';
COMMENT ON COLUMN indicolors.production_order_machine_usage.cost_per_hour_snapshot IS 'Snapshot del costo/hora de la máquina al momento de guardar; no debe recalcularse si luego cambia la tarifa de la máquina, para no alterar el costo histórico de la OP';
COMMENT ON COLUMN indicolors.production_order_machine_usage.estimated_setup_minutes IS 'Minutos estimados de arranque/calibración (montaje, registro de color) al cotizar';
COMMENT ON COLUMN indicolors.production_order_machine_usage.estimated_run_minutes IS 'Minutos estimados de producción efectiva al cotizar';
COMMENT ON COLUMN indicolors.production_order_machine_usage.estimated_machine_cost IS 'Costo de máquina estimado, calculado automáticamente: (minutos de arranque + minutos de producción) / 60 * costo/hora snapshot';
COMMENT ON COLUMN indicolors.production_order_machine_usage.actual_setup_minutes IS 'Minutos reales de arranque, capturados al cerrar la fase en el módulo Estación; NULL hasta que se registre';
COMMENT ON COLUMN indicolors.production_order_machine_usage.actual_run_minutes IS 'Minutos reales de producción, capturados al cerrar la fase; NULL hasta que se registre';
COMMENT ON COLUMN indicolors.production_order_machine_usage.actual_machine_cost IS 'Costo de máquina real, calculado automáticamente igual que el estimado pero con minutos reales; NULL mientras no se haya capturado ningún dato real';
COMMENT ON COLUMN indicolors.production_order_machine_usage.planned_waste_percentage IS 'Merma esperada (%) del slot. En terminados/acabados es por plancha×ítem; NULL fuera de esas fases o si no se cotizó.';
COMMENT ON COLUMN indicolors.production_order_machine_usage.created_at IS 'Fecha y hora de creación del registro';
COMMENT ON COLUMN indicolors.production_order_machine_usage.updated_at IS 'Fecha y hora de la última actualización del registro';

GRANT ALL PRIVILEGES ON TABLE indicolors.production_order_machine_usage TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.production_order_machine_usage TO indicolors_app;

-- ============================================================================
-- 50.3 MERMAS Y DESPERDICIOS VALORIZADOS POR FASE
-- ============================================================================
CREATE TABLE indicolors.production_order_waste_records (
    production_order_waste_record_id CHARACTER VARYING(64)       NOT NULL DEFAULT gen_random_uuid()::text,
    company_id                       CHARACTER VARYING(64)       NOT NULL,
    production_order_id              CHARACTER VARYING(64)       NOT NULL,
    phase                            CHARACTER VARYING(20)       NOT NULL,
    waste_category                   CHARACTER VARYING(20)       NOT NULL,
    waste_origin                     CHARACTER VARYING(20)       NOT NULL DEFAULT 'exceso',
    material_type                    CHARACTER VARYING(20)       NOT NULL,
    paper_row_id                     CHARACTER VARYING(64),
    postpress_line_id                CHARACTER VARYING(64),
    planned_quantity                 NUMERIC(12,2)                NOT NULL DEFAULT 0,
    actual_quantity                  NUMERIC(12,2),
    unit_cost_snapshot               NUMERIC(12,2)                NOT NULL,
    planned_cost                     NUMERIC(12,2) GENERATED ALWAYS AS (planned_quantity * unit_cost_snapshot) STORED,
    actual_cost                      NUMERIC(12,2) GENERATED ALWAYS AS (
        CASE WHEN actual_quantity IS NULL THEN NULL ELSE actual_quantity * unit_cost_snapshot END
    ) STORED,
    note                             TEXT,
    created_at                       TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    updated_at                       TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    CONSTRAINT production_order_waste_records_pkey PRIMARY KEY (production_order_waste_record_id),
    CONSTRAINT production_order_waste_records_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT production_order_waste_records_order_fk
        FOREIGN KEY (production_order_id) REFERENCES indicolors.production_orders (production_order_id) ON DELETE CASCADE,
    CONSTRAINT production_order_waste_records_paper_row_fk
        FOREIGN KEY (paper_row_id) REFERENCES indicolors.production_order_paper_rows (production_order_paper_row_id) ON DELETE SET NULL,
    CONSTRAINT production_order_waste_records_postpress_line_fk
        FOREIGN KEY (postpress_line_id) REFERENCES indicolors.production_order_postpress_lines (production_order_postpress_line_id) ON DELETE SET NULL,
    CONSTRAINT production_order_waste_records_phase_check
        CHECK (phase IN ('preprensa','corte-papel','impresion','terminados','acabados')),
    CONSTRAINT production_order_waste_records_category_check
        CHECK (waste_category IN ('merma_corte','merma_operativa','merma_administrativa','desperdicio')),
    CONSTRAINT production_order_waste_records_origin_check
        CHECK (waste_origin IN ('exceso','retrabajo')),
    CONSTRAINT production_order_waste_records_material_type_check
        CHECK (material_type IN ('papel','tinta','plancha','acabado','otro')),
    CONSTRAINT production_order_waste_records_planned_quantity_check CHECK (planned_quantity >= 0),
    CONSTRAINT production_order_waste_records_actual_quantity_check CHECK (actual_quantity IS NULL OR actual_quantity >= 0),
    CONSTRAINT production_order_waste_records_unit_cost_check CHECK (unit_cost_snapshot >= 0)
);

CREATE INDEX idx_production_order_waste_records_company_id ON indicolors.production_order_waste_records (company_id);
CREATE INDEX idx_production_order_waste_records_order_id ON indicolors.production_order_waste_records (production_order_id);
CREATE INDEX idx_production_order_waste_records_phase ON indicolors.production_order_waste_records (production_order_id, phase);
CREATE INDEX idx_production_order_waste_records_category ON indicolors.production_order_waste_records (waste_category);
CREATE INDEX idx_production_order_waste_records_paper_row_id ON indicolors.production_order_waste_records (paper_row_id);
CREATE INDEX idx_production_order_waste_records_postpress_line_id ON indicolors.production_order_waste_records (postpress_line_id);

COMMENT ON TABLE indicolors.production_order_waste_records IS 'Mermas (planificables: corte/operativa/administrativa) y desperdicios (no planificados) valorizados por fase de la Orden de Producción; base para comparar costo cotizado vs. costo real';
COMMENT ON COLUMN indicolors.production_order_waste_records.production_order_waste_record_id IS 'Identificador único del registro de merma/desperdicio';
COMMENT ON COLUMN indicolors.production_order_waste_records.company_id IS 'Identificador de la empresa dueña del registro';
COMMENT ON COLUMN indicolors.production_order_waste_records.production_order_id IS 'Identificador de la Orden de Producción a la que pertenece';
COMMENT ON COLUMN indicolors.production_order_waste_records.phase IS 'Fase del wizard en la que ocurre la merma/desperdicio';
COMMENT ON COLUMN indicolors.production_order_waste_records.waste_category IS 'merma_corte y merma_operativa son planificables/predecibles (se cotizan de antemano); merma_administrativa es diferencia de inventario/almacenaje; desperdicio es lo NO planificado, la fuga real de rentabilidad';
COMMENT ON COLUMN indicolors.production_order_waste_records.waste_origin IS 'exceso = lo que supera la merma al cerrar la fase; retrabajo = reimpresión o reproceso pagado por el taller. La aplicación solo distingue el origen cuando waste_category = desperdicio; el resto queda en exceso';
COMMENT ON COLUMN indicolors.production_order_waste_records.material_type IS 'Tipo de insumo afectado por la merma/desperdicio';
COMMENT ON COLUMN indicolors.production_order_waste_records.paper_row_id IS 'Fila de corte de papel asociada, cuando material_type=papel (FK opcional a production_order_paper_rows)';
COMMENT ON COLUMN indicolors.production_order_waste_records.postpress_line_id IS 'Línea de Terminados/Acabados asociada, cuando material_type=acabado (FK opcional a production_order_postpress_lines)';
COMMENT ON COLUMN indicolors.production_order_waste_records.planned_quantity IS 'Cantidad planificada. En corte-papel e impresión: pliegos fijos de arranque + base * porcentaje / 100. En preprensa, terminados y acabados: solo porcentaje sobre planchas o piezas. En desperdicio queda en 0';
COMMENT ON COLUMN indicolors.production_order_waste_records.actual_quantity IS 'En la merma, la parte de la cantidad observada que cabe en planned_quantity. El exceso va en otro registro desperdicio. NULL hasta el cierre de fase';
COMMENT ON COLUMN indicolors.production_order_waste_records.unit_cost_snapshot IS 'Costo unitario del material en el momento del registro. En desperdicio incluye la prorrata de material de la merma, máquina de la fase y, solo en impresión, tinta';
COMMENT ON COLUMN indicolors.production_order_waste_records.planned_cost IS 'Costo de la merma planificada, calculado automáticamente: planned_quantity * unit_cost_snapshot';
COMMENT ON COLUMN indicolors.production_order_waste_records.actual_cost IS 'Costo de la merma o del desperdicio real, calculado automáticamente; NULL mientras no se capture actual_quantity';
COMMENT ON COLUMN indicolors.production_order_waste_records.note IS 'En desperdicio, etiqueta del motivo (papel de mala calidad, mal cortado, ajuste de registro/color, cambio a medio tiro, defecto de impresión, otro). En la merma planificada de corte e impresión guarda el marcador arranque:<pliegos> para devolver los pliegos fijos al reabrir la orden';
COMMENT ON COLUMN indicolors.production_order_waste_records.created_at IS 'Fecha y hora de creación del registro';
COMMENT ON COLUMN indicolors.production_order_waste_records.updated_at IS 'Fecha y hora de la última actualización del registro';

GRANT ALL PRIVILEGES ON TABLE indicolors.production_order_waste_records TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.production_order_waste_records TO indicolors_app;

-- ============================================================================
-- 50.5 RESUMEN DE COSTOS POR ORDEN (tabla DERIVADA, mantenida por triggers,
-- mismo patrón que indicolors.accounts_receivable: nunca queda a cargo del
-- backend recordar sincronizarla)
-- ============================================================================
CREATE TABLE indicolors.production_order_cost_summary (
    production_order_id      CHARACTER VARYING(64)       NOT NULL,
    company_id                CHARACTER VARYING(64)       NOT NULL,
    estimated_material_cost   NUMERIC(14,2)               NOT NULL DEFAULT 0,
    estimated_machine_cost    NUMERIC(14,2)               NOT NULL DEFAULT 0,
    estimated_waste_cost      NUMERIC(14,2)               NOT NULL DEFAULT 0,
    estimated_merma_cost      NUMERIC(14,2)               NOT NULL DEFAULT 0,
    estimated_total_cost      NUMERIC(14,2)               NOT NULL DEFAULT 0,
    actual_material_cost      NUMERIC(14,2)               NOT NULL DEFAULT 0,
    actual_machine_cost       NUMERIC(14,2)               NOT NULL DEFAULT 0,
    actual_waste_cost         NUMERIC(14,2)               NOT NULL DEFAULT 0,
    actual_merma_cost         NUMERIC(14,2)               NOT NULL DEFAULT 0,
    actual_desperdicio_cost   NUMERIC(14,2)               NOT NULL DEFAULT 0,
    actual_total_cost         NUMERIC(14,2)               NOT NULL DEFAULT 0,
    quoted_price               NUMERIC(14,2),
    estimates_frozen           BOOLEAN                     NOT NULL DEFAULT FALSE,
    estimated_margin           NUMERIC(14,2) GENERATED ALWAYS AS (
        CASE WHEN quoted_price IS NULL THEN NULL ELSE quoted_price - estimated_total_cost END
    ) STORED,
    actual_margin               NUMERIC(14,2) GENERATED ALWAYS AS (
        CASE WHEN quoted_price IS NULL THEN NULL ELSE quoted_price - actual_total_cost END
    ) STORED,
    actual_margin_pct           NUMERIC(6,2) GENERATED ALWAYS AS (
        CASE WHEN quoted_price IS NULL OR quoted_price = 0 THEN NULL
             ELSE ROUND(((quoted_price - actual_total_cost) / quoted_price) * 100, 2)
        END
    ) STORED,
    updated_at                 TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    CONSTRAINT production_order_cost_summary_pkey PRIMARY KEY (production_order_id),
    CONSTRAINT production_order_cost_summary_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT production_order_cost_summary_order_fk
        FOREIGN KEY (production_order_id) REFERENCES indicolors.production_orders (production_order_id) ON DELETE CASCADE
);

CREATE INDEX idx_production_order_cost_summary_company_id ON indicolors.production_order_cost_summary (company_id);
CREATE INDEX idx_production_order_cost_summary_actual_margin_pct ON indicolors.production_order_cost_summary (company_id, actual_margin_pct);

COMMENT ON TABLE indicolors.production_order_cost_summary IS
    'Resumen derivado de costos por OP (1:1). Triggers en paper_rows, prepress_details, postpress_lines, '
    'machine_usage, waste_records y actual_cost_lines. Fuente del reporte de Rentabilidad (estimado vs real). '
    'Tras estimates_frozen no se reescriben estimated_* ni quoted_price.';
COMMENT ON COLUMN indicolors.production_order_cost_summary.production_order_id IS 'Identificador de la Orden de Producción (mismo id que production_orders, relación 1:1)';
COMMENT ON COLUMN indicolors.production_order_cost_summary.company_id IS 'Identificador de la empresa dueña del registro';
COMMENT ON COLUMN indicolors.production_order_cost_summary.estimated_material_cost IS
    'Papel + corte + planchas + diseño + terminados/acabados. Tras estimates_frozen queda fijado al snapshot de aprobación.';
COMMENT ON COLUMN indicolors.production_order_cost_summary.estimated_machine_cost IS 'Suma de production_order_machine_usage.estimated_machine_cost de todas las fases de la OP';
COMMENT ON COLUMN indicolors.production_order_cost_summary.estimated_waste_cost IS 'Suma de planned_cost de todos los registros. El desperdicio aporta 0 porque su planned_quantity es 0';
COMMENT ON COLUMN indicolors.production_order_cost_summary.estimated_merma_cost IS 'Suma de planned_cost donde waste_category es distinto de desperdicio';
COMMENT ON COLUMN indicolors.production_order_cost_summary.estimated_total_cost IS 'estimated_material_cost + estimated_machine_cost + estimated_waste_cost';
COMMENT ON COLUMN indicolors.production_order_cost_summary.actual_material_cost IS
    'Si hay production_order_actual_cost_lines: suma quantity×unit_cost; si no, igual al estimado (comportamiento previo).';
COMMENT ON COLUMN indicolors.production_order_cost_summary.actual_machine_cost IS 'Suma de production_order_machine_usage.actual_machine_cost cuando existe; si una fase aún no tiene dato real, se usa su estimated_machine_cost como mejor aproximación disponible';
COMMENT ON COLUMN indicolors.production_order_cost_summary.actual_waste_cost IS 'Suma de COALESCE(actual_cost, planned_cost) de todos los registros. Incluye merma real y desperdicio';
COMMENT ON COLUMN indicolors.production_order_cost_summary.actual_merma_cost IS 'Suma de COALESCE(actual_cost, planned_cost) donde waste_category es distinto de desperdicio';
COMMENT ON COLUMN indicolors.production_order_cost_summary.actual_desperdicio_cost IS 'Suma de COALESCE(actual_cost, 0) donde waste_category = desperdicio. No entra en el precio cobrado; sí entra en actual_waste_cost y por tanto en actual_total_cost';
COMMENT ON COLUMN indicolors.production_order_cost_summary.actual_total_cost IS 'actual_material_cost + actual_machine_cost + actual_waste_cost';
COMMENT ON COLUMN indicolors.production_order_cost_summary.quoted_price IS
    'Precio final cotizado al cliente (= totalToCharge del panel Cobro). Lo escribe el backend en PUT de '
    'etapa/cobro (no este trigger ni GET) y no cambia al registrar desperdicio o retrabajo. '
    'Fuente de totalToCharge en GET /production-orders/list. GET /get calcula totalToCharge en memoria '
    'del agregado sin persistir ni sincronizar quoted_price.';
COMMENT ON COLUMN indicolors.production_order_cost_summary.estimates_frozen IS
    'TRUE tras freeze: el trigger ya no pisa estimated_* ni quoted_price; actual_material usa líneas reales si existen.';
COMMENT ON COLUMN indicolors.production_order_cost_summary.estimated_margin IS 'quoted_price - estimated_total_cost; NULL mientras no se conozca quoted_price';
COMMENT ON COLUMN indicolors.production_order_cost_summary.actual_margin IS 'quoted_price - actual_total_cost; NULL mientras no se conozca quoted_price. Esta es la ganancia neta real de la OP, no el margen que se puso en la cotización';
COMMENT ON COLUMN indicolors.production_order_cost_summary.actual_margin_pct IS 'Margen real como % del precio cotizado; usado para resaltar en el reporte las órdenes que están dejando pérdida';
COMMENT ON COLUMN indicolors.production_order_cost_summary.updated_at IS 'Fecha y hora del último recálculo automático';

GRANT ALL PRIVILEGES ON TABLE indicolors.production_order_cost_summary TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.production_order_cost_summary TO indicolors_app;

-- ============================================================================
-- 50.5.1 BASELINE DE COSTOS ESTIMADOS (snapshot al aprobar cotización)
-- ============================================================================
CREATE TABLE indicolors.production_order_cost_baseline_lines (
    production_order_cost_baseline_line_id CHARACTER VARYING(64) NOT NULL DEFAULT gen_random_uuid()::text,
    company_id                             CHARACTER VARYING(64) NOT NULL,
    production_order_id                    CHARACTER VARYING(64) NOT NULL,
    phase                                  CHARACTER VARYING(30) NOT NULL,
    line_kind                              CHARACTER VARYING(30) NOT NULL,
    source_ref_id                          CHARACTER VARYING(64),
    supply_name                            CHARACTER VARYING(200) NOT NULL,
    quantity                               NUMERIC(14,4)         NOT NULL DEFAULT 0,
    unit_cost                              NUMERIC(14,4)         NOT NULL DEFAULT 0,
    total_cost                             NUMERIC(14,2)         NOT NULL DEFAULT 0,
    frozen_at                              TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    CONSTRAINT production_order_cost_baseline_lines_pkey PRIMARY KEY (production_order_cost_baseline_line_id),
    CONSTRAINT production_order_cost_baseline_lines_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT production_order_cost_baseline_lines_order_fk
        FOREIGN KEY (production_order_id) REFERENCES indicolors.production_orders (production_order_id) ON DELETE CASCADE,
    CONSTRAINT production_order_cost_baseline_lines_phase_check CHECK (
        phase IN ('preprensa', 'corte-papel', 'impresion', 'terminados', 'acabados')
    ),
    CONSTRAINT production_order_cost_baseline_lines_qty_check CHECK (quantity >= 0),
    CONSTRAINT production_order_cost_baseline_lines_unit_check CHECK (unit_cost >= 0),
    CONSTRAINT production_order_cost_baseline_lines_total_check CHECK (total_cost >= 0)
);

CREATE INDEX idx_po_cost_baseline_order
    ON indicolors.production_order_cost_baseline_lines (production_order_id);
CREATE INDEX idx_po_cost_baseline_company_order
    ON indicolors.production_order_cost_baseline_lines (company_id, production_order_id);

COMMENT ON TABLE indicolors.production_order_cost_baseline_lines IS
    'Snapshot de costos estimados por etapa al aprobar la cotización (baseline de comparación). No se reescribe con cambios posteriores de planta.';
COMMENT ON COLUMN indicolors.production_order_cost_baseline_lines.line_kind IS
    'Clasificador escrito solo por el backend (PAPER, CUT, PLATE, DESIGN, NEW_PLATE, ASSEMBLY, INK, POSTPRESS, MACHINE, WASTE, OTHER, …). Sin CHECK para no bloquear nuevos tipos.';

GRANT ALL PRIVILEGES ON TABLE indicolors.production_order_cost_baseline_lines TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.production_order_cost_baseline_lines TO indicolors_app;

-- ============================================================================
-- 50.5.2 LÍNEAS DE COSTO REAL DE MATERIAL
-- ============================================================================
CREATE TABLE indicolors.production_order_actual_cost_lines (
    production_order_actual_cost_line_id   CHARACTER VARYING(64) NOT NULL DEFAULT gen_random_uuid()::text,
    company_id                             CHARACTER VARYING(64) NOT NULL,
    production_order_id                    CHARACTER VARYING(64) NOT NULL,
    phase                                  CHARACTER VARYING(30) NOT NULL,
    baseline_line_id                       CHARACTER VARYING(64),
    supply_name                            CHARACTER VARYING(200) NOT NULL,
    quantity                               NUMERIC(14,4)         NOT NULL DEFAULT 0,
    unit_cost                              NUMERIC(14,4)         NOT NULL DEFAULT 0,
    total_cost                             NUMERIC(14,2) GENERATED ALWAYS AS (ROUND(quantity * unit_cost, 2)) STORED,
    supplier_id                            CHARACTER VARYING(64),
    supplier_name                          CHARACTER VARYING(200),
    cost_date                              DATE                  NOT NULL DEFAULT CURRENT_DATE,
    notes                                  CHARACTER VARYING(1000),
    created_by                             CHARACTER VARYING(64),
    created_at                             TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    updated_at                             TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    CONSTRAINT production_order_actual_cost_lines_pkey PRIMARY KEY (production_order_actual_cost_line_id),
    CONSTRAINT production_order_actual_cost_lines_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT production_order_actual_cost_lines_order_fk
        FOREIGN KEY (production_order_id) REFERENCES indicolors.production_orders (production_order_id) ON DELETE CASCADE,
    CONSTRAINT production_order_actual_cost_lines_baseline_fk
        FOREIGN KEY (baseline_line_id) REFERENCES indicolors.production_order_cost_baseline_lines (production_order_cost_baseline_line_id)
        ON DELETE SET NULL,
    CONSTRAINT production_order_actual_cost_lines_phase_check CHECK (
        phase IN ('preprensa', 'corte-papel', 'impresion', 'terminados', 'acabados')
    ),
    CONSTRAINT production_order_actual_cost_lines_qty_check CHECK (quantity >= 0),
    CONSTRAINT production_order_actual_cost_lines_unit_check CHECK (unit_cost >= 0)
);

CREATE INDEX idx_po_actual_cost_order
    ON indicolors.production_order_actual_cost_lines (production_order_id);
CREATE INDEX idx_po_actual_cost_company_order
    ON indicolors.production_order_actual_cost_lines (company_id, production_order_id);
CREATE INDEX idx_po_actual_cost_phase
    ON indicolors.production_order_actual_cost_lines (production_order_id, phase);

COMMENT ON TABLE indicolors.production_order_actual_cost_lines IS
    'Costos reales de insumos/material por etapa tras la aprobación. La ganancia/sobrecosto permanece en la etapa; no altera quoted_price.';

GRANT ALL PRIVILEGES ON TABLE indicolors.production_order_actual_cost_lines TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.production_order_actual_cost_lines TO indicolors_app;

-- ============================================================================
-- 50.6 FUNCIÓN COMPARTIDA DE RECÁLCULO + TRIGGERS EN TODAS LAS TABLAS FUENTE
-- ============================================================================
CREATE OR REPLACE FUNCTION indicolors.fn_recalc_production_order_cost_summary(
    p_production_order_id CHARACTER VARYING(64),
    p_company_id           CHARACTER VARYING(64)
)
RETURNS VOID AS $$
DECLARE
    v_material_cost        NUMERIC(14,2);
    v_machine_est          NUMERIC(14,2);
    v_machine_act          NUMERIC(14,2);
    v_waste_est            NUMERIC(14,2);
    v_waste_act            NUMERIC(14,2);
    v_merma_est            NUMERIC(14,2);
    v_merma_act            NUMERIC(14,2);
    v_desperdicio_act      NUMERIC(14,2);
    v_quoted_price         NUMERIC(14,2);
    v_frozen               BOOLEAN;
    v_actual_material      NUMERIC(14,2);
    v_has_actual_lines     BOOLEAN;
BEGIN
    SELECT COALESCE(cs.estimates_frozen, FALSE), cs.quoted_price
    INTO v_frozen, v_quoted_price
    FROM indicolors.production_order_cost_summary cs
    WHERE cs.production_order_id = p_production_order_id;

    IF NOT FOUND THEN
        v_frozen := FALSE;
        v_quoted_price := NULL;
    END IF;

    -- Material vivo (solo se aplica a estimated_* si aún no está congelado)
    SELECT COALESCE(SUM(pr.total_paper_value), 0) + COALESCE(SUM(pr.total_cut_value), 0)
    INTO v_material_cost
    FROM indicolors.production_order_paper_rows pr
    WHERE pr.production_order_id = p_production_order_id;

    v_material_cost := v_material_cost
        + COALESCE((
            SELECT COALESCE(pd.total_plates_value, 0)
                 + COALESCE(pd.design_cost, 0)
                 + COALESCE(pd.new_plate_cost, 0)
            FROM indicolors.production_order_prepress_details pd
            WHERE pd.production_order_id = p_production_order_id
          ), 0)
        + COALESCE((
            SELECT SUM(pl.charged_price)
            FROM indicolors.production_order_postpress_lines pl
            JOIN indicolors.production_order_postpress_records rec
                ON rec.production_order_postpress_record_id = pl.record_id
            WHERE rec.production_order_id = p_production_order_id
          ), 0);

    SELECT COALESCE(SUM(mu.estimated_machine_cost), 0),
           COALESCE(SUM(COALESCE(mu.actual_machine_cost, mu.estimated_machine_cost)), 0)
    INTO v_machine_est, v_machine_act
    FROM indicolors.production_order_machine_usage mu
    WHERE mu.production_order_id = p_production_order_id;

    SELECT COALESCE(SUM(wr.planned_cost), 0),
           COALESCE(SUM(COALESCE(wr.actual_cost, wr.planned_cost)), 0)
    INTO v_waste_est, v_waste_act
    FROM indicolors.production_order_waste_records wr
    WHERE wr.production_order_id = p_production_order_id;

    SELECT COALESCE(SUM(wr.planned_cost), 0),
           COALESCE(SUM(COALESCE(wr.actual_cost, wr.planned_cost)), 0)
    INTO v_merma_est, v_merma_act
    FROM indicolors.production_order_waste_records wr
    WHERE wr.production_order_id = p_production_order_id
      AND wr.waste_category <> 'desperdicio';

    SELECT COALESCE(SUM(COALESCE(wr.actual_cost, 0)), 0)
    INTO v_desperdicio_act
    FROM indicolors.production_order_waste_records wr
    WHERE wr.production_order_id = p_production_order_id
      AND wr.waste_category = 'desperdicio';

    SELECT EXISTS (
        SELECT 1
        FROM indicolors.production_order_actual_cost_lines acl
        WHERE acl.production_order_id = p_production_order_id
    ) INTO v_has_actual_lines;

    IF v_has_actual_lines THEN
        SELECT COALESCE(SUM(acl.total_cost), 0)
        INTO v_actual_material
        FROM indicolors.production_order_actual_cost_lines acl
        WHERE acl.production_order_id = p_production_order_id;
    ELSE
        v_actual_material := NULL;
    END IF;

    IF v_frozen THEN
        UPDATE indicolors.production_order_cost_summary cs
        SET actual_material_cost    = COALESCE(v_actual_material, cs.estimated_material_cost),
            actual_machine_cost     = v_machine_act,
            actual_waste_cost       = v_waste_act,
            actual_merma_cost       = v_merma_act,
            actual_desperdicio_cost = v_desperdicio_act,
            actual_total_cost       = COALESCE(v_actual_material, cs.estimated_material_cost)
                                      + v_machine_act + v_waste_act,
            updated_at              = now()
        WHERE cs.production_order_id = p_production_order_id;
    ELSE
        INSERT INTO indicolors.production_order_cost_summary (
            production_order_id, company_id,
            estimated_material_cost, estimated_machine_cost, estimated_waste_cost, estimated_merma_cost, estimated_total_cost,
            actual_material_cost, actual_machine_cost, actual_waste_cost, actual_merma_cost, actual_desperdicio_cost, actual_total_cost,
            quoted_price, estimates_frozen, updated_at
        )
        VALUES (
            p_production_order_id, p_company_id,
            v_material_cost, v_machine_est, v_waste_est, v_merma_est, v_material_cost + v_machine_est + v_waste_est,
            COALESCE(v_actual_material, v_material_cost), v_machine_act, v_waste_act, v_merma_act, v_desperdicio_act,
            COALESCE(v_actual_material, v_material_cost) + v_machine_act + v_waste_act,
            v_quoted_price, FALSE, now()
        )
        ON CONFLICT (production_order_id) DO UPDATE SET
            estimated_material_cost = EXCLUDED.estimated_material_cost,
            estimated_machine_cost  = EXCLUDED.estimated_machine_cost,
            estimated_waste_cost    = EXCLUDED.estimated_waste_cost,
            estimated_merma_cost    = EXCLUDED.estimated_merma_cost,
            estimated_total_cost    = EXCLUDED.estimated_total_cost,
            actual_material_cost    = EXCLUDED.actual_material_cost,
            actual_machine_cost     = EXCLUDED.actual_machine_cost,
            actual_waste_cost       = EXCLUDED.actual_waste_cost,
            actual_merma_cost       = EXCLUDED.actual_merma_cost,
            actual_desperdicio_cost = EXCLUDED.actual_desperdicio_cost,
            actual_total_cost       = EXCLUDED.actual_total_cost,
            updated_at              = now()
        WHERE indicolors.production_order_cost_summary.estimates_frozen IS NOT TRUE;
    END IF;
END;
$$ LANGUAGE plpgsql;

COMMENT ON FUNCTION indicolors.fn_recalc_production_order_cost_summary(CHARACTER VARYING, CHARACTER VARYING) IS
    'Recalcula production_order_cost_summary. Si estimates_frozen, fija estimated_* y solo actualiza reales '
    '(material desde production_order_actual_cost_lines si existen).';

-- --- Trigger wrappers por tabla fuente (cada uno resuelve production_order_id
-- --- y company_id según su propia estructura, y llama a la función compartida) ---

CREATE OR REPLACE FUNCTION indicolors.fn_trg_recalc_cost_summary_from_paper_rows()
RETURNS TRIGGER AS $$
DECLARE
    v_order_id CHARACTER VARYING(64);
    v_company_id CHARACTER VARYING(64);
BEGIN
    IF TG_OP = 'DELETE' THEN
        v_order_id := OLD.production_order_id;
        v_company_id := OLD.company_id;
    ELSE
        v_order_id := NEW.production_order_id;
        v_company_id := NEW.company_id;
    END IF;
    PERFORM indicolors.fn_recalc_production_order_cost_summary(v_order_id, v_company_id);
    RETURN NULL;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_paper_rows_recalc_cost_summary ON indicolors.production_order_paper_rows;
CREATE TRIGGER trg_paper_rows_recalc_cost_summary
    AFTER INSERT OR UPDATE OR DELETE ON indicolors.production_order_paper_rows
    FOR EACH ROW
    EXECUTE FUNCTION indicolors.fn_trg_recalc_cost_summary_from_paper_rows();

CREATE OR REPLACE FUNCTION indicolors.fn_trg_recalc_cost_summary_from_prepress_details()
RETURNS TRIGGER AS $$
DECLARE
    v_order_id CHARACTER VARYING(64);
    v_company_id CHARACTER VARYING(64);
BEGIN
    IF TG_OP = 'DELETE' THEN
        v_order_id := OLD.production_order_id;
        v_company_id := OLD.company_id;
    ELSE
        v_order_id := NEW.production_order_id;
        v_company_id := NEW.company_id;
    END IF;
    PERFORM indicolors.fn_recalc_production_order_cost_summary(v_order_id, v_company_id);
    RETURN NULL;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_prepress_details_recalc_cost_summary ON indicolors.production_order_prepress_details;
CREATE TRIGGER trg_prepress_details_recalc_cost_summary
    AFTER INSERT OR UPDATE OR DELETE ON indicolors.production_order_prepress_details
    FOR EACH ROW
    EXECUTE FUNCTION indicolors.fn_trg_recalc_cost_summary_from_prepress_details();

CREATE OR REPLACE FUNCTION indicolors.fn_trg_recalc_cost_summary_from_postpress_lines()
RETURNS TRIGGER AS $$
DECLARE
    v_order_id CHARACTER VARYING(64);
    v_company_id CHARACTER VARYING(64);
    v_record_id CHARACTER VARYING(64);
BEGIN
    v_record_id := CASE WHEN TG_OP = 'DELETE' THEN OLD.record_id ELSE NEW.record_id END;
    v_company_id := CASE WHEN TG_OP = 'DELETE' THEN OLD.company_id ELSE NEW.company_id END;

    SELECT rec.production_order_id INTO v_order_id
    FROM indicolors.production_order_postpress_records rec
    WHERE rec.production_order_postpress_record_id = v_record_id;

    IF v_order_id IS NOT NULL THEN
        PERFORM indicolors.fn_recalc_production_order_cost_summary(v_order_id, v_company_id);
    END IF;
    RETURN NULL;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_postpress_lines_recalc_cost_summary ON indicolors.production_order_postpress_lines;
CREATE TRIGGER trg_postpress_lines_recalc_cost_summary
    AFTER INSERT OR UPDATE OR DELETE ON indicolors.production_order_postpress_lines
    FOR EACH ROW
    EXECUTE FUNCTION indicolors.fn_trg_recalc_cost_summary_from_postpress_lines();

CREATE OR REPLACE FUNCTION indicolors.fn_trg_recalc_cost_summary_from_machine_usage()
RETURNS TRIGGER AS $$
DECLARE
    v_order_id CHARACTER VARYING(64);
    v_company_id CHARACTER VARYING(64);
BEGIN
    IF TG_OP = 'DELETE' THEN
        v_order_id := OLD.production_order_id;
        v_company_id := OLD.company_id;
    ELSE
        v_order_id := NEW.production_order_id;
        v_company_id := NEW.company_id;
    END IF;
    PERFORM indicolors.fn_recalc_production_order_cost_summary(v_order_id, v_company_id);
    RETURN NULL;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_machine_usage_recalc_cost_summary ON indicolors.production_order_machine_usage;
CREATE TRIGGER trg_machine_usage_recalc_cost_summary
    AFTER INSERT OR UPDATE OR DELETE ON indicolors.production_order_machine_usage
    FOR EACH ROW
    EXECUTE FUNCTION indicolors.fn_trg_recalc_cost_summary_from_machine_usage();

CREATE OR REPLACE FUNCTION indicolors.fn_trg_recalc_cost_summary_from_waste_records()
RETURNS TRIGGER AS $$
DECLARE
    v_order_id CHARACTER VARYING(64);
    v_company_id CHARACTER VARYING(64);
BEGIN
    IF TG_OP = 'DELETE' THEN
        v_order_id := OLD.production_order_id;
        v_company_id := OLD.company_id;
    ELSE
        v_order_id := NEW.production_order_id;
        v_company_id := NEW.company_id;
    END IF;
    PERFORM indicolors.fn_recalc_production_order_cost_summary(v_order_id, v_company_id);
    RETURN NULL;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_waste_records_recalc_cost_summary ON indicolors.production_order_waste_records;
CREATE TRIGGER trg_waste_records_recalc_cost_summary
    AFTER INSERT OR UPDATE OR DELETE ON indicolors.production_order_waste_records
    FOR EACH ROW
    EXECUTE FUNCTION indicolors.fn_trg_recalc_cost_summary_from_waste_records();

CREATE OR REPLACE FUNCTION indicolors.fn_trg_recalc_cost_summary_from_actual_cost_lines()
RETURNS TRIGGER AS $$
DECLARE
    v_order_id CHARACTER VARYING(64);
    v_company_id CHARACTER VARYING(64);
BEGIN
    IF TG_OP = 'DELETE' THEN
        v_order_id := OLD.production_order_id;
        v_company_id := OLD.company_id;
    ELSE
        v_order_id := NEW.production_order_id;
        v_company_id := NEW.company_id;
    END IF;
    PERFORM indicolors.fn_recalc_production_order_cost_summary(v_order_id, v_company_id);
    RETURN NULL;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_actual_cost_lines_recalc_cost_summary
    ON indicolors.production_order_actual_cost_lines;
CREATE TRIGGER trg_actual_cost_lines_recalc_cost_summary
    AFTER INSERT OR UPDATE OR DELETE ON indicolors.production_order_actual_cost_lines
    FOR EACH ROW
    EXECUTE FUNCTION indicolors.fn_trg_recalc_cost_summary_from_actual_cost_lines();

COMMENT ON FUNCTION indicolors.fn_trg_recalc_cost_summary_from_paper_rows() IS 'Dispara el recálculo de production_order_cost_summary tras cualquier cambio en production_order_paper_rows';
COMMENT ON FUNCTION indicolors.fn_trg_recalc_cost_summary_from_prepress_details() IS 'Dispara el recálculo de production_order_cost_summary tras cualquier cambio en production_order_prepress_details';
COMMENT ON FUNCTION indicolors.fn_trg_recalc_cost_summary_from_postpress_lines() IS 'Dispara el recálculo de production_order_cost_summary tras cualquier cambio en production_order_postpress_lines, resolviendo production_order_id vía production_order_postpress_records';
COMMENT ON FUNCTION indicolors.fn_trg_recalc_cost_summary_from_machine_usage() IS 'Dispara el recálculo de production_order_cost_summary tras cualquier cambio en production_order_machine_usage';
COMMENT ON FUNCTION indicolors.fn_trg_recalc_cost_summary_from_waste_records() IS 'Dispara el recálculo de production_order_cost_summary tras cualquier cambio en production_order_waste_records';
COMMENT ON FUNCTION indicolors.fn_trg_recalc_cost_summary_from_actual_cost_lines() IS 'Dispara el recálculo de production_order_cost_summary tras cualquier cambio en production_order_actual_cost_lines';

-- ============================================================================
-- 50.7 REFUERZO DE PERMISOS (por si alguna tabla queda sin GRANT explícito)
-- ============================================================================
GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA indicolors TO indicolors_app;
GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA indicolors TO indicolors_app;

-- ============================================================================
-- 50.8 RANGOS DE MERMA Y PLIEGOS FIJOS DE ARRANQUE POR COMPAÑÍA
-- El backend no hardcodea 2%-5% / 3%-8%: son el valor inicial. La UI los
-- muestra como sugerencia; el default se aplica si el usuario no lo cambia.
-- Los pliegos fijos nacen en 0. En corte e impresión la cantidad planificada
-- es pliegos fijos + base * porcentaje / 100. El ejemplo 400 + 2% no se siembra.
-- ============================================================================
CREATE TABLE indicolors.company_waste_settings (
    company_id                              CHARACTER VARYING(64) NOT NULL,
    cut_waste_min_percentage                NUMERIC(5,2)          NOT NULL DEFAULT 2,
    cut_waste_max_percentage                NUMERIC(5,2)          NOT NULL DEFAULT 5,
    cut_waste_default_percentage            NUMERIC(5,2)          NOT NULL DEFAULT 2,
    operational_waste_min_percentage        NUMERIC(5,2)          NOT NULL DEFAULT 3,
    operational_waste_max_percentage        NUMERIC(5,2)          NOT NULL DEFAULT 8,
    operational_waste_default_percentage    NUMERIC(5,2)          NOT NULL DEFAULT 3,
    prepress_waste_min_percentage           NUMERIC(5,2)          NOT NULL DEFAULT 3,
    prepress_waste_max_percentage           NUMERIC(5,2)          NOT NULL DEFAULT 8,
    prepress_waste_default_percentage       NUMERIC(5,2)          NOT NULL DEFAULT 3,
    finished_waste_min_percentage           NUMERIC(5,2)          NOT NULL DEFAULT 3,
    finished_waste_max_percentage           NUMERIC(5,2)          NOT NULL DEFAULT 8,
    finished_waste_default_percentage       NUMERIC(5,2)          NOT NULL DEFAULT 3,
    finishing_waste_min_percentage          NUMERIC(5,2)          NOT NULL DEFAULT 3,
    finishing_waste_max_percentage          NUMERIC(5,2)          NOT NULL DEFAULT 8,
    finishing_waste_default_percentage      NUMERIC(5,2)          NOT NULL DEFAULT 3,
    cut_makeready_sheets                    NUMERIC(12,2)         NOT NULL DEFAULT 0,
    operational_makeready_sheets            NUMERIC(12,2)         NOT NULL DEFAULT 0,
    cut_waste_active                        BOOLEAN               NOT NULL DEFAULT TRUE,
    operational_waste_active                BOOLEAN               NOT NULL DEFAULT TRUE,
    prepress_waste_active                   BOOLEAN               NOT NULL DEFAULT TRUE,
    finished_waste_active                   BOOLEAN               NOT NULL DEFAULT TRUE,
    finishing_waste_active                  BOOLEAN               NOT NULL DEFAULT TRUE,
    updated_at                              TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    CONSTRAINT company_waste_settings_pkey PRIMARY KEY (company_id),
    CONSTRAINT company_waste_settings_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT company_waste_settings_cut_range_check
        CHECK (cut_waste_min_percentage >= 0 AND cut_waste_min_percentage <= cut_waste_max_percentage
               AND cut_waste_max_percentage <= 100
               AND cut_waste_default_percentage >= cut_waste_min_percentage
               AND cut_waste_default_percentage <= cut_waste_max_percentage),
    CONSTRAINT company_waste_settings_operational_range_check
        CHECK (operational_waste_min_percentage >= 0
               AND operational_waste_min_percentage <= operational_waste_max_percentage
               AND operational_waste_max_percentage <= 100
               AND operational_waste_default_percentage >= operational_waste_min_percentage
               AND operational_waste_default_percentage <= operational_waste_max_percentage),
    CONSTRAINT company_waste_settings_cut_makeready_check
        CHECK (cut_makeready_sheets >= 0),
    CONSTRAINT company_waste_settings_operational_makeready_check
        CHECK (operational_makeready_sheets >= 0),
    CONSTRAINT company_waste_settings_prepress_range_check
        CHECK (prepress_waste_min_percentage >= 0
               AND prepress_waste_min_percentage <= prepress_waste_max_percentage
               AND prepress_waste_max_percentage <= 100
               AND prepress_waste_default_percentage >= prepress_waste_min_percentage
               AND prepress_waste_default_percentage <= prepress_waste_max_percentage),
    CONSTRAINT company_waste_settings_finished_range_check
        CHECK (finished_waste_min_percentage >= 0
               AND finished_waste_min_percentage <= finished_waste_max_percentage
               AND finished_waste_max_percentage <= 100
               AND finished_waste_default_percentage >= finished_waste_min_percentage
               AND finished_waste_default_percentage <= finished_waste_max_percentage),
    CONSTRAINT company_waste_settings_finishing_range_check
        CHECK (finishing_waste_min_percentage >= 0
               AND finishing_waste_min_percentage <= finishing_waste_max_percentage
               AND finishing_waste_max_percentage <= 100
               AND finishing_waste_default_percentage >= finishing_waste_min_percentage
               AND finishing_waste_default_percentage <= finishing_waste_max_percentage)
);

COMMENT ON TABLE indicolors.company_waste_settings IS 'Rangos sugeridos, porcentaje por defecto y pliegos fijos de arranque de merma, configurables por compañía y por proceso';
COMMENT ON COLUMN indicolors.company_waste_settings.cut_waste_min_percentage IS 'Límite inferior sugerido en UI para merma_corte (inicial 2%)';
COMMENT ON COLUMN indicolors.company_waste_settings.cut_waste_max_percentage IS 'Límite superior sugerido en UI para merma_corte (inicial 5%)';
COMMENT ON COLUMN indicolors.company_waste_settings.cut_waste_default_percentage IS 'Porcentaje aplicado en Corte de papel si el usuario no lo cambia';
COMMENT ON COLUMN indicolors.company_waste_settings.operational_waste_min_percentage IS 'Límite inferior sugerido en UI para merma_operativa de impresión (inicial 3%)';
COMMENT ON COLUMN indicolors.company_waste_settings.operational_waste_max_percentage IS 'Límite superior sugerido en UI para merma_operativa de impresión (inicial 8%)';
COMMENT ON COLUMN indicolors.company_waste_settings.operational_waste_default_percentage IS 'Porcentaje aplicado en Impresión si el usuario no lo cambia';
COMMENT ON COLUMN indicolors.company_waste_settings.prepress_waste_min_percentage IS 'Límite inferior sugerido en UI para la merma de Preprensa. Inicialmente copia la merma operativa para no cambiar las órdenes ya cotizadas';
COMMENT ON COLUMN indicolors.company_waste_settings.prepress_waste_max_percentage IS 'Límite superior sugerido en UI para la merma de Preprensa';
COMMENT ON COLUMN indicolors.company_waste_settings.prepress_waste_default_percentage IS 'Porcentaje aplicado en Preprensa si el usuario no lo cambia';
COMMENT ON COLUMN indicolors.company_waste_settings.finished_waste_min_percentage IS 'Límite inferior sugerido en UI para la merma de Terminados. Inicialmente copia la merma operativa';
COMMENT ON COLUMN indicolors.company_waste_settings.finished_waste_max_percentage IS 'Límite superior sugerido en UI para la merma de Terminados';
COMMENT ON COLUMN indicolors.company_waste_settings.finished_waste_default_percentage IS 'Porcentaje aplicado en Terminados si el usuario no lo cambia';
COMMENT ON COLUMN indicolors.company_waste_settings.finishing_waste_min_percentage IS 'Límite inferior sugerido en UI para la merma de Acabados. Inicialmente copia la merma operativa';
COMMENT ON COLUMN indicolors.company_waste_settings.finishing_waste_max_percentage IS 'Límite superior sugerido en UI para la merma de Acabados';
COMMENT ON COLUMN indicolors.company_waste_settings.finishing_waste_default_percentage IS 'Porcentaje aplicado en Acabados si el usuario no lo cambia';
COMMENT ON COLUMN indicolors.company_waste_settings.cut_makeready_sheets IS 'Pliegos fijos de arranque de Corte de papel. Default 0 para no cambiar la cantidad planificada de las órdenes actuales; el ejemplo de UI 400 + 2% no se siembra aquí';
COMMENT ON COLUMN indicolors.company_waste_settings.operational_makeready_sheets IS 'Pliegos fijos de arranque de Impresión. Default 0 para no cambiar la cantidad planificada de las órdenes actuales; el ejemplo de UI 400 + 2% no se siembra aquí';
COMMENT ON COLUMN indicolors.company_waste_settings.cut_waste_active IS 'Si false, el rango de corte no se sugiere ni se aplica por defecto en OP.';
COMMENT ON COLUMN indicolors.company_waste_settings.operational_waste_active IS 'Si false, el rango de impresión no se sugiere ni se aplica por defecto en OP.';
COMMENT ON COLUMN indicolors.company_waste_settings.prepress_waste_active IS 'Si false, el rango de preprensa no se sugiere ni se aplica por defecto en OP.';
COMMENT ON COLUMN indicolors.company_waste_settings.finished_waste_active IS 'Si false, el rango de terminados no se sugiere ni se aplica por defecto en OP.';
COMMENT ON COLUMN indicolors.company_waste_settings.finishing_waste_active IS 'Si false, el rango de acabados no se sugiere ni se aplica por defecto en OP.';

GRANT ALL PRIVILEGES ON TABLE indicolors.company_waste_settings TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.company_waste_settings TO indicolors_app;

-- ============================================================================
-- 51. PREAJUSTE CPC (ink presetting)
-- ============================================================================

CREATE TABLE indicolors.ink_press_profiles (
    ink_press_profile_id   CHARACTER VARYING(64)  NOT NULL DEFAULT gen_random_uuid()::text,
    company_id             CHARACTER VARYING(64)  NOT NULL,
    machine_id             CHARACTER VARYING(64),
    name                   CHARACTER VARYING(150) NOT NULL,
    zones                  INTEGER                NOT NULL DEFAULT 16,
    usable_width_mm        NUMERIC(10,3)          NOT NULL DEFAULT 520,
    gripper_margin_mm      NUMERIC(10,3)          NOT NULL DEFAULT 0,
    side_margin_mm         NUMERIC(10,3)          NOT NULL DEFAULT 0,
    rotation_degrees       INTEGER                NOT NULL DEFAULT 0,
    reverse_zone_order     BOOLEAN                NOT NULL DEFAULT FALSE,
    unit_color_order       JSONB                  NOT NULL DEFAULT '["C","M","Y","K"]'::jsonb,
    panel_scale_min        NUMERIC(8,2)           NOT NULL DEFAULT 2,
    panel_scale_max        NUMERIC(8,2)           NOT NULL DEFAULT 16,
    active                 BOOLEAN                NOT NULL DEFAULT TRUE,
    created_at             TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    CONSTRAINT ink_press_profiles_pkey PRIMARY KEY (ink_press_profile_id),
    CONSTRAINT ink_press_profiles_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT ink_press_profiles_machine_fk
        FOREIGN KEY (machine_id) REFERENCES indicolors.machines (machine_id),
    CONSTRAINT ink_press_profiles_company_name_uq UNIQUE (company_id, name),
    CONSTRAINT ink_press_profiles_zones_ck CHECK (zones >= 1),
    CONSTRAINT ink_press_profiles_rotation_ck CHECK (rotation_degrees IN (0, 90, 180, 270))
);

CREATE UNIQUE INDEX uq_ink_press_profiles_machine
    ON indicolors.ink_press_profiles (machine_id)
    WHERE machine_id IS NOT NULL;
CREATE INDEX idx_ink_press_profiles_machine
    ON indicolors.ink_press_profiles (machine_id);

COMMENT ON TABLE indicolors.ink_press_profiles IS
    'Perfiles CPC de prensa (zonas, márgenes, orden de unidades) por compañía.';
COMMENT ON COLUMN indicolors.ink_press_profiles.machine_id IS
    'Máquina del catálogo (subetapa impresion-preajuste) asociada a este perfil CPC; semilla: Heidelberg GTO VP 52';

GRANT ALL PRIVILEGES ON TABLE indicolors.ink_press_profiles TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.ink_press_profiles TO indicolors_app;

INSERT INTO indicolors.ink_press_profiles (
    ink_press_profile_id, company_id, machine_id, name, zones, usable_width_mm,
    gripper_margin_mm, side_margin_mm, rotation_degrees, reverse_zone_order,
    unit_color_order, panel_scale_min, panel_scale_max, active
) VALUES (
    'ink-press-gto52-seed',
    'company-seed-001',
    'machine-seed-impresion-preajuste-001',
    'Heidelberg GTO VP 52',
    16, 520, 10, 0, 0, FALSE,
    '["C","M","Y","K"]'::jsonb, 2, 16, TRUE
) ON CONFLICT DO NOTHING;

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


-- ============================================
-- Access devices / Hikvision (Flyway V71–V76)
-- ============================================

-- Terminales de control de acceso / asistencia (Hikvision DS-K1T320MFX y compatibles).

CREATE TABLE indicolors.access_devices (
    device_id            CHARACTER VARYING(64)  NOT NULL DEFAULT gen_random_uuid()::text,
    company_id           CHARACTER VARYING(64)  NOT NULL,
    name                 CHARACTER VARYING(150) NOT NULL,
    description          TEXT,
    location             CHARACTER VARYING(200),
    model                CHARACTER VARYING(80)  NOT NULL DEFAULT 'DS-K1T320MFX',
    serial_number        CHARACTER VARYING(120),
    firmware_version     CHARACTER VARYING(80),
    ip_address           CHARACTER VARYING(45)  NOT NULL,
    port                 INTEGER                NOT NULL DEFAULT 80,
    protocol             CHARACTER VARYING(8)   NOT NULL DEFAULT 'http',
    verify_tls           BOOLEAN                NOT NULL DEFAULT FALSE,
    username             CHARACTER VARYING(100) NOT NULL,
    password_ciphertext  BYTEA                  NOT NULL,
    password_iv          BYTEA                  NOT NULL,
    password_tag         BYTEA                  NOT NULL,
    timezone             CHARACTER VARYING(64)  NOT NULL DEFAULT 'America/Bogota',
    attendance_mode      CHARACTER VARYING(20)  NOT NULL DEFAULT 'manual_auto',
    default_direction    CHARACTER VARYING(20)  NOT NULL DEFAULT 'check_in',
    webhook_token             CHARACTER VARYING(64)  NOT NULL,
    webhook_enabled           BOOLEAN                NOT NULL DEFAULT TRUE,
    webhook_base_url          CHARACTER VARYING(512),
    sync_log_retention_days   INTEGER                NOT NULL DEFAULT 14,
    sync_log_max_per_device    INTEGER                NOT NULL DEFAULT 200,
    status                    CHARACTER VARYING(20)  NOT NULL DEFAULT 'unknown',
    last_seen_at              TIMESTAMP WITH TIME ZONE,
    last_event_at             TIMESTAMP WITH TIME ZONE,
    last_sync_at              TIMESTAMP WITH TIME ZONE,
    is_active                 BOOLEAN                NOT NULL DEFAULT TRUE,
    created_by                CHARACTER VARYING(64),
    created_at                TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    updated_at                TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    CONSTRAINT access_devices_pkey PRIMARY KEY (device_id),
    CONSTRAINT access_devices_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT access_devices_created_by_fk
        FOREIGN KEY (created_by) REFERENCES indicolors.users (user_id),
    CONSTRAINT access_devices_webhook_token_uq UNIQUE (webhook_token),
    CONSTRAINT access_devices_serial_company_uq UNIQUE (company_id, serial_number),
    CONSTRAINT access_devices_port_ck CHECK (port >= 1 AND port <= 65535),
    CONSTRAINT access_devices_protocol_ck CHECK (protocol IN ('http', 'https')),
    CONSTRAINT access_devices_attendance_mode_ck
        CHECK (attendance_mode IN ('manual', 'auto', 'manual_auto')),
    CONSTRAINT access_devices_default_direction_ck
        CHECK (default_direction IN ('check_in', 'check_out')),
    CONSTRAINT access_devices_status_ck
        CHECK (status IN ('online', 'offline', 'unknown')),
    CONSTRAINT access_devices_sync_log_retention_ck
        CHECK (sync_log_retention_days >= 1 AND sync_log_retention_days <= 3650),
    CONSTRAINT access_devices_sync_log_max_ck
        CHECK (sync_log_max_per_device >= 10 AND sync_log_max_per_device <= 100000)
);

CREATE INDEX idx_access_devices_company_id ON indicolors.access_devices (company_id);
CREATE INDEX idx_access_devices_company_active ON indicolors.access_devices (company_id, is_active);
CREATE INDEX idx_access_devices_status ON indicolors.access_devices (company_id, status);
CREATE INDEX idx_access_devices_ip ON indicolors.access_devices (company_id, ip_address);

COMMENT ON TABLE indicolors.access_devices IS
    'Terminales Hikvision (u compatibles ISAPI) para control de acceso y asistencia. Contraseña cifrada AES-256-GCM; nunca en texto plano.';
COMMENT ON COLUMN indicolors.access_devices.password_ciphertext IS 'Contraseña del dispositivo cifrada (AES-256-GCM).';
COMMENT ON COLUMN indicolors.access_devices.password_iv IS 'IV (nonce) del cifrado AES-GCM.';
COMMENT ON COLUMN indicolors.access_devices.password_tag IS 'Auth tag AES-GCM.';
COMMENT ON COLUMN indicolors.access_devices.webhook_token IS 'Token opaco único para POST /hikvision/events/{token}.';
COMMENT ON COLUMN indicolors.access_devices.webhook_base_url IS
    'Base URL pública configurada desde el frontend para armar el webhook del terminal. Null = usar DEVICE_PUBLIC_BASE_URL del servidor.';
COMMENT ON COLUMN indicolors.access_devices.sync_log_retention_days IS
    'Días a conservar en device_sync_logs para este terminal (configurable en el frontend).';
COMMENT ON COLUMN indicolors.access_devices.sync_log_max_per_device IS
    'Máximo de filas de bitácora para este terminal (configurable en el frontend).';
COMMENT ON COLUMN indicolors.access_devices.serial_number IS 'Número de serie reportado por ISAPI; único por compañía cuando está presente.';

GRANT ALL PRIVILEGES ON TABLE indicolors.access_devices TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.access_devices TO indicolors_app;

-- Semilla demo: ciphertext/iv/tag placeholder (32/12/16 bytes). Reemplazar contraseña real desde la UI.
-- DEVICE_SECRET_KEY de demo documentada en docs/hikvision/README.md.
INSERT INTO indicolors.access_devices (
    device_id,
    company_id,
    name,
    description,
    location,
    model,
    serial_number,
    firmware_version,
    ip_address,
    port,
    protocol,
    verify_tls,
    username,
    password_ciphertext,
    password_iv,
    password_tag,
    timezone,
    attendance_mode,
    default_direction,
    webhook_token,
    webhook_enabled,
    status,
    is_active,
    created_by
) VALUES (
    'access-device-seed-001',
    'company-seed-001',
    'Portería principal',
    'Terminal demo Hikvision DS-K1T320MFX (reemplazar IP y contraseña).',
    'Recepción',
    'DS-K1T320MFX',
    NULL,
    NULL,
    '192.168.1.64',
    80,
    'http',
    FALSE,
    'admin',
    decode('0000000000000000000000000000000000000000000000000000000000000000', 'hex'),
    decode('000000000000000000000000', 'hex'),
    decode('00000000000000000000000000000000', 'hex'),
    'America/Bogota',
    'manual_auto',
    'check_in',
    'seed-webhook-token-access-device-001',
    TRUE,
    'unknown',
    TRUE,
    'seed-cfg-9f1a2b3c4d5e6f7a8b9c0d1e2f3a4b5c'
);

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

-- Mapa usuario InkCore ↔ employeeNo en cada terminal Hikvision.

CREATE TABLE indicolors.device_user_map (
    map_id        CHARACTER VARYING(64) NOT NULL DEFAULT gen_random_uuid()::text,
    device_id     CHARACTER VARYING(64) NOT NULL,
    company_id    CHARACTER VARYING(64) NOT NULL,
    user_id       CHARACTER VARYING(64) NOT NULL,
    employee_no   CHARACTER VARYING(32) NOT NULL,
    sync_status   CHARACTER VARYING(20) NOT NULL DEFAULT 'pending',
    last_error    TEXT,
    synced_at     TIMESTAMP WITH TIME ZONE,
    consent_at    TIMESTAMP WITH TIME ZONE,
    consent_note  TEXT,
    created_at    TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    updated_at    TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    CONSTRAINT device_user_map_pkey PRIMARY KEY (map_id),
    CONSTRAINT device_user_map_device_fk
        FOREIGN KEY (device_id) REFERENCES indicolors.access_devices (device_id) ON DELETE CASCADE,
    CONSTRAINT device_user_map_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT device_user_map_user_fk
        FOREIGN KEY (user_id) REFERENCES indicolors.users (user_id),
    CONSTRAINT device_user_map_device_employee_uq UNIQUE (device_id, employee_no),
    CONSTRAINT device_user_map_device_user_uq UNIQUE (device_id, user_id),
    CONSTRAINT device_user_map_sync_status_ck
        CHECK (sync_status IN ('pending', 'synced', 'error'))
);

CREATE INDEX idx_device_user_map_device ON indicolors.device_user_map (device_id, sync_status);
CREATE INDEX idx_device_user_map_user ON indicolors.device_user_map (user_id);
CREATE INDEX idx_device_user_map_company ON indicolors.device_user_map (company_id);

COMMENT ON TABLE indicolors.device_user_map IS
    'Enrolamiento lógico: usuario de InkCore (users) asociado a employeeNo en un terminal. La biometría vive en device_user_credentials.';
COMMENT ON COLUMN indicolors.device_user_map.consent_at IS
    'Momento en que se registró consentimiento del titular para tratamiento biométrico (Ley 1581).';
COMMENT ON COLUMN indicolors.device_user_map.consent_note IS
    'Nota / referencia del consentimiento (no almacenar biometría aquí).';

GRANT ALL PRIVILEGES ON TABLE indicolors.device_user_map TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.device_user_map TO indicolors_app;

-- Credenciales biométricas / tarjeta por mapa usuario-terminal.
-- Separado de indicolors.users (Ley 1581): no mezclar con datos de cuenta.

CREATE TABLE indicolors.device_user_credentials (
    credential_id     CHARACTER VARYING(64) NOT NULL DEFAULT gen_random_uuid()::text,
    map_id            CHARACTER VARYING(64) NOT NULL,
    company_id        CHARACTER VARYING(64) NOT NULL,
    credential_type   CHARACTER VARYING(20) NOT NULL,
    card_no           CHARACTER VARYING(64),
    face_object_key   CHARACTER VARYING(512),
    fingerprint_slots JSONB,
    raw_meta_json     JSONB,
    created_at        TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    updated_at        TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    CONSTRAINT device_user_credentials_pkey PRIMARY KEY (credential_id),
    CONSTRAINT device_user_credentials_map_fk
        FOREIGN KEY (map_id) REFERENCES indicolors.device_user_map (map_id) ON DELETE CASCADE,
    CONSTRAINT device_user_credentials_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT device_user_credentials_type_ck
        CHECK (credential_type IN ('card', 'face', 'fingerprint', 'password', 'mixed')),
    CONSTRAINT device_user_credentials_map_type_uq UNIQUE (map_id, credential_type)
);

CREATE INDEX idx_device_user_credentials_map ON indicolors.device_user_credentials (map_id);
CREATE INDEX idx_device_user_credentials_company ON indicolors.device_user_credentials (company_id);

COMMENT ON TABLE indicolors.device_user_credentials IS
    'Credenciales para sync ISAPI al terminal. Face/fingerprint como object keys privados o metadatos; nunca columnas en users.';
COMMENT ON COLUMN indicolors.device_user_credentials.face_object_key IS
    'Clave en object storage privado de la foto/plantilla facial (no URL pública).';
COMMENT ON COLUMN indicolors.device_user_credentials.fingerprint_slots IS
    'Metadatos de huellas (p. ej. slots enrolados); plantillas crudas preferiblemente fuera de BD.';

GRANT ALL PRIVILEGES ON TABLE indicolors.device_user_credentials TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.device_user_credentials TO indicolors_app;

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

-- Bitácora de acciones / sync / errores por terminal.

CREATE TABLE indicolors.device_sync_logs (
    log_id      CHARACTER VARYING(64) NOT NULL DEFAULT gen_random_uuid()::text,
    device_id   CHARACTER VARYING(64) NOT NULL,
    company_id  CHARACTER VARYING(64) NOT NULL,
    action      CHARACTER VARYING(80) NOT NULL,
    success     BOOLEAN               NOT NULL,
    message     TEXT,
    payload     JSONB,
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    CONSTRAINT device_sync_logs_pkey PRIMARY KEY (log_id),
    CONSTRAINT device_sync_logs_device_fk
        FOREIGN KEY (device_id) REFERENCES indicolors.access_devices (device_id) ON DELETE CASCADE,
    CONSTRAINT device_sync_logs_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id)
);

CREATE INDEX idx_device_sync_logs_device_time
    ON indicolors.device_sync_logs (device_id, created_at DESC);
CREATE INDEX idx_device_sync_logs_company_time
    ON indicolors.device_sync_logs (company_id, created_at DESC);

COMMENT ON TABLE indicolors.device_sync_logs IS
    'Auditoría de pruebas de conexión, apply-config, sync eventos, webhook errors, etc.';

GRANT ALL PRIVILEGES ON TABLE indicolors.device_sync_logs TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.device_sync_logs TO indicolors_app;


-- ============================================================================
-- 52. CONFIGURACIÓN, TARIFAS DE CORTE Y TIPOS DE PAPEL (Flyway V77–V79)
-- ============================================================================

-- Tabla company_settings: parámetros generales de la aplicación por compañía
-- (pantalla Configuración). Columnas tipadas, una fila por compañía.
-- Si la compañía no tiene fila, el API responde los valores por defecto.

CREATE TABLE IF NOT EXISTS indicolors.company_settings (
    company_id         CHARACTER VARYING(64)        NOT NULL,
    cut_trim_mm        NUMERIC(6,2)                 NOT NULL DEFAULT 0,
    prepress_bleed_mm  NUMERIC(5,2)                 NOT NULL DEFAULT 3,
    updated_at         TIMESTAMP WITHOUT TIME ZONE  NOT NULL DEFAULT now(),
    CONSTRAINT company_settings_pkey PRIMARY KEY (company_id),
    CONSTRAINT company_settings_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT company_settings_cut_trim_mm_check
        CHECK (cut_trim_mm >= 0 AND cut_trim_mm <= 100),
    CONSTRAINT company_settings_prepress_bleed_mm_check
        CHECK (prepress_bleed_mm >= 0 AND prepress_bleed_mm <= 20)
);

COMMENT ON TABLE indicolors.company_settings IS 'Parámetros generales por compañía (pantalla Configuración), agrupados por módulo del menú';
COMMENT ON COLUMN indicolors.company_settings.company_id IS 'Compañía dueña de la configuración';
COMMENT ON COLUMN indicolors.company_settings.cut_trim_mm IS 'Producción › Corte: refile por borde (mm) que la guillotina recorta al pliego antes de dividirlo. 0 = pliego completo';
COMMENT ON COLUMN indicolors.company_settings.prepress_bleed_mm IS 'Producción › Preprensa: milímetros que el diseño se extiende por fuera de cada lado de la pieza y se eliminan al refilar. Se precarga en los nuevos registros de planchas. 0 a 20 mm';
COMMENT ON COLUMN indicolors.company_settings.updated_at IS 'Fecha y hora de la última actualización';

GRANT ALL PRIVILEGES ON TABLE indicolors.company_settings TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.company_settings TO indicolors_app;

-- Una fila por compañía con los valores iniciales; las que ya tienen fila no se tocan.
INSERT INTO indicolors.company_settings (company_id)
SELECT c.company_id
FROM indicolors.companies c
ON CONFLICT (company_id) DO NOTHING;

-- Tabla cut_rates (catálogo Tarifas de corte, menú Papel).
-- El precio del corte depende de cuántos tamaños salen de un pliego; reemplaza
-- gradualmente el cut_value de los despieces asociados a cada papel.

CREATE TABLE IF NOT EXISTS indicolors.cut_rates (
    cut_rate_id              CHARACTER VARYING(64)   NOT NULL DEFAULT gen_random_uuid()::text,
    company_id               CHARACTER VARYING(64)   NOT NULL,
    name                     CHARACTER VARYING(150)  NOT NULL,
    min_sizes_per_sheet      INTEGER                 NOT NULL,
    max_sizes_per_sheet      INTEGER                 NOT NULL,
    cut_value                NUMERIC(12,2)           NOT NULL,
    paper_type_id            CHARACTER VARYING(64),
    package_unit             INTEGER,
    sheets_from              INTEGER,
    sheets_to                INTEGER,
    state                    BOOLEAN                 NOT NULL DEFAULT TRUE,
    creation_date            DATE                    NOT NULL DEFAULT CURRENT_DATE,
    updated_at               TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    CONSTRAINT cut_rates_pkey PRIMARY KEY (cut_rate_id),
    CONSTRAINT cut_rates_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT cut_rates_name_company_unique UNIQUE (company_id, name),
    CONSTRAINT cut_rates_min_sizes_check CHECK (min_sizes_per_sheet >= 1),
    CONSTRAINT cut_rates_range_check CHECK (max_sizes_per_sheet >= min_sizes_per_sheet),
    CONSTRAINT cut_rates_cut_value_check CHECK (cut_value > 0),
    CONSTRAINT cut_rates_tiers_check CHECK (
        (package_unit IS NULL OR package_unit > 0)
        AND (sheets_from IS NULL OR sheets_from >= 1)
        AND (sheets_to IS NULL OR sheets_to >= COALESCE(sheets_from, 1))
    )
);

CREATE INDEX IF NOT EXISTS idx_cut_rates_company_id ON indicolors.cut_rates (company_id);
CREATE INDEX IF NOT EXISTS idx_cut_rates_company_state ON indicolors.cut_rates (company_id, state);
CREATE INDEX IF NOT EXISTS idx_cut_rates_paper_type_id ON indicolors.cut_rates (paper_type_id);

COMMENT ON TABLE indicolors.cut_rates IS 'Tarifas de corte por rango de tamaños por pliego. Los rangos activos de una compañía no se cruzan (se valida en el API)';
COMMENT ON COLUMN indicolors.cut_rates.cut_rate_id IS 'Identificador único de la tarifa';
COMMENT ON COLUMN indicolors.cut_rates.company_id IS 'Compañía dueña de la tarifa';
COMMENT ON COLUMN indicolors.cut_rates.name IS 'Nombre de la tarifa (ej. Corte 3 a 4 tamaños)';
COMMENT ON COLUMN indicolors.cut_rates.min_sizes_per_sheet IS 'Tamaños por pliego: desde (inclusive)';
COMMENT ON COLUMN indicolors.cut_rates.max_sizes_per_sheet IS 'Tamaños por pliego: hasta (inclusive)';
COMMENT ON COLUMN indicolors.cut_rates.cut_value IS 'Valor corte por empaque (COP) del tramo; también es el cobro mínimo (1 empaque) del primer tramo';
COMMENT ON COLUMN indicolors.cut_rates.paper_type_id IS 'Tipo de papel (FK paper_types, se agrega en la migración de paper_types). NULL = Todos los tipos';
COMMENT ON COLUMN indicolors.cut_rates.package_unit IS 'Unidad de empaque (pliegos) a la que aplica la tarifa; viene de Precios papel (Empaque)';
COMMENT ON COLUMN indicolors.cut_rates.sheets_from IS 'Tramo: pliegos desde (inclusive). NULL = 1';
COMMENT ON COLUMN indicolors.cut_rates.sheets_to IS 'Tramo: pliegos hasta (inclusive). NULL = sin límite';
COMMENT ON COLUMN indicolors.cut_rates.state IS 'True=Activo, False=Inactivo';
COMMENT ON COLUMN indicolors.cut_rates.creation_date IS 'Fecha de registro de la tarifa';
COMMENT ON COLUMN indicolors.cut_rates.updated_at IS 'Fecha y hora de la última actualización';

GRANT ALL PRIVILEGES ON TABLE indicolors.cut_rates TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.cut_rates TO indicolors_app;

-- Tarifa de corte de cada fila de corte (production_order_paper_rows se crea en V31, antes que cut_rates).
ALTER TABLE indicolors.production_order_paper_rows
    ADD CONSTRAINT production_order_paper_rows_cut_rate_fk
        FOREIGN KEY (cut_rate_id) REFERENCES indicolors.cut_rates (cut_rate_id);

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

-- ============================================================================
-- V81: postpress_thousand_rates (Tarifas por millar de Terminados y Acabados)
-- ============================================================================
-- Tabla postpress_thousand_rates (Catálogos › Tarifas por millar de Terminados y Acabados).
-- Mismo funcionamiento que cut_rates: cada fila es un tramo de tamaños buenos [units_from, units_to]
-- con su valor por millar; los tramos de un grupo (rate_group_id) se cobran acumulados.

CREATE TABLE IF NOT EXISTS indicolors.postpress_thousand_rates (
    postpress_thousand_rate_id CHARACTER VARYING(64)       NOT NULL DEFAULT gen_random_uuid()::text,
    rate_group_id              CHARACTER VARYING(64)       NOT NULL,
    company_id                 CHARACTER VARYING(64)       NOT NULL,
    postpress_type             CHARACTER VARYING(20)       NOT NULL,
    catalog_item_id            CHARACTER VARYING(64),
    name                       CHARACTER VARYING(150)      NOT NULL,
    units_from                 INTEGER                     NOT NULL DEFAULT 1,
    units_to                   INTEGER,
    value_per_thousand         NUMERIC(12,2)               NOT NULL,
    preferred                  BOOLEAN                     NOT NULL DEFAULT FALSE,
    state                      BOOLEAN                     NOT NULL DEFAULT TRUE,
    creation_date              DATE                        NOT NULL DEFAULT CURRENT_DATE,
    updated_at                 TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    CONSTRAINT postpress_thousand_rates_pkey PRIMARY KEY (postpress_thousand_rate_id),
    CONSTRAINT postpress_thousand_rates_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT postpress_thousand_rates_type_check CHECK (postpress_type IN ('FINISHED_PRODUCT','FINISHING_PROCESS')),
    CONSTRAINT postpress_thousand_rates_units_check CHECK (
        units_from >= 1 AND (units_to IS NULL OR units_to >= units_from)
    ),
    CONSTRAINT postpress_thousand_rates_value_check CHECK (value_per_thousand > 0)
);

CREATE INDEX IF NOT EXISTS idx_postpress_thousand_rates_company_type ON indicolors.postpress_thousand_rates (company_id, postpress_type);
CREATE INDEX IF NOT EXISTS idx_postpress_thousand_rates_group ON indicolors.postpress_thousand_rates (rate_group_id);
CREATE INDEX IF NOT EXISTS idx_postpress_thousand_rates_catalog_item ON indicolors.postpress_thousand_rates (catalog_item_id);

COMMENT ON TABLE indicolors.postpress_thousand_rates IS 'Tarifas por millar de Terminados y Acabados por tramos de tamaños buenos. Varias tarifas activas por ítem (o genéricas) por tipo; una preferida por ítem (o por las genéricas); se valida en el API';
COMMENT ON COLUMN indicolors.postpress_thousand_rates.postpress_thousand_rate_id IS 'Identificador único del tramo';
COMMENT ON COLUMN indicolors.postpress_thousand_rates.rate_group_id IS 'Tarifa (grupo de tramos) a la que pertenece el tramo';
COMMENT ON COLUMN indicolors.postpress_thousand_rates.company_id IS 'Compañía dueña de la tarifa';
COMMENT ON COLUMN indicolors.postpress_thousand_rates.postpress_type IS 'FINISHED_PRODUCT (Terminados) o FINISHING_PROCESS (Acabados)';
COMMENT ON COLUMN indicolors.postpress_thousand_rates.catalog_item_id IS 'finished_products.finished_product_id o finishing_processes.finishing_process_id según postpress_type (FK lógica). NULL = genérica (todos)';
COMMENT ON COLUMN indicolors.postpress_thousand_rates.name IS 'Nombre de la tarifa (igual en todos sus tramos)';
COMMENT ON COLUMN indicolors.postpress_thousand_rates.units_from IS 'Tramo: tamaños buenos desde (inclusive)';
COMMENT ON COLUMN indicolors.postpress_thousand_rates.units_to IS 'Tramo: tamaños buenos hasta (inclusive). NULL = sin límite';
COMMENT ON COLUMN indicolors.postpress_thousand_rates.value_per_thousand IS 'Valor por millar (COP) del tramo; el del primer tramo también es el cobro mínimo (1 millar)';
COMMENT ON COLUMN indicolors.postpress_thousand_rates.preferred IS 'Tarifa preferida de su ítem (o de las genéricas) en su tipo; se usa por defecto en la OP. Una inactiva no puede ser preferida';
COMMENT ON COLUMN indicolors.postpress_thousand_rates.state IS 'True=Activo, False=Inactivo';
COMMENT ON COLUMN indicolors.postpress_thousand_rates.creation_date IS 'Fecha de registro del tramo';
COMMENT ON COLUMN indicolors.postpress_thousand_rates.updated_at IS 'Fecha y hora de la última actualización';

GRANT ALL PRIVILEGES ON TABLE indicolors.postpress_thousand_rates TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.postpress_thousand_rates TO indicolors_app;

-- Tarifa por millar de cada línea de Terminados/Acabados (production_order_postpress_lines se crea en V35).
ALTER TABLE indicolors.production_order_postpress_lines
    DROP CONSTRAINT IF EXISTS production_order_postpress_lines_thousand_rate_fk;
ALTER TABLE indicolors.production_order_postpress_lines
    ADD CONSTRAINT production_order_postpress_lines_thousand_rate_fk
        FOREIGN KEY (thousand_rate_id) REFERENCES indicolors.postpress_thousand_rates (postpress_thousand_rate_id);

-- ============================================================================
-- V82: printing_thousand_rates (Tarifas por millar de Impresión)
-- ============================================================================
-- Tabla printing_thousand_rates (menú principal › Tarifas por millar de Impresión).
-- Cada fila es un tramo de hojas impresas [units_from, units_to] con su valor por millar; los tramos de un
-- grupo (rate_group_id) se cobran acumulados (igual que postpress_thousand_rates y cut_rates).
-- Una tarifa activa por combinación tipo de tinta (ink_type) + volteo (flip_type); se valida en el API.

CREATE TABLE IF NOT EXISTS indicolors.printing_thousand_rates (
    printing_thousand_rate_id CHARACTER VARYING(64)       NOT NULL DEFAULT gen_random_uuid()::text,
    rate_group_id             CHARACTER VARYING(64)       NOT NULL,
    company_id                CHARACTER VARYING(64)       NOT NULL,
    ink_type                  CHARACTER VARYING(20)       NOT NULL,
    flip_type                 CHARACTER VARYING(20)       NOT NULL,
    name                      CHARACTER VARYING(150)      NOT NULL,
    units_from                INTEGER                     NOT NULL DEFAULT 1,
    units_to                  INTEGER,
    value_per_thousand        NUMERIC(12,2)               NOT NULL,
    preferred                 BOOLEAN                     NOT NULL DEFAULT FALSE,
    state                     BOOLEAN                     NOT NULL DEFAULT TRUE,
    creation_date             DATE                        NOT NULL DEFAULT CURRENT_DATE,
    updated_at                TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT now(),
    CONSTRAINT printing_thousand_rates_pkey PRIMARY KEY (printing_thousand_rate_id),
    CONSTRAINT printing_thousand_rates_company_fk
        FOREIGN KEY (company_id) REFERENCES indicolors.companies (company_id),
    CONSTRAINT printing_thousand_rates_ink_type_check CHECK (ink_type IN ('BASIC','PANTONE')),
    CONSTRAINT printing_thousand_rates_flip_type_check CHECK (flip_type IN ('NO_FLIP','GRIPPER_FLIP','SQUARE_FLIP')),
    CONSTRAINT printing_thousand_rates_units_check CHECK (
        units_from >= 1 AND (units_to IS NULL OR units_to >= units_from)
    ),
    CONSTRAINT printing_thousand_rates_value_check CHECK (value_per_thousand > 0)
);

CREATE INDEX IF NOT EXISTS idx_printing_thousand_rates_company ON indicolors.printing_thousand_rates (company_id, ink_type, flip_type);
CREATE INDEX IF NOT EXISTS idx_printing_thousand_rates_group ON indicolors.printing_thousand_rates (rate_group_id);

COMMENT ON TABLE indicolors.printing_thousand_rates IS 'Tarifas por millar de Impresión por tramos de hojas impresas. Una tarifa activa por tipo de tinta + volteo; se valida en el API';
COMMENT ON COLUMN indicolors.printing_thousand_rates.printing_thousand_rate_id IS 'Identificador único del tramo';
COMMENT ON COLUMN indicolors.printing_thousand_rates.rate_group_id IS 'Tarifa (grupo de tramos) a la que pertenece el tramo';
COMMENT ON COLUMN indicolors.printing_thousand_rates.company_id IS 'Compañía dueña de la tarifa';
COMMENT ON COLUMN indicolors.printing_thousand_rates.ink_type IS 'BASIC (Color básico) o PANTONE (la plancha lleva al menos una tinta Pantone)';
COMMENT ON COLUMN indicolors.printing_thousand_rates.flip_type IS 'NO_FLIP (sin volteo), GRIPPER_FLIP (volteo pinza) o SQUARE_FLIP (volteo escuadra)';
COMMENT ON COLUMN indicolors.printing_thousand_rates.name IS 'Nombre de la tarifa (igual en todos sus tramos)';
COMMENT ON COLUMN indicolors.printing_thousand_rates.units_from IS 'Tramo: hojas impresas desde (inclusive)';
COMMENT ON COLUMN indicolors.printing_thousand_rates.units_to IS 'Tramo: hojas impresas hasta (inclusive). NULL = sin límite';
COMMENT ON COLUMN indicolors.printing_thousand_rates.value_per_thousand IS 'Valor por millar (COP) del tramo; el del primer tramo también es el cobro mínimo (1 millar)';
COMMENT ON COLUMN indicolors.printing_thousand_rates.preferred IS 'Tarifa preferida de su tipo de tinta (todos sus volteos); una inactiva no puede ser preferida';
COMMENT ON COLUMN indicolors.printing_thousand_rates.state IS 'True=Activo, False=Inactivo';
COMMENT ON COLUMN indicolors.printing_thousand_rates.creation_date IS 'Fecha de registro del tramo';
COMMENT ON COLUMN indicolors.printing_thousand_rates.updated_at IS 'Fecha y hora de la última actualización';

GRANT ALL PRIVILEGES ON TABLE indicolors.printing_thousand_rates TO indicolors_owner;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE indicolors.printing_thousand_rates TO indicolors_app;

-- FKs tardías: production_order_print_entries (V33) ya tiene las columnas; aquí solo se enlazan.
ALTER TABLE indicolors.production_order_print_entries
    DROP CONSTRAINT IF EXISTS production_order_print_entries_printing_rate_fk;
ALTER TABLE indicolors.production_order_print_entries
    ADD CONSTRAINT production_order_print_entries_printing_rate_fk
        FOREIGN KEY (printing_thousand_rate_id) REFERENCES indicolors.printing_thousand_rates (printing_thousand_rate_id);
ALTER TABLE indicolors.production_order_print_entries
    DROP CONSTRAINT IF EXISTS production_order_print_entries_pantone_printing_rate_fk;
ALTER TABLE indicolors.production_order_print_entries
    ADD CONSTRAINT production_order_print_entries_pantone_printing_rate_fk
        FOREIGN KEY (pantone_printing_thousand_rate_id) REFERENCES indicolors.printing_thousand_rates (printing_thousand_rate_id);

-- Refuerzo final (incluye tablas CPC creadas después del GRANT de la sección 50.7).
GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA indicolors TO indicolors_app;
GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA indicolors TO indicolors_app;

-- ============================================================================
-- FIN DEL SCRIPT
-- Alineado con Flyway V1–V82 (un archivo por tabla; todas las columnas en el CREATE TABLE, sin ADD COLUMN).
-- ============================================================================
