-- ===================================================================
-- V6__sesiones_activas.sql
-- CONTROL CENTRALIZADO DE SESION UNICA ACTIVA POR USUARIO
-- ===================================================================

CREATE TABLE IF NOT EXISTS sesiones_activas (
    id                     UUID         PRIMARY KEY,
    usuario_id             BIGINT       NOT NULL,
    token_hash             VARCHAR(64)  NOT NULL,
    plataforma             VARCHAR(10)  NOT NULL,
    dispositivo_info       VARCHAR(255),
    ip_origen              VARCHAR(45),
    activa                 BOOLEAN      NOT NULL DEFAULT TRUE,
    fecha_creacion         TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    fecha_ultima_actividad TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_sesiones_usuario FOREIGN KEY (usuario_id)
        REFERENCES usuarios(id) ON DELETE CASCADE,
    CONSTRAINT ck_sesiones_plataforma CHECK (plataforma IN ('WEB', 'MOBILE'))
);

-- Garantiza a nivel de base de datos una unica sesion activa por usuario
CREATE UNIQUE INDEX IF NOT EXISTS uq_sesiones_usuario_activa
    ON sesiones_activas (usuario_id) WHERE activa = TRUE;

CREATE UNIQUE INDEX IF NOT EXISTS uq_sesiones_token_hash
    ON sesiones_activas (token_hash);
