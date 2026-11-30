# PLAN MAESTRO DE IMPLEMENTACIÓN Y ARQUITECTURA

## Ecosistema de Comercio Digital Multiplataforma (Web & Flutter) con Servicios REST Gesto Pago

---

## 0. Aclaración Preliminar y Rol del "Programador Senior"

> [!IMPORTANT]
> **Definición del Rol:** En este proyecto, toda referencia a la **"Validación o Aprobación del Programador Senior"** corresponde formalmente a los criterios de evaluación, pruebas rigurosas y revisiones técnicas que ejecutará el **Profesor**.
>
> Por ende, cada sección de validación senior en este documento representa una **Compuerta de Control de Calidad (Quality Gate)** académica y profesional que debe ser probada, sustentada y demostrada antes de considerar concluida cada fase.

---

## 1. Dudas Técnicas y Decisiones de Arquitectura (Elección del Alumno)

A continuación se presentan las decisiones tecnológicas que los requerimientos dejan a criterio del desarrollador. Cada opción cuenta con su análisis comparativo y una **recomendación explícita** para garantizar el cumplimiento de los principios empresariales y la aprobación en SonarQube.

### Tabla de Decisiones y Recomendaciones

| Componente / Decisión                      | Opciones Disponibles                                                                                                           | Opción Recomendada                                           | Justificación Técnica y de Evaluación                                                                                                                                                                                                                                                                                                                                                           |
| :----------------------------------------- | :----------------------------------------------------------------------------------------------------------------------------- | :----------------------------------------------------------- | :---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **Tecnología Frontend Web**                | React (con Vite + TypeScript), Next.js, Angular, Vue.js, Flutter Web.                                                          | **React con Vite + TypeScript**                              | Proporciona tipado estricto, integración limpia con SonarScanner (vía ESLint y LCOV), tiempos de compilación mínimos y arquitectura por capas idéntica a Flutter (Domain, Data, Presentation). _Nota: Flutter Web no se recomienda para este entregable porque los requerimientos exigen demostrar versatilidad en dos plataformas tecnológicas distintas y evaluar consumo web independiente._ |
| **Gestor de Estado en Flutter**            | BLoC / Cubit, Riverpod, Provider.                                                                                              | **flutter_bloc (BLoC con Events y States)**                  | Es el estándar de facto empresarial para Clean Architecture. Desacopla 100% la UI de la lógica de negocio, fuerza el flujo de datos unidireccional y facilita las pruebas unitarias con `bloc_test`. Permite cumplir con cero code smells en SonarQube al evitar estados globales no controlados.                                                                                               |
| **Mecanismo de Doble Factor (2FA)**        | 1. OTP por Correo Electrónico.<br>2. TOTP (Google Authenticator).<br>3. SMS OTP.                                               | **OTP por Correo Electrónico (vía Spring Mail)**             | El backend existente ya tiene la dependencia `spring-boot-starter-mail` en `build.gradle`. No genera costos externos (como SMS vía Twilio), permite controlar en el servidor la generación, expiración (3 minutos), límite de intentos (máximo 3) y eliminación tras uso (one-time use).                                                                                                        |
| **Control de Sesión Única Activa**         | 1. Redis distribuido.<br>2. Tabla relacional `sesiones_activas` en PostgreSQL.<br>3. Blacklist en memoria (ConcurrentHashMap). | **Tabla `sesiones_activas` en PostgreSQL (Spring Data JPA)** | El proyecto ya utiliza PostgreSQL y Flyway. Registrar el token activo, `id_usuario`, `dispositivo` (`WEB` o `MOBILE`) y `fecha_actividad` en base de datos garantiza la persistencia real requerida por el profesor ("no depender únicamente de variables locales"), permitiendo revocar remotamente la sesión previa y responder con código `409 CONFLICT`.                                    |
| **Cliente HTTP en Flutter**                | Dio vs paquete `http` nativo.                                                                                                  | **Dio**                                                      | Dio permite configuración centralizada de `BaseOptions`, timeouts independientes (conexión, lectura y envío), interceptores para inyección automática del Bearer Token, renovación de sesión y registro de logs enmascarando información sensible.                                                                                                                                              |
| **Almacenamiento Seguro Móvil**            | `flutter_secure_storage` vs `shared_preferences`.                                                                              | **flutter_secure_storage**                                   | `shared_preferences` guarda datos en texto plano XML/plist. `flutter_secure_storage` utiliza Android Keystore y iOS Keychain, cumpliendo con la directiva de seguridad del Módulo 4 y las reglas OWASP Mobile.                                                                                                                                                                                  |
| **Estrategia SonarQube Frontend / Mobile** | SonarScanner CLI vs SonarCloud.                                                                                                | **SonarScanner CLI local**                                   | Como el backend ya apunta a un servidor local `http://localhost:9000` con `sonar.projectKey="core-project"`, se configurarán proyectos independientes en el mismo SonarQube: `ecommerce-web` y `ecommerce-mobile` mediante sus respectivos `sonar-project.properties`.                                                                                                                          |

---

## 2. Estructura de Carpetas Recomendada por Capas

El ecosistema estará organizado en tres directorios raíz o proyectos independientes:

1. `backend/` (El proyecto Spring Boot existente en este repositorio).
2. `mobile/` (Proyecto Flutter con Clean Architecture).
3. `web/` (Proyecto Web con Arquitectura por Capas y TypeScript).

### 2.1. Aplicación Móvil (Flutter) - Clean Architecture Modular

Se implementará una arquitectura basada en responsabilidades bien definidas por capas (`core` compartido y `features` moduladas):

```text
mobile/
├── android/
├── ios/
├── test/
│   ├── core/
│   └── features/
│       ├── auth/
│       │   ├── data/
│       │   ├── domain/
│       │   └── presentation/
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
    │   ├── error/
    │   │   ├── exceptions.dart
    │   │   └── failures.dart
    │   ├── network/
    │   │   ├── api_client.dart            # Configuración de Dio con Timeouts
    │   │   ├── auth_interceptor.dart      # Inyección de JWT y manejo de 401
    │   │   └── error_interceptor.dart     # Mapeo de códigos HTTP a Failures
    │   ├── security/
    │   │   └── secure_storage_service.dart# Envoltorio de flutter_secure_storage
    │   ├── theme/
    │   │   └── app_theme.dart
    │   ├── utils/
    │   │   └── logger_util.dart           # Logger seguro (sin imprimir contraseñas ni tokens)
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
        │       └── pages/
        │           ├── login_page.dart
        │           ├── otp_verification_page.dart
        │           └── session_conflict_dialog.dart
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

### 2.2. Aplicación Web (React + TypeScript) - Arquitectura por Capas

Estructura modular y desacoplada que refleja los mismos contratos y conceptos que la aplicación móvil:

```text
web/
├── public/
├── src/
│   ├── main.tsx
│   ├── App.tsx
│   ├── core/
│   │   ├── api/
│   │   │   ├── axiosClient.ts         # Cliente Axios con Timeouts y BaseURL
│   │   │   ├── authInterceptor.ts     # Inyección de Bearer Token y manejo de 401
│   │   │   └── errorClassifier.ts     # Clasificador de errores de red y HTTP
│   │   ├── config/
│   │   │   └── environment.ts         # Variables de entorno validadas
│   │   ├── guards/
│   │   │   └── AuthGuard.tsx          # Protección de rutas privadas
│   │   ├── security/
│   │   │   └── sessionStore.ts        # Almacenamiento seguro en memoria/session
│   │   └── types/
│   │       └── apiResponse.ts
│   │
│   ├── features/
│   │   ├── auth/
│   │   │   ├── components/
│   │   │   │   ├── LoginForm.tsx
│   │   │   │   ├── OtpModal.tsx
│   │   │   │   └── SessionConflictModal.tsx
│   │   │   ├── context/
│   │   │   │   └── AuthContext.tsx
│   │   │   ├── hooks/
│   │   │   │   └── useAuth.ts
│   │   │   ├── services/
│   │   │   │   └── authService.ts
│   │   │   └── types/
│   │   │       └── authTypes.ts
│   │   │
│   │   ├── catalog/
│   │   │   ├── components/
│   │   │   │   ├── ProductGrid.tsx
│   │   │   │   ├── ProductCard.tsx
│   │   │   │   └── FilterCategory.tsx
│   │   │   ├── hooks/
│   │   │   │   └── useCatalog.ts
│   │   │   ├── pages/
│   │   │   │   ├── CatalogPage.tsx
│   │   │   │   └── ProductDetailPage.tsx
│   │   │   └── services/
│   │   │       └── catalogService.ts
│   │   │
│   │   ├── purchase/
│   │   │   ├── components/
│   │   │   │   ├── CheckoutSummary.tsx
│   │   │   │   ├── PinModal.tsx
│   │   │   │   └── ResultStatusBadge.tsx
│   │   │   ├── hooks/
│   │   │   │   └── usePurchase.ts
│   │   │   ├── pages/
│   │   │   │   └── CheckoutPage.tsx
│   │   │   └── services/
│   │   │       └── purchaseService.ts
│   │   │
│   │   └── history/
│   │       ├── components/
│   │       │   ├── HistoryTable.tsx
│   │       │   └── HistoryItemDetail.tsx
│   │       ├── hooks/
│   │       │   └── useHistory.ts
│   │       ├── pages/
│   │       │   └── HistoryPage.tsx
│   │       └── services/
│   │           └── historyService.ts
│   │
│   └── shared/
│       ├── components/
│       │   ├── Header.tsx
│       │   ├── Footer.tsx
│       │   ├── LoadingSpinner.tsx
│       │   └── ErrorAlert.tsx
│       └── layouts/
│           └── MainLayout.tsx
├── tests/
├── sonar-project.properties
├── package.json
└── vite.config.ts
```

---

### 2.3. Aplicación Backend (Spring Boot 3.3.6) - Componentes Existentes y Nuevos

Mapeo exacto sobre el código fuente existente en el paquete `com.proyecto.servicios`:

```text
src/main/java/com/proyecto/servicios/
├── client/                               # Existente (Feign Clients de Gesto Pago)
│   ├── GestoPagoAuthClient.java
│   ├── GestoPagoCatProductClient.java
│   └── GestoPagoSendTxClient.java
├── config/
│   └── security/
│       ├── AuthenticatedUser.java        # Modificar (agregar sessionId y rol)
│       ├── JwtAuthenticationFilter.java  # Modificar (validar contra sesión activa)
│       ├── JwtTokenProvider.java          # Modificar (incluir claim sessionId)
│       └── SecurityConfig.java           # Modificar (abrir endpoints públicos de 2FA)
├── controller/
│   ├── AuthController.java               # Modificar (flujo 2FA y cierre de sesión remota)
│   ├── CatProductoController.java        # Existente (/api/v1/productos/catalogo)
│   ├── PagoServicioController.java       # Existente (/pagos-servicios, /consulta)
│   └── HistorialController.java          # AGREGAR (Endpoint GET /historial/compras)
├── entity/sf/
│   ├── Transaccion.java                  # Existente
│   ├── Usuario.java                      # Existente
│   ├── SesionActiva.java                 # AGREGAR (Control centralizado de sesión)
│   └── CodigoOtp.java                    # AGREGAR (Manejo de segundo factor 2FA)
├── repositorys/sf/
│   ├── TransaccionRepository.java        # Modificar (Query de historial exitoso paginado)
│   ├── SesionActivaRepository.java       # AGREGAR (Búsqueda por usuario y token hash)
│   └── CodigoOtpRepository.java          # AGREGAR (Búsqueda por código, expiración y uso)
├── service/
│   ├── AuthService.java                  # Modificar (validación 2FA y sesión única)
│   ├── DosFactoresService.java           # AGREGAR (Generación, envío por mail y validación OTP)
│   ├── SesionService.java                # AGREGAR (Registro, invalidación y chequeo de sesión)
│   ├── HistorialService.java             # AGREGAR (Lógica de filtrado de compras exitosas)
│   └── PagoServicioService.java          # Existente
└── resources/
    └── db/migration/
        ├── V1..V5                            # Existentes
        ├── V6__sesiones_activas.sql          # AGREGAR (Tabla sesiones_activas)
        └── V7__autenticacion_dos_factores.sql# AGREGAR (Tabla codigos_otp)
```

---

## 3. Matriz de Modificación por Proyecto y Módulo

Para mantener trazabilidad exacta de qué elementos se alteran, incorporan o descartan:

| Componente / Módulo                            | AGREGAR                                                                                                                                                                                                                                                                       | MODIFICAR                                                                                                                                                                                                                                                                                     | ELIMINAR / PROHIBIR                                                                                                                                                               |
| :--------------------------------------------- | :---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | :-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | :-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **Backend: Módulo 1 (Sesión Única)**           | - Migración `V6__sesiones_activas.sql`.<br>- Entidad `SesionActiva.java`.<br>- Repositorio `SesionActivaRepository.java`.<br>- Servicio `SesionService.java`.<br>- DTOs: `ForzarCierreSesionRequest.java`, `SesionActivaResponse.java`.                                       | - `AuthController.java`: Responder `409 CONFLICT` si existe sesión previa y agregar endpoint `/auth/forzar-cierre`.<br>- `JwtTokenProvider.java`: Generar claims `sessionId` y `deviceType`.<br>- `JwtAuthenticationFilter.java`: Verificar que el token pertenezca a la sesión activa en BD. | - Descartar tokens JWT sin control de revocación en base de datos.<br>- Eliminar dependencias de variables locales en memoria sin persistencia.                                   |
| **Backend: Módulo 2 (2FA)**                    | - Migración `V7__autenticacion_dos_factores.sql`.<br>- Entidad `CodigoOtp.java`.<br>- Repositorio `CodigoOtpRepository.java`.<br>- Servicio `DosFactoresService.java`.<br>- Endpoints: `/auth/2fa/solicitar` y `/auth/2fa/validar`.<br>- Plantilla de correo para código OTP. | - `AuthService.java`: El login exitoso ahora emite un `preAuthToken` temporal con expiración de 5 min en lugar del JWT final.                                                                                                                                                                 | - Prohibir la validación de códigos 2FA exclusivamente en el cliente frontend.<br>- Prohibir códigos fijos o "hardcodeados" en pruebas.                                           |
| **Backend: Módulo 3 y 4 (Catálogo y Compras)** | - Validadores de consistencia de respuesta de Gesto Pago.<br>- Pruebas unitarias de concurrencia e idempotencia en `PagoServicioServiceTest`.                                                                                                                                 | - `PagoServicioController.java`: Reforzar mensajes ante respuestas diferidas o timeouts.<br>- `IdempotenciaService.java`: Afinar política de retención de claves UUID.                                                                                                                        | - Eliminar cualquier simulación o mock en producción (usar integración real Gesto Pago).<br>- Prohibir reintentos automáticos a ciegas en timeout sin consultar antes el estatus. |
| **Backend: Módulo 5 (Historial)**              | - `HistorialController.java` (`GET /api/v1/historial/compras`).<br>- `HistorialService.java` e `HistorialServiceImpl.java`.<br>- DTO `HistorialCompraResponse.java`.                                                                                                          | - `TransaccionRepository.java`: Agregar método derivado con filtro `EstadoTransaccion.EXITOSA` y ordenamiento `fechaEnvio DESC`.                                                                                                                                                              | - Prohibir devolver transacciones de otros usuarios o en estados fallidos/pendientes.                                                                                             |
| **Mobile (Flutter)**                           | - Todo el proyecto Flutter en `mobile/` con Clean Architecture completa.<br>- Interceptor Dio con enmascaramiento de credenciales.<br>- Bloqueo visual de botones anti doble clic.<br>- Criterios de accesibilidad y soporte responsive para tablet y smartphone.             | - `pubspec.yaml`: Agregar dependencias de producción (`flutter_bloc`, `dio`, `flutter_secure_storage`, etc.).                                                                                                                                                                                 | - Prohibir llamadas HTTP directas desde dentro de los widgets (`StatefulWidget`).<br>- Prohibir guardar tokens en `SharedPreferences`.                                            |
| **Web (React/TS)**                             | - Todo el proyecto web en `web/` con Vite + TS.<br>- Modales de 2FA y resolución de sesión concurrente.<br>- Interceptores Axios.<br>- Manejo de diseño responsivo mediante CSS moderno.                                                                                      | - `package.json`: Configurar scripts de ejecución, build, test y sonar.                                                                                                                                                                                                                       | - Prohibir almacenar credenciales o contraseñas en `localStorage`.<br>- Prohibir rutas sin protección de `AuthGuard`.                                                             |

---

## 4. Fases de Implementación Independientes y Verificables

---

### FASE 0: Cimientos DevOps, Estándares y Configuración de Calidad con SonarQube

#### 1. Objetivo y Alcance

Preparar el entorno de desarrollo, el repositorio Git y las compuertas de análisis estático de SonarQube tanto para el Backend existente como para los proyectos Web y Móvil que se crearán.

#### 2. Prerrequisitos

- Docker y Docker Compose activos.
- SonarQube Community ejecutándose en `http://localhost:9000`.
- Java 17, Flutter SDK (3.24+ o superior) y Node.js (v18+ o superior) instalados en el sistema operativo.

#### 3. Acciones Específicas

- **AGREGAR:**
  - Archivo `sonar-project.properties` en la raíz de `web/`.
  - Archivo `sonar-project.properties` en la raíz de `mobile/`.
  - Archivo `analysis_options.yaml` en `mobile/` con reglas de linting estrictas (`flutter_lints`).
  - Archivo `.eslintrc.json` en `web/` con reglas estrictas de TypeScript y React.
  - Script de arranque unificado `docker-compose.yml` (para PostgreSQL, MongoDB y SonarQube si no estuvieran ya desplegados).
- **MODIFICAR:**
  - `build.gradle` del backend: Verificar que el plugin `org.sonarqube` apunte a `http://localhost:9000` y mantenga la exclusión de clases que no requieren pruebas directas (POJOs, configuraciones puras).
  - `.gitignore`: Ignorar archivos de cobertura (`coverage/`, `lcov.info`, `.dart_tool/`, `node_modules/`, `build/`).
- **ELIMINAR:**
  - Archivos temporales de compilación o reportes obsoletos en `build/`.

#### 4. Criterios de Verificación con SonarQube

- **Comando Backend:**
  ```powershell
  ./gradlew test jacocoTestReport sonar
  ```
- **Comando Web:**
  ```powershell
  npm run test:coverage
  sonar-scanner -Dsonar.host.url=http://localhost:9000 -Dsonar.projectKey=ecommerce-web
  ```
- **Comando Mobile:**
  ```powershell
  flutter test --coverage
  sonar-scanner -Dsonar.host.url=http://localhost:9000 -Dsonar.projectKey=ecommerce-mobile
  ```
- **Métricas Requeridas en Quality Gate:**
  - 0 Vulnerabilidades.
  - 0 Errores (Bugs).
  - 0 Security Hotspots sin revisar.
  - Duplicación de código < 3%.

#### 5. Comprobación del Programador Senior (Profesor)

- El profesor comprobará que los tres proyectos compilan limpiamente sin advertencias críticas y que SonarQube muestra los dashboards de los proyectos con el estatus en **PASSED (Verde)**.

---

### FASE 1: Backend - Sesión Única Activa Centralizada y Control Concurrente

#### 1. Objetivo y Alcance

Garantizar que un mismo usuario no pueda tener dos sesiones concurrentes abiertas entre la aplicación Web y la aplicación Móvil. Si un usuario tiene sesión en Móvil e intenta ingresar en Web, el servidor debe identificar el conflicto y permitir revocar la sesión previa mediante confirmación explícita.

#### 2. Prerrequisitos

- Fase 0 completada.
- Base de datos PostgreSQL con Flyway funcional.

#### 3. Acciones Específicas

- **AGREGAR:**
  - Migración SQL `src/main/resources/db/migration/V6__sesiones_activas.sql`:
    - Tabla `sesiones_activas` con columnas: `id (UUID)`, `usuario_id (FK)`, `token_hash (VARCHAR 64)`, `plataforma (VARCHAR 10: WEB/MOBILE)`, `dispositivo_info (VARCHAR 255)`, `ip_origen (VARCHAR 45)`, `activa (BOOLEAN)`, `fecha_creacion (TIMESTAMPTZ)`, `fecha_ultima_actividad (TIMESTAMPTZ)`.
  - Entidad JPA `com.proyecto.servicios.entity.sf.SesionActiva`.
  - Repositorio Spring Data `com.proyecto.servicios.repositorys.sf.SesionActivaRepository` con métodos:
    - `Optional<SesionActiva> findByUsuarioIdAndActivaTrue(Long usuarioId);`
    - `Optional<SesionActiva> findByTokenHashAndActivaTrue(String tokenHash);`
    - `void deshabilitarSesionesPrevias(Long usuarioId);`
  - Servicio `SesionService` y `SesionServiceImpl` para la gestión de ciclo de vida de la sesión.
  - Modelo `SesionConflictoResponse` (incluye datos de la sesión activa: plataforma, fecha y mensaje de advertencia).
  - Endpoint en `AuthController`: `POST /auth/forzar-cierre-sesion` (recibe credenciales o token temporal y desactiva las sesiones activas previas).
  - Pruebas unitarias en `src/test/java/.../SesionServiceTest.java`.
- **MODIFICAR:**
  - `JwtTokenProvider.java`: Generar en el payload del JWT un identificador único de sesión (`claim: sid`).
  - `JwtAuthenticationFilter.java`: Extraer el token de la cabecera `Authorization`, calcular su hash SHA-256 y validar que exista en `sesiones_activas` con `activa = true`. Si no existe o fue invalidada, responder de inmediato con `401 Unauthorized` y mensaje descriptivo `SESION_REVOCADA_O_EXPIRADA`.
  - `AuthService.java`: Al validar credenciales con éxito, verificar si ya existe una sesión activa para el usuario. Si existe, no emitir el token y arrojar excepción de conflicto (`SesionActivaExistenteException`), que el controlador transformará en HTTP `409 CONFLICT`.
- **ELIMINAR:**
  - Cualquier lógica que dependa de tokens JWT auto-contenidos que no verifiquen revocación en servidor.

#### 4. Criterios de Verificación con SonarQube

- Cobertura de pruebas unitarias sobre `SesionService` y `JwtAuthenticationFilter` >= 80%.
- Cero code smells relacionados con manejo de excepciones (evitar capturas genéricas `catch (Exception e)` sin relanzar o clasificar).
- Cero vulnerabilidades de inyección SQL (uso estricto de Spring Data JPA y parámetros nombrados).

#### 5. Comprobación del Programador Senior (Profesor)

- **Prueba 1:** Ejecutar inicio de sesión simulando cliente móvil. El servidor retorna token y registra sesión activa.
- **Prueba 2:** Intentar inicio de sesión con el mismo usuario simulando cliente web. El servidor debe rechazar con HTTP `409 CONFLICT`, notificando que existe una sesión activa en Móvil.
- **Prueba 3:** Enviar solicitud al endpoint `/auth/forzar-cierre-sesion`. El servidor invalida la sesión móvil anterior y permite generar la nueva sesión web.
- **Prueba 4:** Intentar realizar una petición con el token móvil anterior; el servidor debe rechazarlo con HTTP `401 Unauthorized`.

---

### FASE 2: Backend - Autenticación Multifactor (2FA) en Servidor

#### 1. Objetivo y Alcance

Implementar la generación, envío y validación de códigos de un solo uso (OTP) en el servidor, de manera que ningún acceso se concrete únicamente con usuario y contraseña.

#### 2. Prerrequisitos

- Fase 1 completada.
- Configuración de correo SMTP (o emulador de pruebas tipo MailHog/GreenMail) en `application.properties`.

#### 3. Acciones Específicas

- **AGREGAR:**
  - Migración SQL `src/main/resources/db/migration/V7__autenticacion_dos_factores.sql`:
    - Tabla `codigos_otp` con columnas: `id (UUID)`, `usuario_id (FK)`, `codigo_hash (VARCHAR 64)`, `intentos_fallidos (INT DEFAULT 0)`, `utilizado (BOOLEAN DEFAULT FALSE)`, `fecha_expiracion (TIMESTAMPTZ)`, `fecha_creacion (TIMESTAMPTZ)`.
  - Entidad JPA `CodigoOtp`.
  - Repositorio `CodigoOtpRepository`.
  - Servicio `DosFactoresService` con responsabilidades:
    - Generación de código numérico de 6 dígitos con generador seguro (`SecureRandom`).
    - Almacenamiento seguro del código (hasheado con BCrypt o SHA-256 salt).
    - Envío por correo electrónico formateado profesionalmente usando FreeMarker y `JavaMailSender`.
    - Validación del código: comprobar expiración (<= 3 minutos), verificar que `utilizado == false`, y verificar que `intentos_fallidos < 3`.
    - Marcado inmediato como `utilizado = true` ante éxito (protección anti-replay).
  - DTOs: `VerificacionOtpRequest`, `PreAuthResponse`.
  - Endpoints en `AuthController`:
    - `POST /auth/login`: Retorna un `preAuthToken` (JWT de alcance restringido con expiración de 5 minutos, sin permisos para transaccionar) y envía el OTP al correo.
    - `POST /auth/2fa/validar`: Recibe el `preAuthToken` y el código OTP ingresado. Si es correcto, emite el JWT final de acceso y activa la sesión.
    - `POST /auth/2fa/reenviar`: Permite solicitar un nuevo código respetando un bloqueo temporal de 60 segundos (rate limiting).
  - Pruebas unitarias en `DosFactoresServiceTest`.
- **MODIFICAR:**
  - `SecurityConfig.java`: Permitir acceso anónimo a `/auth/login`, `/auth/2fa/validar` y `/auth/2fa/reenviar`.
- **ELIMINAR:**
  - Códigos OTP transmitidos en texto plano en logs del sistema. Asegurar que las variables sensibles se enmascaren con `Masker.java`.

#### 4. Criterios de Verificación con SonarQube

- Cero vulnerabilidades de tipo "Weak Random Number Generator" (garantizar el uso de `java.security.SecureRandom` en lugar de `Math.random` o `java.util.Random`).
- Manejo riguroso de concurrencia e inmutabilidad en la validación de intentos.
- Cobertura de pruebas unitarias sobre el servicio de 2FA >= 85%.

#### 5. Comprobación del Programador Senior (Profesor)

- **Prueba 1:** Ingresar usuario y contraseña correctos. Validar que la respuesta contiene solo un token temporal y que el correo llega con el código OTP.
- **Prueba 2:** Intentar validar con un código erróneo 3 veces consecutivas. Validar que al 3er intento el código queda bloqueado permanentemente.
- **Prueba 3:** Esperar más de 3 minutos e intentar validar el código. Validar que el servidor retorna HTTP `400/401` por código expirado.
- **Prueba 4:** Intentar reusar un código OTP ya validado previamente. Validar que se rechaza de inmediato (anti-reutilización).

---

### FASE 3: Backend - Endpoint de Historial de Compras Exitosas y Robustecimiento de Idempotencia

#### 1. Objetivo y Alcance

Proporcionar un endpoint de consulta de transacciones exitosas paginado y aislado por usuario/cuenta, y garantizar que el procesamiento de compras cumpla estrictamente con la idempotencia y el manejo de timeouts frente a Gesto Pago.

#### 2. Prerrequisitos

- Tablas `transacciones_servicio` y `cuentas` activas (migración V5 existente).

#### 3. Acciones Específicas

- **AGREGAR:**
  - En `TransaccionRepository.java`:
    - Método: `Page<Transaccion> findByCuentaClienteUsuarioIdAndEstadoOrderByFechaEnvioDesc(Long usuarioId, EstadoTransaccion estado, Pageable pageable);`
  - Servicio `HistorialService` e `HistorialServiceImpl`:
    - Obtener el `usuarioId` del contexto de seguridad autenticado (`AuthenticatedUser`).
    - Mapear las entidades `Transaccion` a `HistorialCompraResponse` exponiendo únicamente: `idTransaccion`, `referenciaEnmascarada`, `monto`, `fechaEnvio`, `autorizacionProveedor`, `idProducto`, `descripcionProducto`.
  - Controlador `HistorialController`:
    - Endpoint: `GET /api/v1/historial/compras?page=0&size=10`.
    - Requiere `@PreAuthorize("hasAnyRole('CLIENTE', 'ADMIN')")`.
  - Pruebas unitarias de repositorio y servicio en `HistorialServiceTest.java`.
- **MODIFICAR:**
  - `PagoServicioServiceImpl.java`:
    - Asegurar que cuando la llamada a `GestoPagoSendTxClient` lance un `FeignException` por timeout (SocketTimeoutException), el estado quede registrado como `INCIERTA` o `PENDIENTE` y NO se aborte ni se reintente la compra automáticamente.
    - Asegurar que la respuesta devuelta indique al cliente que la compra está en proceso y provea el `idDocumento` para consultar su estatus.
- **ELIMINAR:**
  - Prohibir cualquier endpoint que permita consultar transacciones sin filtrar por el usuario autenticado del token.

#### 4. Criterios de Verificación con SonarQube

- Quality Gate del Backend al 100% en SonarQube.
- Cobertura global del backend superior al 80%.
- Cero dependencias vulnerables detectadas por OWASP Dependency Check (`gradle dependencyCheckAnalyze`).

#### 5. Comprobación del Programador Senior (Profesor)

- **Prueba 1:** Consultar el historial con el usuario autenticado y verificar que solo aparecen transacciones con estado `EXITOSA`.
- **Prueba 2:** Autenticarse con otro usuario y comprobar que no tiene visibilidad de las compras del primer usuario.
- **Prueba 3:** Simular un corte de conexión o timeout durante la compra y verificar que el backend no duplica el cobro ni crea transacciones repetidas.

---

### FASE 4: Aplicación Web - Arquitectura Base, Seguridad, Login con 2FA y Sesión Única

#### 1. Objetivo y Alcance

Construir la aplicación web responsiva en React + TypeScript implementando la capa de infraestructura HTTP (Axios), almacenamiento seguro, protección de rutas, flujo completo de autenticación en dos pasos (Login + OTP) y la detección/resolución visual de sesiones activas en otros dispositivos.

#### 2. Prerrequisitos

- Backend ejecutándose con las Fases 1, 2 y 3 concluidas.
- Node.js instalado.

#### 3. Acciones Específicas

- **AGREGAR:**
  - Inicialización del proyecto web con Vite:
    ```bash
    npm create vite@latest web -- --template react-ts
    ```
  - Configuración de `core/api/axiosClient.ts` con interceptor para:
    - Inyectar el encabezado `Authorization: Bearer <token>`.
    - Interceptar respuestas `401 Unauthorized`: Si el servidor devuelve `SESION_REVOCADA_O_EXPIRADA`, limpiar el estado y redirigir inmediatamente a `/login` con mensaje de alerta.
  - Componente `AuthGuard.tsx` para impedir el renderizado de cualquier vista privada sin autenticación válida.
  - Pantallas y Componentes en `features/auth/`:
    - `LoginPage.tsx`: Formulario con validación de correo y contraseña.
    - `OtpModal.tsx`: Entrada de código de 6 dígitos con cuenta regresiva de 3 minutos y botón de reenvío.
    - `SessionConflictModal.tsx`: Diálogo modal que se activa ante un HTTP `409 CONFLICT`, informando al usuario que su cuenta está activa en la app móvil y ofreciendo el botón: _"Cerrar sesión en el otro dispositivo y continuar aquí"_.
  - Pruebas unitarias de componentes con Vitest y React Testing Library.
- **MODIFICAR:**
  - `src/App.tsx`: Configuración de rutas (React Router) separando rutas públicas (`/login`) y rutas protegidas (`/catalogo`, `/checkout`, `/historial`).
- **ELIMINAR:**
  - Cualquier almacenamiento de contraseñas o tokens en `localStorage` no protegido contra ataques XSS.

#### 4. Criterios de Verificación con SonarQube

- Ejecución de escaneo con `sonar-scanner` sobre el proyecto web.
- 0 Vulnerabilidades detectadas (incluyendo prevención de inyección en URLs y manejo estricto de eventos DOM).
- Cobertura de pruebas unitarias sobre `authService` y `AuthGuard` >= 80%.

#### 5. Comprobación del Programador Senior (Profesor)

- **Prueba 1:** Intentar navegar directamente a `http://localhost:5173/catalogo` sin iniciar sesión. El sistema debe bloquear el acceso y redirigir a `/login`.
- **Prueba 2:** Iniciar sesión en la web, recibir el OTP por correo, ingresarlo y acceder exitosamente al panel principal.
- **Prueba 3:** Demostrar que la interfaz se adapta fluidamente tanto en vista de escritorio como en emulación de pantalla móvil (responsive design).

---

### FASE 5: Aplicación Móvil (Flutter) - Clean Architecture Base, Core HTTP con Dio, Auth con 2FA y Sesión Única

#### 1. Objetivo y Alcance

Construir la aplicación móvil en Flutter y Dart estructurada estrictamente bajo Clean Architecture (Presentation, Domain, Data, Core), integrando Dio con interceptores de seguridad, almacenamiento en `flutter_secure_storage`, administración de estado con BLoC y resolución del flujo de autenticación 2FA y sesión concurrente.

#### 2. Prerrequisitos

- Flutter SDK instalado y configurado.
- Backend en ejecución accesible desde el emulador o dispositivo físico.

#### 3. Acciones Específicas

- **AGREGAR:**
  - Creación del proyecto Flutter en el directorio `mobile/`:
    ```bash
    flutter create --org com.proyecto.ecommerce mobile
    ```
  - Configuración de dependencias en `pubspec.yaml`:
    - `flutter_bloc`, `dio`, `flutter_secure_storage`, `get_it`, `equatable`.
  - Capa `core/network/`:
    - `ApiClient`: Instancia singleton de Dio con `connectTimeout: Duration(seconds: 15)` y `receiveTimeout: Duration(seconds: 30)`.
    - `AuthInterceptor`: Interceptor que recupera el token de `flutter_secure_storage` y lo agrega como Bearer. Si recibe HTTP 401, dispara el evento `AuthSessionExpiredEvent` hacia el `AuthBloc`.
  - Capa `core/security/`:
    - `SecureStorageService`: Métodos para guardar, leer y borrar el JWT de forma cifrada (Keystore / Keychain).
  - Feature `features/auth/`:
    - **Domain:** Entidades (`UserSession`), Repositorio (`AuthRepository`), Casos de uso (`LoginUseCase`, `VerifyOtpUseCase`, `TerminateOtherSessionsUseCase`).
    - **Data:** `AuthRemoteDataSource` (llamadas Dio), `AuthLocalDataSource` (secure storage), `AuthRepositoryImpl`.
    - **Presentation:** `AuthBloc`, `AuthEvent`, `AuthState`.
    - **UI:** `LoginPage`, `OtpVerificationPage`, `SessionConflictDialog`.
  - Pruebas unitarias de casos de uso y BLoC con `bloc_test` y `mockito`.
- **MODIFICAR:**
  - `lib/main.dart`: Inicialización del contenedor de inyección de dependencias (`get_it`) y configuración de rutas de navegación controladas por el estado de autenticación.
- **ELIMINAR:**
  - Eliminación de todo `print()` de consola; sustitución por logger estructurado que no exponga datos sensibles ni tokens.
  - Prohibir la colocación de lógica de negocio o llamadas de red dentro de la función `build()` o dentro de `StatefulWidget`.

#### 4. Criterios de Verificación con SonarQube

- Ejecución de `flutter analyze` con 0 advertencias.
- Cobertura de pruebas con `flutter test --coverage` >= 80%.
- Escaneo con SonarScanner para `ecommerce-mobile` en estatus **PASSED**.

#### 5. Comprobación del Programador Senior (Profesor)

- **Prueba 1:** Inicio de sesión en la app Flutter con ingreso de credenciales y validación del código OTP recibido.
- **Prueba 2:** Cierre de la app y reapertura: comprobar que la sesión se restaura de forma segura desde el almacenamiento cifrado.
- **Prueba 3:** Cerrar sesión manualmente y verificar que los tokens se eliminan por completo del dispositivo.

---

### FASE 6: Aplicación Web - Catálogo Responsivo, Procesamiento de Compras Idempotente e Historial

#### 1. Objetivo y Alcance

Completar las funcionalidades de negocio en la plataforma web: consulta del catálogo de productos sincronizados desde Gesto Pago (MongoDB), detalle, procesamiento de compra con clave de idempotencia, protección contra doble clic y consulta del historial de compras exitosas.

#### 2. Prerrequisitos

- Fase 4 completada.
- Datos de productos disponibles en el catálogo de Gesto Pago / MongoDB.

#### 3. Acciones Específicas

- **AGREGAR:**
  - Feature `features/catalog/`:
    - `ProductGrid.tsx`, `ProductCard.tsx`: Renderizado responsivo de productos con imágenes, precios y categorías.
    - `ProductDetailPage.tsx`: Información detallada, disponibilidad y botón de compra.
    - Caching en memoria o estado React Query/Context para evitar peticiones repetitivas al navegar entre pantallas.
  - Feature `features/purchase/`:
    - `CheckoutPage.tsx`: Validación de precio y confirmación de intención de compra.
    - `PinModal.tsx`: Solicitud segura del PIN transaccional.
    - Mecanismo Anti-Doble Clic:
      - Deshabilitar el botón de compra al hacer el primer clic.
      - Mostrar indicador de carga interactivo (`LoadingSpinner`).
      - Generación de UUID único (`crypto.randomUUID()`) como clave de idempotencia (`idDocumento`).
    - Manejo de Respuestas de Compra:
      - Vista de resultado que distingue: `EXITOSA`, `RECHAZADA`, `REVERSADA` y `PENDIENTE`.
      - En caso de error de red o timeout HTTP, la aplicación NO reintenta la compra inmediatamente; invoca el endpoint de consulta `/pagos-servicios/consulta` para verificar el estado real de la transacción.
  - Feature `features/history/`:
    - `HistoryPage.tsx`, `HistoryTable.tsx`: Tabla responsiva de compras exitosas ordenada cronológicamente (fecha, producto, importe, folio/autorización).
    - Paginación y control de estados vacíos (empty state).
  - Pruebas unitarias sobre los servicios y componentes de catálogo, compra e historial.
- **MODIFICAR:**
  - `Header.tsx`: Agregar navegación hacia Catálogo, Historial y botón de Cerrar Sesión.
- **ELIMINAR:**
  - Prohibir precios o productos simulados "hardcodeados" en el cliente.

#### 4. Criterios de Verificación con SonarQube

- SonarScanner Web con 0 bugs y 0 code smells en los nuevos componentes.
- Verificación de accesibilidad web (etiquetas `alt` en imágenes, navegación por teclado y contraste adecuado de colores).

#### 5. Comprobación del Programador Senior (Profesor)

- **Prueba 1:** Consultar el catálogo, aplicar filtros y abrir el detalle de un producto.
- **Prueba 2:** Ejecutar una compra haciendo doble clic intencional y rápido; verificar que solo se envía una única petición de red al servidor.
- **Prueba 3:** Consultar el historial y comprobar que la compra recién realizada aparece de inmediato con sus datos completos.

---

### FASE 7: Aplicación Móvil (Flutter) - Catálogo, Checkout Idempotente Anti-Doble Clic e Historial

#### 1. Objetivo y Alcance

Implementar en Flutter los módulos comerciales equivalentes a la web: catálogo con scroll optimizado, visualización de productos por categorías, checkout seguro con PIN, prevención estricta de doble pulsación e historial cronológico de compras exitosas.

#### 2. Prerrequisitos

- Fase 5 completada.
- Servicios REST de catálogo y compras operativos.

#### 3. Acciones Específicas

- **AGREGAR:**
  - Feature `features/catalog/`:
    - **Domain:** `Product`, `GetCatalogUseCase`.
    - **Data:** `ProductModel`, `CatalogRemoteDataSource`, `CatalogRepositoryImpl`.
    - **Presentation:** `CatalogBloc`, `CatalogPage` (usando `GridView.builder` con scroll vertical adaptativo y pull-to-refresh), `ProductDetailPage`.
  - Feature `features/purchase/`:
    - **Domain:** `TransactionResult`, `ExecutePurchaseUseCase`, `VerifyTransactionStatusUseCase`.
    - **Data:** `PurchaseRequestModel`, `PurchaseRemoteDataSource`, `PurchaseRepositoryImpl`.
    - **Presentation:** `PurchaseBloc`, `CheckoutPage`, `TransactionResultPage`.
    - **Widget `AntiDoubleClickButton`:**
      - Bloqueo de interacción inmediata tras la primera pulsación.
      - Disparo de clave de idempotencia UUID generada en el dispositivo antes de enviar la petición.
      - Manejo visual de timeout: si se agota el tiempo de espera, la UI muestra estado _"Verificando resultado"_ y consulta el estatus sin duplicar el cobro.
  - Feature `features/history/`:
    - **Domain:** `PurchaseRecord`, `GetSuccessfulHistoryUseCase`.
    - **Data:** `HistoryRemoteDataSource`, `HistoryRepositoryImpl`.
    - **Presentation:** `HistoryBloc`, `HistoryPage` (usando `ListView.separated` con paginación infinita / lazy loading).
  - Pruebas unitarias de los tres nuevos BLoCs y casos de uso con cobertura >= 80%.
- **MODIFICAR:**
  - Navegación principal en `app.dart` para enlazar Catálogo, Historial y Perfil/Cerrar Sesión mediante un `BottomNavigationBar` o `Drawer` responsivo.
- **ELIMINAR:**
  - Prohibir bloqueos del hilo principal (UI thread) durante la serialización de catálogos grandes; utilizar `compute` o parseo asíncrono si el catálogo supera 500 elementos.

#### 4. Criterios de Verificación con SonarQube

- SonarScanner Mobile con reporte de cobertura `lcov.info` actualizado.
- Cero issues de complejidad ciclomática alta en los widgets.
- Cero violaciones de las guías de estilo de Dart.

#### 5. Comprobación del Programador Senior (Profesor)

- **Prueba 1:** Navegación fluida por el catálogo y verificación de adaptación en pantallas pequeñas y grandes.
- **Prueba 2:** Ejecutar compra con PIN y validar la respuesta exitosa.
- **Prueba 3:** Abrir el historial en Flutter y comparar los montos y fechas contra el historial de la web para constatar consistencia absoluta.

---

### FASE 8: Integración de Pruebas Automatizadas y Validación Global SonarQube

#### 1. Objetivo y Alcance

Consolidar el ecosistema de pruebas automatizadas en los 3 proyectos (Backend, Web y Móvil) y ejecutar un análisis estático global para certificar que todo el código cumple con los estándares empresariales exigidos por el profesor.

#### 2. Prerrequisitos

- Todas las fases funcionales (0 a 7) concluidas.

#### 3. Acciones Específicas

- **AGREGAR:**
  - Pruebas de integración en Backend (`src/test/java/.../IntegracionE2ETest.java`):
    - Flujo completo: Login -> 2FA -> Consulta Catálogo -> Pago -> Historial.
  - Pruebas de integración en Web y Mobile con mocking de servicios REST para validar manejo de errores 400, 401, 403, 409, 500 y timeouts.
  - Generación de reportes de cobertura consolidados:
    - Backend: `build/reports/jacoco/test/jacocoTestReport.xml`.
    - Web: `coverage/lcov.info`.
    - Mobile: `coverage/lcov.info`.
- **MODIFICAR:**
  - Scripts en `package.json` y `build.gradle` para permitir la ejecución de auditoría en un solo paso.
- **ELIMINAR:**
  - Código comentado, importaciones no utilizadas, variables huérfanas y pruebas marcadas con `@Disabled` o `skip`.

#### 4. Criterios de Verificación con SonarQube

- Ejecutar el análisis en los 3 proyectos:
  1. `core-project` (Backend Java) -> **PASSED** (Cobertura >= 80%).
  2. `ecommerce-web` (React TS) -> **PASSED** (Cobertura >= 80%).
  3. `ecommerce-mobile` (Flutter Dart) -> **PASSED** (Cobertura >= 80%).
- 0 Vulnerabilidades de seguridad OWASP Top 10 y Mobile Top 10.
- Cero deuda técnica crítica.

#### 5. Comprobación del Programador Senior (Profesor)

- El profesor inspeccionará los 3 paneles de SonarQube en `http://localhost:9000` y confirmará que el Quality Gate está aprobado en su totalidad sin excepciones.

---

### FASE 9: Ensayo y Demostración del Escenario Práctico de Evaluación Final

#### 1. Objetivo y Alcance

Ejecutar la lista de verificación paso a paso correspondiente al **Escenario Práctico de Evaluación** oficial (Sección 10 del requerimiento), garantizando que no se presenten fallos durante la presentación presencial con el profesor.

#### 2. Guía de Ejecución Paso a Paso del Escenario

```text
[PASO 1] Abrir la aplicación móvil Flutter.
[PASO 2] Iniciar sesión con usuario y contraseña válidos.
[PASO 3] Completar el segundo factor de autenticación (2FA) ingresando el código recibido por correo.
[PASO 4] Acceder al catálogo de productos y visualizar categorías y precios actualizados.
[PASO 5] Seleccionar un producto y consultar su pantalla de detalle.
[PASO 6] Ejecutar una compra ingresando el PIN transaccional.
[PASO 7] Visualizar la pantalla de confirmación con el resultado real de Gesto Pago.
[PASO 8] Consultar el historial en la app móvil y verificar que la compra aparece en estado EXITOSA con fecha y referencia.
[PASO 9] Mantener abierta la sesión en la aplicación móvil Flutter.
[PASO 10] Abrir la aplicación Web en el navegador e intentar iniciar sesión con el mismo usuario.
[PASO 11] Comprobar que la Web detecta la sesión activa en el móvil y muestra el diálogo modal de advertencia (HTTP 409).
[PASO 12] En la Web, presionar el botón para finalizar la sesión anterior y proceder a iniciar sesión.
[PASO 13] Ingresar el código 2FA en la Web y completar el acceso.
[PASO 14] Regresar a la app móvil e intentar realizar cualquier acción (ej. navegar al catálogo); comprobar que el servidor rechaza la petición con 401 y la app redirige a la pantalla de login informando que la sesión fue cerrada desde otro dispositivo.
[PASO 15] En la Web, intentar realizar una compra presionando intencionalmente doble clic de forma rápida sobre el botón de compra; comprobar que el botón se deshabilita y solo se procesa una única transacción.
[PASO 16] Simular una interrupción de conexión (desconectar red) durante una petición y verificar que la aplicación muestra el error amigable sin colapsar ni cerrarse.
[PASO 17] Intentar acceder a una URL protegida en la Web (`/historial`) sin estar autenticado; verificar que el AuthGuard redirige inmediatamente a `/login`.
[PASO 18] Simular un token expirado y comprobar que el sistema gestiona la expiración de manera segura.
[PASO 19] Verificar que ni en la consola del navegador ni en los logs de Flutter se imprimen contraseñas, tokens o números de PIN.
[PASO 20] Abrir simultáneamente el catálogo e historial en Flutter y Web y comprobar que la información es 100% consistente.
```

#### 3. Criterio de Aprobación Final

- Demostración 100% exitosa frente al profesor sin interrupciones, validando la solidez de la arquitectura y la integridad del sistema comercial.

---

## 5. Inventario de Endpoints y Contratos de Integración

Este inventario documenta los contratos formales que consumen y exponen las aplicaciones Web y Móvil a través del backend integrador con Gesto Pago:

### 5.1. Módulo de Autenticación, 2FA y Sesiones

| Endpoint                     | Método | Autenticación Requerida | Request Body                                                              | Códigos HTTP                                                                                                    | Propósito                                                                      |
| :--------------------------- | :----- | :---------------------- | :------------------------------------------------------------------------ | :-------------------------------------------------------------------------------------------------------------- | :----------------------------------------------------------------------------- |
| `/auth/login`                | `POST` | Pública                 | `{"correo": "string", "password": "string", "plataforma": "WEB\|MOBILE"}` | `200 OK` (Pre-Auth), `401 Unauthorized`, `409 Conflict` (Sesión activa previa)                                  | Validación de credenciales de usuario y emisión de pre-token 2FA.              |
| `/auth/2fa/validar`          | `POST` | Pre-Auth Token (Bearer) | `{"codigo": "123456"}`                                                    | `200 OK` (JWT Final), `400 Bad Request` (Código inválido/expirado), `429 Too Many Requests` (Intentos agotados) | Validación del segundo factor y activación de la sesión activa en BD.          |
| `/auth/2fa/reenviar`         | `POST` | Pre-Auth Token (Bearer) | `{}`                                                                      | `200 OK`, `429 Too Many Requests`                                                                               | Generación y reenvío de un nuevo código OTP por correo.                        |
| `/auth/forzar-cierre-sesion` | `POST` | Pública / Pre-Auth      | `{"correo": "string", "password": "string", "plataforma": "WEB\|MOBILE"}` | `200 OK`, `401 Unauthorized`                                                                                    | Revocación en base de datos de la sesión anterior para permitir nuevo ingreso. |
| `/auth/logout`               | `POST` | Bearer Token (JWT)      | `{}`                                                                      | `200 OK`, `401 Unauthorized`                                                                                    | Inactivación de la sesión activa y descarte del token.                         |

### 5.2. Módulo de Catálogo de Productos (Gesto Pago Mongo Cache)

| Endpoint                     | Método | Autenticación Requerida | Request / Query Params | Códigos HTTP                           | Propósito                                                                                          |
| :--------------------------- | :----- | :---------------------- | :--------------------- | :------------------------------------- | :------------------------------------------------------------------------------------------------- |
| `/api/v1/productos/catalogo` | `GET`  | Bearer Token (JWT)      | Ninguno                | `200 OK`, `404 Not Found`, `500 Error` | Retorna el catálogo completo sincronizado desde Gesto Pago con IDs, nombres, precios y categorías. |

### 5.3. Módulo de Procesamiento de Compras e Idempotencia

| Endpoint                    | Método | Autenticación Requerida | Request Body                                                                                                            | Códigos HTTP                                                                                        | Propósito                                                                          |
| :-------------------------- | :----- | :---------------------- | :---------------------------------------------------------------------------------------------------------------------- | :-------------------------------------------------------------------------------------------------- | :--------------------------------------------------------------------------------- |
| `/pagos-servicios`          | `POST` | Bearer Token (JWT)      | `{"cuentaId": 1, "idDocumento": "UUID", "idProducto": 101, "monto": 100.00, "pin": "1234", "referencia": "5512345678"}` | `200 OK` (Exitosa), `202 Accepted` (En proceso/Incierta), `422 Unprocessable` (Rechazada/Reversada) | Ejecución transaccional protegida con clave de idempotencia (`idDocumento`) y PIN. |
| `/pagos-servicios/consulta` | `POST` | Bearer Token (JWT)      | `{"idDocumento": "UUID", "cuentaId": 1}`                                                                                | `200 OK`, `404 Not Found`                                                                           | Verificación del estatus real de una transacción en caso de timeout de red.        |

### 5.4. Módulo de Historial de Compras

| Endpoint                    | Método | Autenticación Requerida | Request / Query Params | Códigos HTTP                 | Propósito                                                                                                  |
| :-------------------------- | :----- | :---------------------- | :--------------------- | :--------------------------- | :--------------------------------------------------------------------------------------------------------- |
| `/api/v1/historial/compras` | `GET`  | Bearer Token (JWT)      | `?page=0&size=10`      | `200 OK`, `401 Unauthorized` | Listado paginado exclusivo de transacciones exitosas del usuario autenticado en orden cronológico inverso. |
