# Escenario Práctico de Evaluación — Guía de ensayo (FASE 9)

> Este documento es el guion de la demostración presencial y la **matriz de trazabilidad** que indica,
> para cada uno de los 20 pasos, qué prueba automatizada respalda el comportamiento. Las pruebas
> automatizadas usan servicios simulados: **la demostración con dispositivos reales, SMTP real y Gesto Pago real
> debe ensayarse manualmente** con la lista de verificación de la sección 3.

## 1. Preparación del entorno

| Requisito | Comando / verificación |
| :-- | :-- |
| Verificar entorno (herramientas, `.env`, puertos, health) | `powershell -File scripts/preflight-escenario.ps1` |
| Infraestructura (PostgreSQL, MongoDB, SonarQube) | `docker compose up -d` |
| Backend (puerto 8080) | `./gradlew bootRun` |
| Web (puerto 5173) | `npm run dev --prefix web` |
| Móvil (emulador Android) | `flutter run --dart-define=API_BASE_URL=http://10.0.2.2:8080` (en `mobile/`) |
| Auditoría completa (pruebas + cobertura >= 80 %) | `powershell -File scripts/auditoria-completa.ps1` (añadir `-ConSonar` con `SONAR_TOKEN`) |

Variables obligatorias en `.env` (solo nombres; nunca versionar valores): `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`,
`MONGO_URI`, `JWT_SECRET`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `GESTOPAGO_*`. Usuario de demostración: `DEMO_USER_EMAIL`.

## 2. Matriz de trazabilidad (20 pasos)

| # | Paso del escenario | Evidencia automatizada |
| :-: | :-- | :-- |
| 1-3 | Login móvil + 2FA por correo | `IntegracionE2ETest.flujoCompleto`, `ui_flow_widget_test.dart`, `DosFactoresServiceTest` |
| 4-5 | Catálogo (categorías, precios) y detalle | `ui_flow_widget_test.dart`, `catalogPurchaseHistory.test.tsx`, `CatalogBloc` |
| 6-7 | Compra con PIN y comprobante real de Gesto Pago | `ui_flow_widget_test.dart`, `PagoServicioServiceImplTest`, `IntegracionE2ETest.flujoCompleto` |
| 8 | Historial móvil solo EXITOSA | `HistorialServiceTest`, `IntegracionE2ETest.flujoCompleto`, `HistoryBloc` |
| 9-11 | Sesión móvil abierta; login Web → HTTP 409 + modal | `IntegracionE2ETest.sesionUnicaYRevocacion`, `authFlow.test.tsx` (modal 409) |
| 12-13 | "Cerrar sesión en otro dispositivo" + 2FA Web | `IntegracionE2ETest.sesionUnicaYRevocacion`, `AuthServiceTest.forzarCierre` |
| 14 | Móvil recibe 401 `SESION_REVOCADA_O_EXPIRADA` y vuelve a login | `IntegracionE2ETest.sesionUnicaYRevocacion`, `core_layers_test.dart` (AuthInterceptor), `endToEndErrors.test.tsx` (sesión revocada) |
| 15 | Doble clic en comprar → un solo cobro | `catalogPurchaseHistory.test.tsx` (una única petición), `PurchaseBloc` (candado en vuelo) |
| 16 | Corte de red → error amigable sin colapsar | `endToEndErrors.test.tsx`, `error_handling_integration_test.dart`, `testPagarSocketTimeoutNoReintenta` |
| 17 | `/historial` sin sesión → `/login` | `authFlow.test.tsx` (AuthGuard) |
| 18 | Token expirado gestionado de forma segura | `JwtTokenProviderTest`, `SesionServiceTest` (expiración), `JwtAuthenticationFilterTest` |
| 19 | Sin contraseñas/tokens/PIN en logs | `IntegracionE2ETest.sinDatosSensiblesEnLogs`, `endToEndErrors.test.tsx` (consola), `logger_util_test.dart` |
| 20 | Consistencia Web vs Móvil | Ambos consumen `GET /api/v1/historial/compras` y `/api/v1/productos/catalogo` (verificación manual) |

## 3. Lista de verificación manual previa a la demostración

- [ ] `preflight-escenario.ps1` sin pendientes.
- [ ] Llega el correo OTP real (SMTP) y expira a los 3 minutos; el reenvío respeta 60 s.
- [ ] El catálogo muestra productos reales sincronizados desde Gesto Pago (MongoDB).
- [ ] La compra real devuelve folio de autorización y aparece en el historial de Web **y** Móvil con los mismos montos y fechas.
- [ ] Con DevTools → Network: el doble clic en "Confirmar y Pagar" genera **una** petición `POST /pagos-servicios`.
- [ ] Desconectar la red durante una compra: la app muestra "Verificando resultado" y consulta el estatus sin duplicar el cobro.
- [ ] Consola del navegador y `flutter logs` sin contraseñas, tokens ni PIN.
- [ ] Paneles de SonarQube (`http://localhost:9000`): `core-project`, `ecommerce-web`, `ecommerce-mobile` en **PASSED**.

## 4. Resolución rápida de incidentes durante la demo

| Síntoma | Causa probable | Acción |
| :-- | :-- | :-- |
| Login responde 409 inesperado | Sesión previa activa | Usar "Cerrar sesión en otro dispositivo" o `POST /auth/logout` |
| No llega el OTP | Credenciales SMTP o cuota | Revisar `MAIL_*`; el backend responde 502 si SMTP falla |
| Emulador no alcanza el backend | `localhost` apunta al emulador | Usar `10.0.2.2` (`--dart-define=API_BASE_URL=...`) |
| Compra queda `PENDIENTE` | Timeout hacia Gesto Pago | No reintentar; usar "Consultar estatus" (la conciliación la resuelve) |
