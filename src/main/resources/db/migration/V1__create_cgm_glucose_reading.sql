CREATE TABLE cgm_glucose_reading (
    id           BIGINT GENERATED ALWAYS AS IDENTITY,
    reading_ts   TIMESTAMPTZ  NOT NULL,
    value_mg_dl  INTEGER      NOT NULL,
    trend        VARCHAR(32)  NOT NULL,
    source       VARCHAR(32)  NOT NULL,
    created_ts   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT pk_cgm_glucose_reading PRIMARY KEY (id),
    CONSTRAINT uk_cgm_glucose_reading__ts_source UNIQUE (reading_ts, source)
);

CREATE INDEX idx_cgm_glucose_reading__ts ON cgm_glucose_reading (reading_ts DESC);
