-- ===================================================================
-- V9__actualizar_password_demo.sql
-- ACTUALIZACIÓN DE HASH BCrypt PARA EL USUARIO DEMO
-- ===================================================================

UPDATE usuarios
SET password_hash = '$2a$12$RjNdf744GvU7t1d9oQvFYe2gB799sXv8l4h0wFp2xGg0b0r0z5a6.'
WHERE correo = 'demo@ecommerce.com';
