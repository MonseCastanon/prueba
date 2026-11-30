-- ===================================================================
-- V7__autenticacion_dos_factores.sql
-- CODIGOS OTP (SEGUNDO FACTOR) - SOLO SE ALMACENA EL HASH
-- ===================================================================

CREATE TABLE IF NOT EXISTS codigos_otp (
    id                UUID         PRIMARY KEY,
    usuario_id        BIGINT       NOT NULL,
    codigo_hash       VARCHAR(64)  NOT NULL,
    intentos_fallidos INT          NOT NULL DEFAULT 0,
    utilizado         BOOLEAN      NOT NULL DEFAULT FALSE,
    fecha_expiracion  TIMESTAMPTZ  NOT NULL,
    fecha_creacion    TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_codigos_otp_usuario FOREIGN KEY (usuario_id)
        REFERENCES usuarios(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_codigos_otp_usuario_fecha
    ON codigos_otp (usuario_id, fecha_creacion DESC);
