-- CarKeeper: начальная схема PostgreSQL 16 (представление 004-information SDD, ограничение C-2)
-- Статус позиции плана не хранится – вычисляется maintenance-core (ADR-0005);
-- last_status нужен только ежедневной проверке, чтобы обнаружить переход.

CREATE TABLE app_user (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    email           VARCHAR(254) NOT NULL UNIQUE,
    password_hash   VARCHAR(100) NOT NULL,
    role            VARCHAR(10)  NOT NULL CHECK (role IN ('USER', 'ADMIN')),
    soon_km         INTEGER      NOT NULL DEFAULT 1000 CHECK (soon_km BETWEEN 100 AND 5000),
    soon_days       INTEGER      NOT NULL DEFAULT 30 CHECK (soon_days BETWEEN 7 AND 90),
    mail_enabled    BOOLEAN      NOT NULL DEFAULT TRUE,
    time_zone       VARCHAR(40)  NOT NULL DEFAULT 'Europe/Minsk',
    consent_at      TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE car (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    owner_id        BIGINT       NOT NULL REFERENCES app_user (id) ON DELETE CASCADE,
    make            VARCHAR(60)  NOT NULL,
    model           VARCHAR(60)  NOT NULL,
    model_year      INTEGER      NOT NULL,
    engine          VARCHAR(10)  NOT NULL CHECK (engine IN ('PETROL', 'DIESEL', 'HYBRID', 'ELECTRIC')),
    vin             CHAR(17),
    plate           VARCHAR(15),
    annual_mileage  INTEGER      NOT NULL DEFAULT 15000 CHECK (annual_mileage > 0),
    added_on        DATE         NOT NULL,
    mileage_at_add  INTEGER      NOT NULL CHECK (mileage_at_add >= 0),
    archived        BOOLEAN      NOT NULL DEFAULT FALSE
);
CREATE INDEX car_owner_idx ON car (owner_id);

CREATE TABLE mileage_reading (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    car_id          BIGINT       NOT NULL REFERENCES car (id) ON DELETE CASCADE,
    reading_date    DATE         NOT NULL,
    mileage         INTEGER      NOT NULL CHECK (mileage >= 0)
);
CREATE INDEX mileage_reading_car_idx ON mileage_reading (car_id, reading_date);

CREATE TABLE regulation_item (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    engine          VARCHAR(10)  NOT NULL,
    work            VARCHAR(100) NOT NULL,
    category        VARCHAR(10)  NOT NULL,
    interval_km     INTEGER CHECK (interval_km > 0),
    interval_months INTEGER CHECK (interval_months > 0),
    CONSTRAINT regulation_item_interval_chk CHECK (interval_km IS NOT NULL OR interval_months IS NOT NULL)
);

CREATE TABLE plan_item (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    car_id          BIGINT       NOT NULL REFERENCES car (id) ON DELETE CASCADE,
    work            VARCHAR(100) NOT NULL,
    category        VARCHAR(10)  NOT NULL,
    interval_km     INTEGER CHECK (interval_km > 0),
    interval_months INTEGER CHECK (interval_months > 0),
    last_date       DATE,
    last_mileage    INTEGER,
    disabled        BOOLEAN      NOT NULL DEFAULT FALSE,
    cycle_no        INTEGER      NOT NULL DEFAULT 1,
    last_status     VARCHAR(10)  NOT NULL DEFAULT 'OK' CHECK (last_status IN ('OK', 'SOON', 'OVERDUE')),
    CONSTRAINT plan_item_interval_chk CHECK (interval_km IS NOT NULL OR interval_months IS NOT NULL)
);
CREATE INDEX plan_item_car_idx ON plan_item (car_id);

CREATE TABLE service_record (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    car_id          BIGINT        NOT NULL REFERENCES car (id) ON DELETE CASCADE,
    record_date     DATE          NOT NULL,
    mileage         INTEGER       NOT NULL CHECK (mileage >= 0),
    place           VARCHAR(120)  NOT NULL,
    works           VARCHAR(2000) NOT NULL,
    labor_cost      NUMERIC(12, 2) NOT NULL CHECK (labor_cost >= 0),
    total           NUMERIC(12, 2) NOT NULL,
    comment         VARCHAR(2000)
);
CREATE INDEX service_record_car_idx ON service_record (car_id, record_date);

CREATE TABLE record_part (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    record_id       BIGINT        NOT NULL REFERENCES service_record (id) ON DELETE CASCADE,
    name            VARCHAR(120)  NOT NULL,
    maker           VARCHAR(60),
    article         VARCHAR(60),
    quantity        NUMERIC(10, 3) NOT NULL CHECK (quantity > 0),
    price           NUMERIC(12, 2) NOT NULL CHECK (price >= 0)
);

CREATE TABLE attachment (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    record_id       BIGINT       NOT NULL REFERENCES service_record (id) ON DELETE CASCADE,
    stored_name     VARCHAR(64)  NOT NULL UNIQUE,
    content_type    VARCHAR(40)  NOT NULL CHECK (content_type IN ('image/jpeg', 'image/png', 'application/pdf')),
    size_bytes      INTEGER      NOT NULL CHECK (size_bytes <= 10485760)
);

-- ADR-0003: событие перехода уникально по (позиция, цикл, статус) – повтор проверки его отбрасывает
CREATE TABLE notification (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id         BIGINT       NOT NULL REFERENCES app_user (id) ON DELETE CASCADE,
    plan_item_id    BIGINT       REFERENCES plan_item (id) ON DELETE CASCADE,
    cycle_no        INTEGER      NOT NULL,
    status          VARCHAR(10)  NOT NULL CHECK (status IN ('SOON', 'OVERDUE')),
    message         VARCHAR(300) NOT NULL,
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL,
    is_read         BOOLEAN      NOT NULL DEFAULT FALSE,
    CONSTRAINT notification_once_uk UNIQUE (plan_item_id, cycle_no, status)
);

CREATE TABLE mail_job (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id         BIGINT       NOT NULL REFERENCES app_user (id) ON DELETE CASCADE,
    body            VARCHAR(4000) NOT NULL,
    state           VARCHAR(10)  NOT NULL DEFAULT 'PENDING' CHECK (state IN ('PENDING', 'SENT', 'FAILED')),
    attempts        INTEGER      NOT NULL DEFAULT 0 CHECK (attempts BETWEEN 0 AND 4),
    next_attempt_at TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE INDEX mail_job_due_idx ON mail_job (state, next_attempt_at);

CREATE TABLE tyre_set (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    car_id          BIGINT       NOT NULL REFERENCES car (id) ON DELETE CASCADE,
    season          VARCHAR(10)  NOT NULL CHECK (season IN ('SUMMER', 'WINTER', 'ALL')),
    mileage         INTEGER      NOT NULL DEFAULT 0,
    installed       BOOLEAN      NOT NULL DEFAULT FALSE
);

CREATE TABLE car_document (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    car_id          BIGINT       NOT NULL REFERENCES car (id) ON DELETE CASCADE,
    kind            VARCHAR(40)  NOT NULL,
    expires_on      DATE         NOT NULL
);
