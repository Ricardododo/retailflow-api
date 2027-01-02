# Auditoría global de arquitectura y código — RetailFlow API

- **Issue:** ISSUE 47 (GitHub #51) — Auditoría global de arquitectura y código
- **Épica:** EPIC 07 — Calidad y validación final (GitHub #50)
- **Milestone:** 04 - Calidad y entrega
- **Fecha:** 2027-01-02
- **Rama auditada:** `develop` (commit base `648e1e8`)
- **Entorno:** Java 21, Spring Boot 4.1.1, Maven Wrapper, PostgreSQL 17 (`retailflow-postgres`, puerto host 5433)
- **Alcance:** MVP completo (catálogo: productos y categorías; inventario; clientes; pedidos), incluidas capas `domain`, `application`, `infrastructure`, migraciones Flyway V1–V6, contratos OpenAPI, configuración, dependencias y pruebas existentes.

## 1. Resumen ejecutivo

La arquitectura hexagonal pragmática se cumple en dirección de dependencias: el dominio no depende de Spring, JPA, Jakarta, HTTP ni infraestructura; los servicios de aplicación dependen de puertos y modelos de dominio; los adaptadores implementan los puertos; los controladores delegan en puertos de entrada y usan DTOs/mappers; las migraciones y la persistencia aplican aislamiento por `companyId`; y la transacción de pedidos es atómica con rollback y bloqueo pesimista de inventario.

La auditoría identificó **0 hallazgos CRITICAL, 0 HIGH, 3 MEDIUM y 2 LOW**, todos corregidos y verificados con pruebas, además de observaciones no bloqueantes LOW documentadas sin ampliar el alcance.

| Severidad | Hallazgos | Corregidos | Observaciones no bloqueantes |
| --- | ---: | ---: | ---: |
| CRITICAL | 0 | 0 | 0 |
| HIGH | 0 | 0 | 0 |
| MEDIUM | 3 | 3 | 0 |
| LOW | 2 | 2 | 8 |

Resultado de verificación final: `.\mvnw.cmd clean verify` → **BUILD SUCCESS**, 370 tests, 0 failures, 0 errors, 0 skipped, con PostgreSQL disponible antes y después de la Issue.

## 2. Metodología

1. Inspección estática de todo `src/main/java` (108 fuentes), paquetes, dependencias entre capas e imports de `domain`, `application` e `infrastructure`.
2. Revisión de controladores, DTOs, mappers web y `GlobalExceptionHandler`.
3. Revisión de entidades JPA, repositorios Spring Data, adaptadores y mappers de persistencia.
4. Revisión de migraciones Flyway V1–V6 y de las restricciones de integridad y tenant-scoped.
5. Revisión de los cinco contratos OpenAPI frente a controladores, DTOs y respuestas reales.
6. Revisión de `pom.xml`, propiedades de aplicación, perfiles y ausencia de secretos versionados.
7. Revisión de las pruebas existentes (dominio, servicios, persistencia, integración web y contrato OpenAPI).
8. Sondeos temporales con `MockMvc` para reproducir defectos demostrables antes de corregirlos (no quedan pruebas temporales en el repositorio).
9. Ejecución de `.\mvnw.cmd clean verify` al inicio (línea base, BUILD SUCCESS con PostgreSQL activo) y al final tras las correcciones.
10. Clasificación de hallazgos con archivo/clase/método, evidencia, impacto y recomendación.

## 3. Verificación por área

### 3.1 Reglas de dependencia y dominio

- `src/main/java/com/retailflow/domain`: imports únicamente `java.*` y `com.retailflow.domain.*`; sin Spring, JPA, Jakarta, HTTP ni clases de infraestructura.
- `src/main/java/com/retailflow/application`: sin imports de `com.retailflow.infrastructure`; los servicios dependen de puertos (`ProductRepositoryPort`, `CategoryRepositoryPort`, `CustomerRepositoryPort`, `OrderRepositoryPort`, `InventoryRepositoryPort`) y modelos de dominio.
- `src/main/java/com/retailflow/infrastructure`: adaptadores web y de persistencia implementan o invocan puertos de las capas internas; configuración técnica en `infrastructure.config`.
- El escaneo de todas las fuentes Java no detectó ningún otro desajuste entre paquete declarado y ruta, aparte de F-03.

### 3.2 Controladores, DTOs, mappers y errores

- `ProductController`, `CategoryController`, `CustomerController`, `InventoryController` y `OrderController` inyectan exclusivamente puertos de entrada (`application.port.in`), delegan la lógica y devuelven DTOs mediante mappers estáticos (`*WebMapper`). No exponen entidades JPA ni importan persistencia.
- `ErrorResponse(status, code, message)` es homogéneo en todos los módulos. `GlobalExceptionHandler` mapea excepciones de aplicación a 400/404/409 y errores de validación/entrada a 400; los errores de framework corregidos se mapean a 404/405/415 (F-01).
- Los DTOs de entrada aplican validación Jakarta (`@NotBlank`, `@Size`, `@NotNull`, `@Min`, `@DecimalMin`, `@Digits`, `@Email`, `@Pattern`, `@AssertTrue`) y sus schemas OpenAPI declaran `additionalProperties: false` (F-02, F-04).

### 3.3 Persistencia y migraciones Flyway V1–V6

- Entidades JPA con mapeo explícito; adaptadores `save` mapean entidad y usan repositorios Spring Data; `OrderMapper.toDomain` reconstruye el agregado y recalcula importes desde `unitPrice`/`quantity` coherentemente con `NUMERIC(19,2)`.
- `spring.jpa.hibernate.ddl-auto=none`; el esquema lo gestionan las migraciones Flyway.
- Restricciones revisadas:
  - V1: `products` con `NUMERIC(19,2)`, `CHECK` de precio no negativo y SKU/nombre no vacíos, `UNIQUE(company_id, sku)`.
  - V2: `categories` con `UNIQUE(company_id, name)` y nombre no vacío.
  - V3: `products.category_id` con FK compuesta `(company_id, category_id)` a `categories(company_id, id)`.
  - V4: `inventories` con `UNIQUE(company_id, product_id)`, FK compuesta a `products(company_id, id)` y `CHECK(quantity >= 0)`; `stock_movements` con FK compuesta, checks de tipo/cambio/stock resultante e índice `(company_id, product_id, occurred_at)`.
  - V5: `customers` con checks de nombre/email/phone no vacíos y formato de email.
  - V6: `orders` con `UNIQUE(company_id, id)`, FK compuesta `(company_id, customer_id)` a `customers(company_id, id)` y check de total no negativo; `order_lines` con `UNIQUE(company_id, order_id, line_index)`, FKs compuestas a `orders(company_id, id)` y `products(company_id, id)`, checks de índice/cantidad/importes e índices `orders(company_id)` y `order_lines(order_id)`.
- No se encontraron accesos por identificador sin `companyId` en adaptadores y repositorios; las relaciones y unicidades relevantes son tenant-scoped.

### 3.4 Transaccionalidad e inventario-pedidos

- `InventoryService.registerInbound`, `registerOutbound` y `registerStockAdjustment` son `@Transactional` y usan `findByCompanyIdAndProductIdForUpdate` con `@Lock(PESSIMISTIC_WRITE)` en `InventoryJpaRepository`; guardan inventario y movimiento en la misma transacción.
- `OrderService.registerOrder` es `@Transactional`: valida cliente y productos por `companyId`, agrega cantidades por producto (`LinkedHashMap`) para validar stock acumulado, construye el pedido y ejecuta los movimientos de salida por línea dentro de la misma transacción; cualquier fallo (stock insuficiente, producto/cliente inexistente, error de persistencia) revierte toda la operación, sin descuentos parciales.
- `InventoryService.registerOutbound` vuelve a comprobar stock bajo el bloqueo pesimista, protegiendo contra carreras entre la validación previa y el descuento.
- Riesgo residual documentado en O-05 (posible deadlock en pedidos multilínea con orden invertido de productos), no reproducido en pruebas.

### 3.5 Contratos OpenAPI

- Los cinco YAML (`products-api.yaml`, `categories-api.yaml`, `inventory-api.yaml`, `customers-api.yaml`, `orders-api.yaml`) definen endpoints, cabecera `X-Company-Id`, schemas de request/response y códigos principales coherentes con controladores y DTOs.
- Existen pruebas automatizadas de contrato basadas en los YAML para clientes (`CustomerOpenApiContractTest`), inventario (`InventoryOpenApiContractTest`) y pedidos (`OrderOpenApiContractTest`). Los contratos de productos y categorías se revisaron manualmente frente a controladores, DTOs y pruebas de integración web; no tienen prueba automatizada de carga del YAML (documentado en O-08).
- Desajustes demostrados corregidos: `multipleOf: 0.01` no aplicado en entrada de producto (F-02), `additionalProperties: false` no aplicado por Jackson (F-04) y `occurredAt` sin offset RFC 3339 (F-05).

### 3.6 Configuración, perfiles, dependencias y secretos

- `pom.xml`: Java 21, Spring Boot 4.1.1; dependencias `validation`, `webmvc`, `validation-test`, `webmvc-test`, `data-jpa`, `postgresql` runtime, `flyway` + `flyway-database-postgresql` y `springdoc-openapi-starter-webmvc-ui` 3.2.0; sin dependencias no justificadas.
- `application.properties`: `spring.jpa.hibernate.ddl-auto=none`, `spring.flyway.enabled=true`, `spring.jpa.open-in-view=false`, `spring.profiles.default=dev`, importación opcional de `.env`, Swagger UI con los cinco contratos.
- `application-prod.properties`: `ddl-auto=none`, `open-in-view=false`, Flyway activado y datasource mediante variables externas (`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`).
- Secretos: `.env` está ignorado por `.gitignore` y no está versionado ni fue leído; `git ls-files` no contiene `.env`, claves ni certificados. Solo `.env.example` (placeholders) está versionado.
- No se modificaron `compose.yaml` ni `src/main/resources/application-dev.properties` (cambios locales preexistentes preservados).

## 4. Hallazgos y correcciones

### F-01 — MEDIUM — Errores de cliente de Spring MVC devueltos como HTTP 500

- **Ubicación:** `src/main/java/com/retailflow/infrastructure/adapter/in/web/GlobalExceptionHandler.java`, método `handleUnexpectedError`.
- **Evidencia:** `@ExceptionHandler(Exception.class)` capturaba excepciones de framework antes de su resolución estándar. Sondeos con `MockMvc`:
  - `GET /api/v1/does-not-exist` → `500 {"status":500,"code":"INTERNAL_SERVER_ERROR",...}` en lugar de 404.
  - `DELETE /api/v1/products/{id}` (método no soportado) → 500 en lugar de 405.
  - `POST /api/v1/products` con `Content-Type: text/plain` → 500 en lugar de 415 (`HttpMediaTypeNotSupportedException`).
- **Impacto:** semántica HTTP incorrecta, errores de cliente contabilizados como fallos de servidor, ruido en monitorización y contratos incumplidos.
- **Corrección:** nuevos handlers en `GlobalExceptionHandler`:
  - `handleNoResourceFound` (`NoResourceFoundException`) → 404 `NOT_FOUND`.
  - `handleMethodNotSupported` (`HttpRequestMethodNotSupportedException`) → 405 `METHOD_NOT_ALLOWED`.
  - `handleMediaTypeNotSupported` (`HttpMediaTypeNotSupportedException`) → 415 `UNSUPPORTED_MEDIA_TYPE`.
- **Pruebas:** `GlobalExceptionHandlerTest` (mapeo unitario) y `HttpErrorHandlingIntegrationTest` (comportamiento HTTP real con `MockMvc`).
- **Estado:** corregido y verificado.

### F-02 — MEDIUM — Escala decimal de precio no validada frente al contrato y a la base de datos

- **Ubicación:** `src/main/java/com/retailflow/infrastructure/adapter/in/web/dto/CreateProductRequest.java` y `UpdateProductRequest.java` (campo `price`).
- **Evidencia:** el contrato `products-api.yaml` declara `price` con `multipleOf: 0.01` y la migración V1 lo almacena como `NUMERIC(19,2)`, pero solo existía `@DecimalMin("0.00")`. Sondeo: `POST /api/v1/products` con `"price": 10.999` devolvió `201` con `price: 10.999` en la respuesta, mientras la base de datos almacenó `11.00` y un `GET` posterior devolvió `11.00`; además, valores con más de 17 dígitos enteros provocarían error de base de datos (500) en lugar de 400.
- **Impacto:** respuestas inconsistentes entre creación y consulta, incumplimiento de contrato y riesgo de error 500 por entrada inválida.
- **Corrección:** añadida `@Digits(integer = 17, fraction = 2)` a `price` en ambos DTOs.
- **Pruebas:** `ProductControllerIntegrationTest.shouldReturnBadRequestWhenCreatingProductWithMoreThanTwoPriceDecimals` y `shouldReturnBadRequestWhenUpdatingProductWithMoreThanTwoPriceDecimals`.
- **Estado:** corregido y verificado.

### F-03 — LOW — `ProductController` declarado en paquete incorrecto

- **Ubicación:** `src/main/java/com/retailflow/infrastructure/adapter/in/web/ProductController.java`.
- **Evidencia:** el archivo residía en `com.retailflow.infrastructure.adapter.in.web` pero declaraba `package com.retailflow.infrastructure.adapter.in.web.dto;`, a diferencia de los otros cuatro controladores (`...web`). Las pruebas existentes no referenciaban la clase directamente, por lo que el desajuste no se detectaba.
- **Impacto:** estructura de paquetes incoherente con la arquitectura documentada y con el resto de módulos; riesgo para herramientas, reflexión y mantenimiento.
- **Corrección:** paquete corregido a `com.retailflow.infrastructure.adapter.in.web` e imports explícitos de los DTOs/mappers web.
- **Pruebas:** `WebPackageStructureTest.productControllerShouldResideInWebAdapterPackage`.
- **Estado:** corregido y verificado.

### F-04 — LOW — Propiedades JSON desconocidas aceptadas pese a `additionalProperties: false`

- **Ubicación:** configuración Jackson en `src/main/resources/application.properties`; DTOs de entrada web.
- **Evidencia:** todos los request schemas OpenAPI declaran `additionalProperties: false`, pero un sondeo `POST /api/v1/products` con `"unexpectedProperty": true` devolvió `201` (la propiedad se ignoraba silenciosamente).
- **Impacto:** divergencia contrato-implementación y errores tipográficos del cliente aceptados sin aviso.
- **Corrección:** `spring.jackson.deserialization.fail-on-unknown-properties=true` en `application.properties`; las propiedades desconocidas producen `HttpMessageNotReadableException`, ya mapeada a 400 `BAD_REQUEST`.
- **Pruebas:** `ProductControllerIntegrationTest.shouldReturnBadRequestWhenRequestContainsUnknownProperty`; el resto de la suite completa confirma que las peticiones válidas no se ven afectadas.
- **Estado:** corregido y verificado.

### F-05 — MEDIUM — `occurredAt` serializado sin offset pese a `format: date-time`

- **Ubicación:** `src/main/java/com/retailflow/infrastructure/adapter/in/web/dto/InventoryWebMapper.java` (`toStockMovementResponse`) y `StockMovementResponse.java`.
- **Evidencia:** `inventory-api.yaml` declara `occurredAt` con `format: date-time` (RFC 3339, ejemplos con `Z`), pero el DTO usaba `LocalDateTime`, que Jackson serializa sin offset de zona (`2027-01-02T13:20:30`).
- **Impacto:** clientes estrictos que validan RFC 3339 pueden rechazar la respuesta; ambigüedad de zona horaria.
- **Corrección:** `StockMovementResponse.occurredAt` pasa a `Instant`; `InventoryWebMapper` convierte el `LocalDateTime` persistido usando la zona del sistema a instante UTC (serializado con `Z`). Dominio y persistencia mantienen `LocalDateTime` sin cambios.
- **Pruebas:** `InventoryControllerIntegrationTest.shouldRegisterInboundStock` valida el patrón RFC 3339 con sufijo `Z`.
- **Estado:** corregido y verificado.

## 5. Observaciones no bloqueantes (sin ampliar alcance)

### O-01 — LOW — Registro de beans de servicio inconsistente entre módulos

- **Ubicación:** `ProductService` y `CategoryService` usan `@Service`; `CustomerService`, `InventoryService` y `OrderService` se registran en `infrastructure.config.*ServiceConfiguration` con `@Bean` + `@ConditionalOnBean`.
- **Evidencia:** `CustomerServiceConfiguration`, `InventoryServiceConfiguration`, `OrderServiceConfiguration`.
- **Impacto:** divergencia de patrón; `@ConditionalOnBean` en clases de configuración de usuario depende del orden de registro de definiciones y es más frágil que `@Service` o configuración explícita. No se reprodujo fallo.
- **Recomendación:** unificar el mecanismo de registro en una tarea de refactorización posterior; no se modificó por ser cambio cosmético/estructural sin defecto funcional demostrado.

### O-02 — LOW — Ubicación de `InventoryRepositoryPort` divergente

- **Ubicación:** `src/main/java/com/retailflow/domain/port/out/InventoryRepositoryPort.java` frente a `application.port.out` para el resto de repositorios.
- **Evidencia:** los servicios de inventario importan `domain.port.out.InventoryRepositoryPort`; la dirección de dependencias es válida y no filtra infraestructura.
- **Impacto:** inconsistencia organizativa y de convención entre módulos.
- **Recomendación:** moverlo a `application.port.out` o documentar formalmente la excepción; no se realizó para evitar refactorización cosmética.

### O-03 — LOW — Excepciones de aplicación heredan de `IllegalArgumentException`

- **Ubicación:** `src/main/java/com/retailflow/application/exception/*`.
- **Evidencia:** las diez excepciones extienden `IllegalArgumentException`; `GlobalExceptionHandler` tiene handlers específicos para todas las excepciones lanzadas actualmente y un handler genérico `IllegalArgumentException` → 400 `BAD_REQUEST`.
- **Impacto:** una futura excepción de aplicación sin handler específico se mapearía a 400 genérico en lugar de un código propio.
- **Recomendación:** mantener handlers específicos y considerar una excepción base de aplicación; comportamiento actual verificado por pruebas.

### O-04 — LOW — Ausencia de logging en el manejo de errores inesperados

- **Ubicación:** `GlobalExceptionHandler.handleUnexpectedError`.
- **Evidencia:** no existe uso de logger en `src/main/java`; el 500 devuelve mensaje genérico sin registrar traza.
- **Impacto:** dificultad de diagnóstico de fallos inesperados.
- **Recomendación:** añadir logger SLF4J con traza en el handler catch-all; no se modificó porque no altera el comportamiento funcional auditado.

### O-05 — LOW — Riesgo potencial de deadlock en pedidos multilínea

- **Ubicación:** `OrderService.registerOrder` y `InventoryService.registerOutbound`.
- **Evidencia:** el pedido bloquea filas de inventario en el orden de las líneas recibidas dentro de una transacción; dos pedidos concurrentes con los mismos productos en orden invertido podrían provocar deadlock (PostgreSQL abortaría una transacción, con rollback completo y sin descuentos parciales).
- **Impacto:** fallo puntual de una petición concurrente, no corrupción de datos.
- **Recomendación:** ordenar las líneas por `productId` antes de los movimientos de salida o contemplar reintento ante deadlock, con prueba de concurrencia específica; queda como observación no bloqueante.

### O-06 — LOW — Nombres totalmente cualificados en `OrderWebMapper`

- **Ubicación:** `OrderWebMapper.toLineRequests`.
- **Evidencia:** usa `com.retailflow.application.port.in.OrderLineRequest` cualificado por colisión de nombre con el DTO web `OrderLineRequest`.
- **Impacto:** menor legibilidad.
- **Recomendación:** renombrar el comando de aplicación (p. ej. `OrderLineCommand`) en una tarea futura.

### O-07 — LOW — Documentación existente desactualizada

- **Ubicación:** `docs/architecture/hexagonal-architecture.md` y `docs/testing/testing-conventions.md`.
- **Evidencia:** la guía de arquitectura menciona paquetes `domain.exception`/`domain.service` no existentes y una sección "Current Scope" de fase inicial; la guía de pruebas indica que las pruebas de negocio y PostgreSQL están fuera de alcance, cuando existen suites completas (370 tests). `README.md` también queda desactualizado respecto al MVP.
- **Impacto:** documentación engañosa para nuevos colaboradores.
- **Recomendación:** actualizar en la fase de documentación (EPIC 08), fuera del alcance de esta Issue.

### O-08 — LOW — Cobertura y plantilla de entorno

- **Evidencia:** `pom.xml` no incluye plugin de cobertura (JaCoCo); la sección de producción de `.env.example` no incluye placeholder de `DB_PASSWORD`, variable requerida por `application-prod.properties`; los contratos `products-api.yaml` y `categories-api.yaml` no tienen prueba automatizada de contrato YAML equivalente a la de clientes/inventario/pedidos.
- **Impacto:** medición de cobertura y verificación automatizada de dos contratos pendientes; posible confusión al configurar producción.
- **Recomendación:** incorporar cobertura y pruebas de contrato faltantes en ISSUE 49 y completar la plantilla de variables en la fase de configuración/entrega (EPIC 09); no se modificaron para no adelantar trabajo de otras Issues.

## 6. Pruebas y verificación ejecutadas

- Línea base inicial (antes de cambios), PostgreSQL 17 activo en `localhost:5433`: `.\mvnw.cmd clean verify` → **BUILD SUCCESS**.
- Pruebas dirigidas tras correcciones:
  - `GlobalExceptionHandlerTest`: 9 tests.
  - `HttpErrorHandlingIntegrationTest`: 3 tests (404 ruta desconocida, 405 método no soportado, 415 media type no soportado).
  - `ProductControllerIntegrationTest`: 25 tests (incluye precio con escala inválida en POST/PUT y propiedad desconocida).
  - `WebPackageStructureTest`: 1 test.
  - `InventoryControllerIntegrationTest`: 18 tests (incluye formato RFC 3339 de `occurredAt`).
- Verificación final completa: `.\mvnw.cmd clean verify` con PostgreSQL disponible → **BUILD SUCCESS**, **370 tests**, **0 failures**, **0 errors**, **0 skipped**; Flyway V1–V6 aplicadas.

## 7. Criterios de aceptación

| # | Criterio | Resultado | Evidencia |
| --- | --- | --- | --- |
| 1 | Informe de auditoría con alcance, metodología, fecha y evidencia concreta | PASS | Este documento, secciones 1–6 |
| 2 | Reglas de dependencia hexagonal en `domain`, `application`, `infrastructure` | PASS | Escaneo de imports sin violaciones; secciones 3.1 y 4 (F-03) |
| 3 | Dominio sin Spring, JPA, HTTP ni infraestructura | PASS | Imports de `domain` solo `java.*` y `com.retailflow.domain.*`; sección 3.1 |
| 4 | Servicios de aplicación dependen de puertos y modelos de dominio | PASS | Constructores de servicios; sin imports de infraestructura; sección 3.1 |
| 5 | Controladores delegan en casos de uso, usan DTOs/mappers, sin entidades JPA ni lógica | PASS | Revisión de 5 controladores; `ProductController` corregido a paquete `...web`; sección 3.2 |
| 6 | Consistencia de patrones entre módulos (excepciones, `ErrorResponse`, handler, configuración, mappers) | PASS | Sección 3.2; observaciones O-01/O-03 documentadas |
| 7 | Revisión Flyway V1–V6, integridad, claves compuestas y relaciones tenant-scoped | PASS | Sección 3.3 |
| 8 | Gestión transaccional y consistencia inventario-pedidos | PASS | Sección 3.4; riesgo O-05 documentado |
| 9 | Contratos OpenAPI y correspondencia con controladores, DTOs y respuestas | PASS | Sección 3.5; F-02, F-04, F-05 corregidos y probados |
| 10 | Configuración, perfiles, dependencias y ausencia de secretos versionados | PASS | Sección 3.6; `.env` no leído ni versionado |
| 11 | Hallazgos clasificados por severidad con archivo/clase/método, evidencia y recomendación | PASS | Secciones 4 y 5 |
| 12 | Defectos demostrados corregidos y verificados con pruebas; mejoras opcionales documentadas | PASS | F-01 a F-05 corregidos; O-01 a O-08 documentadas sin ampliar alcance |
| 13 | `.\mvnw.cmd clean verify` final con `BUILD SUCCESS`, 0 failures, 0 errors, 0 skipped | PASS | 370 tests, resultado final en sección 6 |
