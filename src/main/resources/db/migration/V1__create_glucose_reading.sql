CREATE TABLE glucose_reading (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    reading_time TIMESTAMPTZ  NOT NULL,
    value_mg_dl  INTEGER      NOT NULL,
    trend        VARCHAR(32)  NOT NULL,
    source       VARCHAR(32)  NOT NULL,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uq_glucose_reading_time_source UNIQUE (reading_time, source)
);

CREATE INDEX idx_glucose_reading_time ON glucose_reading (reading_time DESC);
