# GUÍA MAESTRA DE CLEAN CODE, ARQUITECTURA Y CORRECCIONES POR FASES

> **Propósito del Documento:**  
> Este archivo es la **fuente única de verdad técnica** para la corrección, refactorización e implementación del ecosistema (Backend Spring Boot, Web React+TS y Móvil Flutter).  
> Su objetivo es prevenir alucinaciones de la IA, evitar la pérdida de contexto entre iteraciones, erradicar código redundante o espagueti, y garantizar el cumplimiento estricto de las reglas de **Clean Code**, **Clean Architecture** y los Quality Gates de **SonarQube**.

---

## 0. Reglas de Oro para Desarrolladores y Asistentes IA (Anti-Alucinación)

1. **No inventar rutas ni frameworks alternativos:** Se utiliza estrictamente la pila tecnológica aprobada:
   - Backend: **Spring Boot 3.3.6 (Java 17)** con Spring Data JPA y PostgreSQL.
   - Móvil: **Flutter (Dart 3.x)** con `flutter_bloc`, `dio`, `get_it` y `flutter_secure_storage`.
   - Web: **React 18+ (TypeScript)** con Vite, Axios y CSS modular/moderno.
   - Calidad: **SonarQube / SonarScanner** local (`http://localhost:9000`).
2. **Respetar la base de código existente:** El backend ya reside en este repositorio. No se debe renombrar el paquete base `com.proyecto.servicios` ni cambiar el nombre del paquete histórico `repositorys/sf` (se documenta como deuda técnica asumida).
3. **Respetar la Ley de Inversión de Dependencias (DIP):**
   - En Flutter: La capa `domain` es sagrada y pura (no importa Flutter, ni Dio, ni librerías de UI o persistencia).
   - En React: Los componentes de UI nunca consumen Axios directamente; pasan a través de `hooks/` y `services/`.
   - En Backend: Los controladores nunca contienen lógica de negocio ni acceden directamente a entidades o repositorios sin pasar por la capa de servicio.
4. **Cero tolerancia a credenciales o datos sensibles:** Ningún log (`logger`, `print`, `console.log`) debe imprimir tokens JWT, contraseñas, códigos OTP o números de PIN.
5. **Calidad SonarQube obligatoria en cada fase:**
   - 0 Bugs.
   - 0 Vulnerabilidades de seguridad (OWASP Top 10).
   - 0 Security Hotspots sin justificar.
   - Duplicación de código menor al 3.0%.
   - Cobertura de pruebas unitarias >= 80.0% en código de negocio.

---

## 1. Correcciones de Estructura de Carpetas Auditadas

A continuación se establecen las estructuras oficiales y definitivas que corrigen las inconsistencias detectadas en la Sección 2 de `IMPLEMETACION.md`.

### 1.1. Disposición de la Raíz del Repositorio (Workspace)

Para no romper el build actual de Gradle, Docker ni la integración existente con SonarQube (`core-project`), el ecosistema se organizará de la siguiente manera:

```text
/ (Raíz del Repositorio)
├── src/                                  # Backend Spring Boot existente
├── build.gradle                          # Build Gradle del Backend
├── gradlew / gradlew.bat
├── docker-compose.yml                    # Infraestructura (PostgreSQL, Mongo, SonarQube)
├── mobile/                               # Proyecto Flutter independiente (Clean Architecture)
│   ├── pubspec.yaml
│   ├── sonar-project.properties
│   └── lib/
├── web/                                  # Proyecto Web React + Vite independiente
│   ├── package.json
│   ├── sonar-project.properties
│   └── src/
├── IMPLEMETACION.md                      # Plan maestro de requerimientos
└── CLEANCODE.md                          # Este documento de reglas y fases
```

---

### 1.2. Estructura Oficial: Móvil (Flutter - Clean Architecture Modular)

**Correcciones aplicadas vs. propuesta preliminar:**
- Se agrega `core/di/injection_container.dart` (gestor centralizado de dependencias con `get_it`).
- Se agrega `core/routes/app_routes.dart` (enrutamiento desacoplado de `app.dart`).
- Se mueve `session_conflict_dialog.dart` de `pages/` a `widgets/` en `features/auth/presentation/` (un diálogo es un widget, no una pantalla).

```text
mobile/
├── test/
│   ├── core/
│   └── features/
│       ├── auth/
│       ├── catalog/
│       ├── purchase/
│       └── history/
├── sonar-project.properties
├── pubspec.yaml
└── lib/
    ├── main.dart
    ├── app.dart
    ├── core/
    │   ├── constants/
    │   │   ├── api_constants.dart
    │   │   └── app_colors.dart
    │   ├── di/
    │   │   └── injection_container.dart   # [CORRECCIÓN] Service Locator (get_it)
    │   ├── error/
    │   │   ├── exceptions.dart
    │   │   └── failures.dart
    │   ├── network/
    │   │   ├── api_client.dart            # Dio con Timeouts
    │   │   ├── auth_interceptor.dart      # Bearer Token + Manejo 401
    │   │   └── error_interceptor.dart     # Mapeo HTTP -> Failures
    │   ├── routes/
    │   │   └── app_routes.dart            # [CORRECCIÓN] Rutas nombradas/GoRouter
    │   ├── security/
    │   │   └── secure_storage_service.dart# Wrapper flutter_secure_storage
    │   ├── theme/
    │   │   └── app_theme.dart
    │   ├── utils/
    │   │   └── logger_util.dart           # Logger enmascarador seguro
    │   └── validators/
    │       └── form_validators.dart
    │
    └── features/
        ├── auth/
        │   ├── data/
        │   │   ├── datasources/
        │   │   │   ├── auth_remote_data_source.dart
        │   │   │   └── auth_local_data_source.dart
        │   │   ├── models/
        │   │   │   ├── login_request_model.dart
        │   │   │   ├── login_response_model.dart
        │   │   │   └── otp_validation_model.dart
        │   │   └── repositories/
        │   │       └── auth_repository_impl.dart
        │   ├── domain/
        │   │   ├── entities/
        │   │   │   ├── user_session.dart
        │   │   │   └── auth_status.dart
        │   │   ├── repositories/
        │   │   │   └── auth_repository.dart
        │   │   └── usecases/
        │   │       ├── login_usecase.dart
        │   │       ├── verify_otp_usecase.dart
        │   │       ├── terminate_other_sessions_usecase.dart
        │   │       └── logout_usecase.dart
        │   └── presentation/
        │       ├── bloc/
        │       │   ├── auth_bloc.dart
        │       │   ├── auth_event.dart
        │       │   └── auth_state.dart
        │       ├── pages/
        │       │   ├── login_page.dart
        │       │   └── otp_verification_page.dart
        │       └── widgets/
        │           └── session_conflict_dialog.dart # [CORRECCIÓN] Movido aquí
        │
        ├── catalog/
        │   ├── data/
        │   │   ├── datasources/
        │   │   │   └── catalog_remote_data_source.dart
        │   │   ├── models/
        │   │   │   └── product_model.dart
        │   │   └── repositories/
        │   │       └── catalog_repository_impl.dart
        │   ├── domain/
        │   │   ├── entities/
        │   │   │   └── product.dart
        │   │   ├── repositories/
        │   │   │   └── catalog_repository.dart
        │   │   └── usecases/
        │   │       ├── get_catalog_usecase.dart
        │   │       └── filter_products_usecase.dart
        │   └── presentation/
        │       ├── bloc/
        │       │   ├── catalog_bloc.dart
        │       │   ├── catalog_event.dart
        │       │   └── catalog_state.dart
        │       ├── pages/
        │       │   ├── catalog_page.dart
        │       │   └── product_detail_page.dart
        │       └── widgets/
        │           ├── product_card.dart
        │           ├── category_filter_bar.dart
        │           └── search_text_field.dart
        │
        ├── purchase/
        │   ├── data/
        │   │   ├── datasources/
        │   │   │   └── purchase_remote_data_source.dart
        │   │   ├── models/
        │   │   │   ├── purchase_request_model.dart
        │   │   │   └── purchase_response_model.dart
        │   │   └── repositories/
        │   │       └── purchase_repository_impl.dart
        │   ├── domain/
        │   │   ├── entities/
        │   │   │   └── transaction_result.dart
        │   │   ├── repositories/
        │   │   │   └── purchase_repository.dart
        │   │   └── usecases/
        │   │       ├── execute_purchase_usecase.dart
        │   │       └── verify_transaction_status_usecase.dart
        │   └── presentation/
        │       ├── bloc/
        │       │   ├── purchase_bloc.dart
        │       │   ├── purchase_event.dart
        │       │   └── purchase_state.dart
        │       ├── pages/
        │       │   ├── checkout_page.dart
        │       │   └── transaction_result_page.dart
        │       └── widgets/
        │           ├── pin_input_widget.dart
        │           └── anti_double_click_button.dart
        │
        └── history/
            ├── data/
            │   ├── datasources/
            │   │   └── history_remote_data_source.dart
            │   ├── models/
            │   │   └── history_item_model.dart
            │   └── repositories/
            │       └── history_repository_impl.dart
            ├── domain/
            │   ├── entities/
            │   │   └── purchase_record.dart
            │   ├── repositories/
            │   │   └── history_repository.dart
            │   └── usecases/
            │       └── get_successful_history_usecase.dart
            └── presentation/
                ├── bloc/
                │   ├── history_bloc.dart
                │   ├── history_event.dart
                │   └── history_state.dart
                ├── pages/
                │   └── history_page.dart
                └── widgets/
                    └── history_item_card.dart
```

---

### 1.3. Estructura Oficial: Web (React + TypeScript - Feature-Driven)

**Correcciones aplicadas vs. propuesta preliminar:**
- Se agrega `core/router/AppRouter.tsx` para evitar sobrecargar `App.tsx` con rutas y guards.
- Se agrega `features/auth/pages/LoginPage.tsx` (simetría con las otras tres features que sí cuentan con carpeta `pages/`).

```text
web/
├── public/
├── tests/
├── sonar-project.properties
├── package.json
├── vite.config.ts
└── src/
    ├── main.tsx
    ├── App.tsx
    ├── core/
    │   ├── api/
    │   │   ├── axiosClient.ts         # Axios con BaseURL y Timeouts
    │   │   ├── authInterceptor.ts     # Bearer Token y manejo 401
    │   │   └── errorClassifier.ts     # Clasificador de errores HTTP
    │   ├── config/
    │   │   └── environment.ts         # Variables de entorno tipadas
    │   ├── guards/
    │   │   └── AuthGuard.tsx          # Wrapper de rutas privadas
    │   ├── router/
    │   │   └── AppRouter.tsx          # [CORRECCIÓN] Enrutador React Router desacoplado
    │   ├── security/
    │   │   └── sessionStore.ts        # Almacenamiento seguro en memoria/session
    │   └── types/
    │       └── apiResponse.ts
    │
    ├── features/
    │   ├── auth/
    │   │   ├── components/
    │   │   │   ├── LoginForm.tsx
    │   │   │   ├── OtpModal.tsx
    │   │   │   └── SessionConflictModal.tsx
    │   │   ├── context/
    │   │   │   └── AuthContext.tsx
    │   │   ├── hooks/
    │   │   │   └── useAuth.ts
    │   │   ├── pages/
    │   │   │   └── LoginPage.tsx      # [CORRECCIÓN] Página contenedora de Auth
    │   │   ├── services/
    │   │   │   └── authService.ts
    │   │   └── types/
    │   │       └── authTypes.ts
    │   │
    │   ├── catalog/
    │   │   ├── components/
    │   │   │   ├── ProductGrid.tsx
    │   │   │   ├── ProductCard.tsx
    │   │   │   └── FilterCategory.tsx
    │   │   ├── hooks/
    │   │   │   └── useCatalog.ts
    │   │   ├── pages/
    │   │   │   ├── CatalogPage.tsx
    │   │   │   └── ProductDetailPage.tsx
    │   │   └── services/
    │   │       └── catalogService.ts
    │   │
    │   ├── purchase/
    │   │   ├── components/
    │   │   │   ├── CheckoutSummary.tsx
    │   │   │   ├── PinModal.tsx
    │   │   │   └── ResultStatusBadge.tsx
    │   │   ├── hooks/
    │   │   │   └── usePurchase.ts
    │   │   ├── pages/
    │   │   │   └── CheckoutPage.tsx
    │   │   └── services/
    │   │       └── purchaseService.ts
    │   │
    │   └── history/
    │       ├── components/
    │       │   ├── HistoryTable.tsx
    │       │   └── HistoryItemDetail.tsx
    │       ├── hooks/
    │       │   └── useHistory.ts
    │       ├── pages/
    │       │   └── HistoryPage.tsx
    │       └── services/
    │           └── historyService.ts
    │
    └── shared/
        ├── components/
        │   ├── Header.tsx
        │   ├── Footer.tsx
        │   ├── LoadingSpinner.tsx
        │   └── ErrorAlert.tsx
        └── layouts/
            └── MainLayout.tsx
```

---

### 1.4. Estructura Oficial: Backend (Spring Boot 3.3.6 - Capas Pragmáticas)

**Correcciones aplicadas vs. propuesta preliminar:**
- Se formaliza e incluye el paquete `model/` (con subpaquetes `request/` y `response/`) que ya existe en el código pero se omitió en el diagrama preliminar.
- Se formaliza e incluye el paquete `exception/` con `GlobalExceptionHandler` y excepciones de dominio.
- Se documenta `repositorys/sf` como paquete existente por compatibilidad.

```text
src/main/java/com/proyecto/servicios/
├── client/                               # Feign Clients de Gesto Pago (Existente)
│   ├── GestoPagoAuthClient.java
│   ├── GestoPagoCatProductClient.java
│   └── GestoPagoSendTxClient.java
├── config/
│   └── security/
│       ├── AuthenticatedUser.java        # Modificar (claims de sesión y rol)
│       ├── JwtAuthenticationFilter.java  # Modificar (validar contra sesiones_activas)
│       ├── JwtTokenProvider.java          # Modificar (claim sid / sessionId)
│       └── SecurityConfig.java           # Modificar (abrir rutas 2FA públicas)
├── controller/
│   ├── AuthController.java               # Modificar (2FA + forzar cierre de sesión)
│   ├── CatProductoController.java        # Existente
│   ├── PagoServicioController.java       # Existente
│   └── HistorialController.java          # AGREGAR (GET /api/v1/historial/compras)
├── entity/sf/
│   ├── Transaccion.java                  # Existente
│   ├── Usuario.java                      # Existente
│   ├── SesionActiva.java                 # AGREGAR (Entidad control sesión única)
│   └── CodigoOtp.java                    # AGREGAR (Entidad 2FA)
├── exception/                            # [CORRECCIÓN] Paquete de excepciones
│   ├── GlobalExceptionHandler.java       # Manejador @RestControllerAdvice
│   ├── SesionActivaExistenteException.java# Arroja HTTP 409 CONFLICT
│   └── OtpInvalidoException.java         # Arroja HTTP 400 / 429
├── model/                                # [CORRECCIÓN] DTOs de entrada y salida
│   ├── request/
│   │   ├── ForzarCierreSesionRequest.java
│   │   ├── VerificacionOtpRequest.java
│   │   └── ReenvioOtpRequest.java
│   └── response/
│       ├── SesionConflictoResponse.java
│       ├── PreAuthResponse.java
│       ├── AuthTokenResponse.java
│       └── HistorialCompraResponse.java
├── repositorys/sf/                       # (Nota: nombre de paquete original del proyecto)
│   ├── TransaccionRepository.java        # Modificar (Query historial exitoso)
│   ├── SesionActivaRepository.java       # AGREGAR
│   └── CodigoOtpRepository.java          # AGREGAR
├── service/
│   ├── AuthService.java                  # Modificar (interfaz)
│   ├── AuthServiceImpl.java              # Modificar (implementación 2FA/sesión)
│   ├── DosFactoresService.java           # AGREGAR (interfaz)
│   ├── DosFactoresServiceImpl.java       # AGREGAR (implementación OTP)
│   ├── SesionService.java                # AGREGAR (interfaz)
│   ├── SesionServiceImpl.java            # AGREGAR (implementación sesión)
│   ├── HistorialService.java             # AGREGAR (interfaz)
│   ├── HistorialServiceImpl.java         # AGREGAR (implementación historial)
│   └── PagoServicioService.java          # Existente
└── resources/
    └── db/migration/
        ├── V1..V5                        # Existentes
        ├── V6__sesiones_activas.sql      # AGREGAR (Tabla sesiones_activas)
        └── V7__autenticacion_dos_factores.sql # AGREGAR (Tabla codigos_otp)
```

---

## 2. Guía de Implementación y Corrección por Fases

Cada fase contiene sus directivas de Clean Code, prevención de Code Smells en SonarQube y reglas explícitas de **"Qué hacer"** y **"Qué NO hacer"**.

---

### FASE 0: DevOps, Cimientos y Quality Gates de SonarQube

#### Objetivo de Clean Code
Establecer compuertas de calidad homogéneas para los 3 proyectos antes de escribir lógica funcional.

#### Reglas de Calidad SonarQube
1. Crear `web/sonar-project.properties`:
   - `sonar.projectKey=ecommerce-web`
   - `sonar.sources=src`
   - `sonar.tests=tests`
   - `sonar.javascript.lcov.reportPaths=coverage/lcov.info`
   - `sonar.exclusions=src/main.tsx,src/vite-env.d.ts,**/*.test.tsx,**/*.test.ts`
2. Crear `mobile/sonar-project.properties`:
   - `sonar.projectKey=ecommerce-mobile`
   - `sonar.sources=lib`
   - `sonar.tests=test`
   - `sonar.dart.lcov.reportPaths=coverage/lcov.info`
   - `sonar.exclusions=lib/main.dart,**/*.g.dart`
3. Backend: Mantener `sonar.projectKey="core-project"` en `build.gradle`, asegurando que `jacocoTestReport` genere XML en `build/reports/jacoco/test/jacocoTestReport.xml`.

#### ❌ Lo que la IA / Desarrollador NO DEBE hacer:
- **NO usar `@Disabled` ni `@Ignore`** en pruebas unitarias para forzar que el reporte pase.
- **NO crear tests dummy** con `assertTrue(true)` sin invocar código real (SonarQube penaliza la falta de aserciones sustantivas).
- **NO subir credenciales hardcodeadas** en archivos de configuración ni properties.

---

### FASE 1: Backend - Sesión Única Activa Centralizada (PostgreSQL + JWT)

#### Reglas de Clean Code y Principios SOLID
- **SRP (Single Responsibility):**
  - `SesionService`: Su única responsabilidad es el ciclo de vida de `SesionActiva` (crear, invalidar, buscar, verificar validez).
  - `JwtAuthenticationFilter`: Solo extrae el token, verifica su firma con `JwtTokenProvider` y consulta a `SesionService` si la sesión sigue activa. NO debe contener lógica SQL ni llamadas directas al repositorio.
  - `AuthController`: Solo procesa el HTTP request, delega en servicios y retorna `ResponseEntity`.

#### Manejo de Excepciones Limpio (Anti-Code Smell)
- Crear `SesionActivaExistenteException.java` como `RuntimeException`.
- En `GlobalExceptionHandler.java`:
  ```java
  @ExceptionHandler(SesionActivaExistenteException.class)
  public ResponseEntity<SesionConflictoResponse> handleSesionConflicto(SesionActivaExistenteException ex) {
      return ResponseEntity.status(HttpStatus.CONFLICT)
          .body(new SesionConflictoResponse(ex.getPlataforma(), ex.getFecha(), ex.getMessage()));
  }
  ```
- **Prohibido:** Usar bloques `catch (Exception e)` genéricos que capturen y traguen la excepción sin clasificarla.

#### ❌ Lo que la IA / Desarrollador NO DEBE hacer:
- **NO almacenar el estado de las sesiones en memoria** (`static Map` o `ConcurrentHashMap`). Toda sesión activa DEBE estar en la tabla `sesiones_activas` para cumplir con la directiva del evaluador.
- **NO emitir el JWT definitivo en `/auth/login` si existe una sesión previa.** Debe arrojar de inmediato HTTP 409.

---

### FASE 2: Backend - Autenticación Multifactor (2FA OTP) en Servidor

#### Reglas de Clean Code y Seguridad
- **Generador Criptográfico Seguro:**  
  Usar exclusivamente `java.security.SecureRandom` para generar el código de 6 dígitos.  
  *SonarQube Rule:* `java:S2245` prohíbe `Math.random()` y `java.util.Random` en generación de tokens de seguridad.
- **Hashing de Códigos OTP:**  
  El código OTP generado se envía por correo en texto plano, pero en la base de datos `codigos_otp.codigo_hash` DEBE almacenarse hasheado con SHA-256 o BCrypt.
- **Inmutabilidad y Anti-Replay:**
  - Si `fecha_expiracion < Instant.now()`, rechazar con HTTP 400 (`CODIGO_EXPIRADO`).
  - Si `intentos_fallidos >= 3`, marcar código como bloqueado y responder HTTP 429 (`INTENTOS_AGOTADOS`).
  - Al validar exitosamente, cambiar de inmediato `utilizado = true` dentro de una transacción `@Transactional`.

#### ❌ Lo que la IA / Desarrollador NO DEBE hacer:
- **NO imprimir el código OTP en los logs de consola** (`System.out.println` o log sin enmascaramiento). SonarQube marcará una vulnerabilidad de exposición de secretos.
- **NO permitir validar el OTP en el cliente** ni usar códigos hardcodeados como `"123456"` en código productivo.

---

### FASE 3: Backend - Historial de Compras Exitosas e Idempotencia

#### Reglas de Clean Code
- **Aislamiento BOLA (Broken Object Level Authorization):**  
  El `HistorialController` NO debe recibir el `usuarioId` por Query Param. Debe extraerse estrictamente del `AuthenticatedUser` del Security Context:
  ```java
  Long usuarioId = SecurityUtils.getAuthenticatedUserId();
  ```
- **Filtro estricto en BD:**  
  La consulta Spring Data debe filtrar exclusivamente por `estado = EstadoTransaccion.EXITOSA` y ordenar por `fechaEnvio DESC`.
- **Mapeo DTO Desacoplado:**  
  La entidad JPA `Transaccion` contiene datos internos de auditoría. Solo se deben mapear los campos requeridos a `HistorialCompraResponse.java`.
- **Manejo de Timeout de Red en Compras:**  
  En `PagoServicioServiceImpl`, ante un `SocketTimeoutException` al comunicarse con Gesto Pago:
  - Marcar transacción como `INCIERTA` / `PENDIENTE`.
  - **PROHIBIDO:** Ejecutar reintentos automáticos inmediatos del cobro.
  - Retornar respuesta al cliente con HTTP 202 (`ACCEPTED`) y el `idDocumento` para consulta posterior.

---

### FASE 4: Web (React + TS) - Base, 2FA, Sesión Única y Rutas

#### Reglas de Clean Code
- **Separación de Capas Frontend:**
  - `components/`: Componentes visuales puros con props fuertemente tipadas.
  - `hooks/`: Contienen el estado local (`useState`, `useCallback`) y la orquestación.
  - `services/`: Contienen únicamente llamadas HTTP con Axios (`authService.ts`).
  - `pages/`: Vistas de nivel superior que unen los componentes con los hooks (`LoginPage.tsx`).
- **Seguridad en Almacenamiento:**  
  - No usar `localStorage` para tokens de sesión.
  - Usar almacenamiento en memoria o `sessionStorage` encapsulado en `core/security/sessionStore.ts`.
- **Interceptores Limpios:**  
  `authInterceptor.ts` intercepta errores 401. Si el backend indica `SESION_REVOCADA_O_EXPIRADA`, debe limpiar la sesión y redirigir a `/login`.

#### ❌ Lo que la IA / Desarrollador NO DEBE hacer:
- **NO colocar lógica de red dentro de componentes JSX.**
- **NO ignorar advertencias de ESLint** (`@typescript-eslint/no-explicit-any` prohíbe el uso de `any`; todos los payloads de API deben tener interfaces en `types/`).

---

### FASE 5: Mobile (Flutter) - Clean Architecture Base, Dio, 2FA y Sesión Única

#### Reglas de Clean Architecture en Flutter
- **Regla de Dependencias Inward (Hacia adentro):**
  - `domain/` no importa paquetes de `data/`, ni de `presentation/`, ni de terceros (`dio`, `flutter_secure_storage`).
  - `data/` implementa los contratos de `domain/repositories/` y usa `models/` con métodos `fromJson` y `toJson`.
  - `presentation/` utiliza `BlocBuilder` y `BlocListener` para reaccionar a estados inmutables (`AuthState`).
- **Inyección de Dependencias con `get_it`:**
  - Centralizar en `lib/core/di/injection_container.dart`:
    ```dart
    final sl = GetIt.instance;
    Future<void> initDependencies() async {
      // Core (Dio, SecureStorage)
      // Data sources
      // Repositories
      // Use cases
      // BLoCs
    }
    ```
- **Seguridad en Almacenamiento:**  
  Usar `flutter_secure_storage` con cifrado habilitado (`AndroidOptions(encryptedSharedPreferences: true)`).

#### ❌ Lo que la IA / Desarrollador NO DEBE hacer:
- **NO usar `print()` nativo.** Usar `logger_util.dart` enmascarando cualquier token o clave.
- **NO invocar casos de uso o llamadas Dio directamente desde un `StatefulWidget`.** Toda interacción debe emitir un evento a su respectivo `Bloc`.

---

### FASE 6: Web (React + TS) - Catálogo, Checkout Idempotente e Historial

#### Reglas de Clean Code
- **Patrón Anti-Doble Clic:**
  - Al hacer clic en "Comprar", deshabilitar el botón de forma sincrónica e inmediata en el estado.
  - Generar el identificador UUID v4 (`crypto.randomUUID()`) antes de disparar la petición HTTP y enviarlo como `idDocumento` (clave de idempotencia).
- **Manejo de Errores de Red en Checkout:**  
  Si la llamada a `/pagos-servicios` arroja timeout de red, la interfaz debe mostrar un estado _"Verificando transacción..."_ y consultar `/pagos-servicios/consulta` con el `idDocumento`. **Nunca reintentar el pago directamente.**
- **Accesibilidad y SonarQube Web:**
  - Todas las imágenes de productos deben incluir atributo `alt`.
  - Botones deben tener estados accesibles (`disabled`, `aria-busy`).

---

### FASE 7: Mobile (Flutter) - Catálogo, Checkout con PIN e Historial

#### Reglas de Clean Code
- **Widget Reutilizable `AntiDoubleClickButton`:**  
  Componente común en `features/purchase/presentation/widgets/anti_double_click_button.dart` que bloquea toques sucesivos y gestiona el spinner.
- **Optimización de Rendimiento:**  
  - Usar `GridView.builder` con `itemCount` definido en lugar de `GridView.count` con listas completas en memoria.
  - Usar `ListView.separated` con controlador de scroll para lazy loading en `HistoryPage`.
- **Inmutabilidad en BLoC:**  
  Todos los estados y eventos deben extender de `Equatable` con `props` definidas para evitar reconstrucciones innecesarias de widgets.

---

### FASE 8: Cobertura de Pruebas y Validación Final SonarQube

#### Métricas de Aprobación por Proyecto

| Proyecto | Herramienta de Test | Comando de Cobertura | Cobertura Mínima | Quality Gate SonarQube |
| :--- | :--- | :--- | :---: | :---: |
| **Backend (Java)** | JUnit 5 + Mockito | `./gradlew test jacocoTestReport` | **>= 80%** | **PASSED** |
| **Web (React/TS)** | Vitest + React Testing Library | `npm run test:coverage` | **>= 80%** | **PASSED** |
| **Mobile (Flutter)**| `flutter_test` + `bloc_test` + `mockito` | `flutter test --coverage` | **>= 80%** | **PASSED** |

#### Limpieza Previa a la Entrega
1. Eliminar cualquier variable huérfana, import no utilizado o comentario de depuración (`console.log`, `TODO`, `print`).
2. Verificar que no exista código duplicado entre componentes (> 3%). Si hay lógica repetida de formateo de moneda o fechas, mover a `core/utils/` o `shared/`.

---

### FASE 9: Lista de Verificación del Escenario de Evaluación (Sustentación)

```text
[ ] 1. Iniciar sesión en Flutter -> 2FA por correo -> Ingreso exitoso al catálogo.
[ ] 2. Mantener la sesión abierta en Flutter.
[ ] 3. Abrir la Web en navegador -> Intentar login con las mismas credenciales.
[ ] 4. Verificar que la Web detecta la sesión activa en el móvil y arroja HTTP 409 con el diálogo modal de advertencia.
[ ] 5. Presionar en la Web "Cerrar sesión en otro dispositivo y continuar".
[ ] 6. Completar 2FA en la Web e ingresar con éxito.
[ ] 7. Regresar al móvil e intentar navegar; verificar que el servidor rechaza la petición con HTTP 401 y el móvil redirige a login informando la revocación.
[ ] 8. En la Web, ejecutar una compra haciendo doble clic intencional y rápido: verificar bloqueo visual y un único cobro.
[ ] 9. Simular corte de red o timeout durante compra: verificar que el backend no duplica la transacción y entra en estado de verificación.
[ ] 10. Consultar Historial en Web y en Móvil: verificar que solo muestra transacciones en estado EXITOSA y que la información es 100% consistente.
[ ] 11. Verificar paneles locales de SonarQube en http://localhost:9000:
       - core-project: PASSED (0 bugs, 0 vulnerabilidades, >= 80% coverage).
       - ecommerce-web: PASSED.
       - ecommerce-mobile: PASSED.
```

---

## 3. Glosario de Contratos y Códigos de Error

Para evitar discrepancias en respuestas HTTP entre Backend, Web y Móvil:

| Código HTTP | Nombre | Escenario de Uso |
| :--- | :--- | :--- |
| **`200 OK`** | Éxito | Transacción exitosa, login con pre-auth, validación 2FA completada, consulta de catálogo/historial. |
| **`202 ACCEPTED`** | En Proceso / Incierta | Compra enviada a Gesto Pago con timeout de red; transacción registrada en estado pendiente de verificación. |
| **`400 BAD REQUEST`** | Petición Inválida | Código OTP expirado o malformado, parámetros faltantes. |
| **`401 UNAUTHORIZED`**| No Autorizado | Credenciales incorrectas, token JWT revocado o sesión expirada (`SESION_REVOCADA_O_EXPIRADA`). |
| **`409 CONFLICT`** | Conflicto de Sesión | Usuario ya cuenta con una sesión activa en otra plataforma (`WEB` o `MOBILE`). |
| **`422 UNPROCESSABLE`**| Transacción Rechazada | Saldo insuficiente, PIN inválido o rechazo directo de Gesto Pago. |
| **`429 TOO MANY REQUESTS`**| Rate Limit / Bloqueo | Más de 3 intentos fallidos de 2FA o reenvíos masivos de OTP. |
