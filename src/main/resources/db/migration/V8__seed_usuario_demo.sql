-- ===================================================================
-- V8__seed_usuario_demo.sql
-- SEMILLA DE CLIENTE, CUENTA Y USUARIO PARA PRUEBAS LOCALES (WEB & MOBILE)
-- ===================================================================

-- 1. Insertar Cliente Demo si no existe
INSERT INTO clientes (
    curp, rfc, correo, nombre, apellido_paterno, apellido_materno,
    telefono_movil, fecha_nacimiento, estado_civil, sexo, nacionalidad,
    ingreso_mensual, ocupacion, empresa, activo
) VALUES (
    'PERJ800101HDFRNN01',
    'PERJ8001011A0',
    'demo@ecommerce.com',
    'Juan',
    'Perez',
    'Lopez',
    '5512345678',
    '1980-01-01',
    'SOLTERO',
    'M',
    'MEX',
    25000.00,
    'Desarrollador',
    'Ecommerce S.A.',
    TRUE
) ON CONFLICT (correo) DO NOTHING;

-- 2. Insertar Cuenta Bancaria con $5,000.00 de Saldo para compras
INSERT INTO cuentas (
    cliente_id, numero_cuenta, saldo, estatus, activa
) VALUES (
    (SELECT id FROM clientes WHERE correo = 'demo@ecommerce.com'),
    '9080123456789012',
    5000.00,
    'ACTIVA',
    TRUE
) ON CONFLICT (numero_cuenta) DO NOTHING;

-- 3. Insertar Usuario Demo
-- Correo: demo@ecommerce.com
-- Contraseña: Password123!
-- PIN Transaccional: 1234
INSERT INTO usuarios (
    cliente_id, correo, password_hash, rol, pin_hash, activo
) VALUES (
    (SELECT id FROM clientes WHERE correo = 'demo@ecommerce.com'),
    'demo@ecommerce.com',
    '$2a$12$RjNdf744GvU7t1d9oQvFYe2gB799sXv8l4h0wFp2xGg0b0r0z5a6.',
    'ROLE_CLIENTE',
    '$2a$10$P2Xk1f0w4jD8H6Qk8kQ2re8g6W8mZ8J3k7Y2Q9d3K4e8jQk7F8Q4W',
    TRUE
) ON CONFLICT (correo) DO NOTHING;
