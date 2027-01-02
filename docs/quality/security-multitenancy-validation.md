# Validación de seguridad y aislamiento multitenant — RetailFlow API

- **Issue:** ISSUE 48 (GitHub #52) — Validación de seguridad y aislamiento multitenant
- **Épica:** EPIC 07 — Calidad y validación final (GitHub #50)
- **Milestone:** 04 - Calidad y entrega
- **Fecha:** 2027-01-02
- **Rama auditada:** `develop` (commit base `f150cbc`)
- **Entorno:** Java 21, Spring Boot 4.1.1, Maven Wrapper, PostgreSQL 17 (`retailflow-postgres`, puerto host 5433)
- **Alcance:** revisión de seguridad y aislamiento por `companyId` en productos, categorías, inventario, clientes y pedidos; consultas y mutaciones tenant-scoped; restricciones Flyway V1–V6; validación de cabecera `X-Company-Id`, UUID, JSON, campos, cantidades y precios; respuestas de error; consultas parametrizadas; configuración y secretos; integridad transaccional; pruebas automatizadas y riesgos residuales.
- **Fuera de alcance (respetado):** autenticación, autorización, JWT/OAuth, RBAC, API keys, rate limiting, WAF, nuevas funcionalidades de negocio, cambio del mecanismo `X-Company-Id`/`companyId`, documentación de EPIC 08 y CI/CD de EPIC 09.

## 1. Resumen ejecutivo

La revisión confirma que las operaciones de negocio de los cinco módulos del MVP filtran y propagan `companyId` tanto en la capa de aplicación como en persistencia. Los accesos cruzados entre empresas devuelven `404` (recurso no encontrado) o `400` cuando una empresa referencia una categoría ajena al crear/actualizar un producto, sin lectura ni modificación de datos ajenos y sin descontar stock ajeno. Las claves foráneas compuestas y restricciones de Flyway impiden asociar entidades de empresas distintas incluso a nivel de base de datos.

La validación de entrada rechaza cabecera ausente/vacía/inválida, UUID inválidos, JSON malformado, propiedades desconocidas, campos obligatorios ausentes, cantidades inválidas y precios fuera de escala con `400`; los errores de negocio usan `404`/`409` y las respuestas `ErrorResponse` contienen únicamente `status`, `code` y `message`, sin stack traces, SQL, rutas internas ni entidades JPA. Las consultas de persistencia son derivadas o JPQL con parámetros nombrados; no hay SQL/JPQL concatenado ni acceso a métodos heredados `findById`/`findAll`/`delete*`.

Se identificaron **0 hallazgos CRITICAL, 0 HIGH, 0 MEDIUM y 2 LOW**, ambos corregidos y verificados con pruebas. Se documentan además observaciones no bloqueantes y riesgos residuales aceptados, incluida la ausencia de autenticación fuera del alcance del MVP.

| Severidad | Hallazgos | Corregidos | Observaciones no bloqueantes |
| --- | ---: | ---: | ---: |
| CRITICAL | 0 | 0 | 0 |
| HIGH | 0 | 0 | 0 |
| MEDIUM | 0 | 0 | 0 |
| LOW | 2 | 2 | 7 |

Resultado de verificación final: `.\mvnw.cmd clean verify` → **378 tests, 0 failures, 0 errors, 0 skipped; BUILD SUCCESS** (detalle en la sección 7).

## 2. Metodología

1. Revisión estática de los cinco controladores, DTOs, mappers web y `GlobalExceptionHandler`.
2. Revisión de los servicios de aplicación (`CategoryService`, `ProductService`, `InventoryService`, `CustomerService`, `OrderService`) y de todos los puertos de entrada/salida.
3. Revisión de repositorios Spring Data, entidades JPA, mappers de persistencia y adaptadores de persistencia.
4. Revisión de migraciones Flyway V1–V6: claves primarias, únicos por empresa, checks, claves foráneas compuestas e índices.
5. Revisión de contratos OpenAPI y su correspondencia con validaciones DTO y respuestas reales.
6. Revisión de configuración (`application.properties`, `application-prod.properties`, `.env.example`, `.gitignore`, `pom.xml`) sin leer `.env` ni modificar `compose.yaml` o `src/main/resources/application-dev.properties` locales.
7. Sondeos temporales con `MockMvc` (eliminados del repositorio) para comprobar cabecera vacía/en blanco, UUID inválidos, JSON malformado, propiedades desconocidas, email límite, textos con metacaracteres SQL, `Accept` no soportado, claves JSON duplicadas y carácter NUL.
8. Escaneo estático de consultas dinámicas (`@Query`, `nativeQuery`, `createQuery`, `JdbcTemplate`, `EntityManager`, `PreparedStatement`, `StringBuilder`) y de usos de métodos JPA no tenant-scoped (`findById`, `findAll`, `delete*`).
9. Escaneo de rutas sensibles versionadas (`git ls-files`, historial de nombres) y de patrones de credenciales sobre `HEAD`.
10. Revisión de la suite existente de aislamiento/validación y adición de pruebas unitarias, de persistencia y de integración web para los huecos encontrados.
11. Ejecución de pruebas dirigidas y de `.\mvnw.cmd clean verify` final con PostgreSQL 17 activo.

## 3. Verificación por área

### 3.1 Aislamiento multitenant por módulo

| Módulo | Operaciones | Filtro en aplicación | Filtro en persistencia | Evidencia de acceso cruzado |
| --- | --- | --- | --- | --- |
| Productos | crear, listar, obtener, actualizar, desactivar | `ProductService` usa `companyId` en todas las operaciones; valida categoría con `findByCompanyIdAndId`; valida `companyId` y `productId` nulos | `ProductJpaRepository`: `findByCompanyIdAndId`, `existsByCompanyIdAndSku`, `findAllByCompanyId` | `ProductControllerIntegrationTest` (`shouldIsolateProductsBetweenCompanies`, `shouldNotAllowCompanyToRetrieve/Update/DeactivateAnotherCompanyProduct`, `shouldReturnBadRequestWhenCreatingProductWithAnotherCompanyCategory`); actualización ajena verifica además que el producto original permanece intacto |
| Categorías | crear, listar, obtener, actualizar, desactivar | `CategoryService` usa `companyId` y valida `companyId`/`categoryId` nulos; unicidad por empresa | `CategoryJpaRepository`: `findByCompanyIdAndId`, `existsByCompanyIdAndName`, `existsByCompanyIdAndNameAndIdNot`, `findAllByCompanyId` | `CategoryControllerIntegrationTest` (`shouldNotAllowCompanyToRetrieve/Update/DeactivateAnotherCompanyCategory`, `shouldAllowSameCategoryNameForDifferentCompanies`) |
| Inventario | consultar, inbound, outbound, ajuste, historial | `InventoryService` valida `companyId`/`productId` y que el producto pertenezca a la empresa antes de consultar o mutar; movimientos siempre por empresa y producto | `InventoryJpaRepository`: `findByCompanyIdAndProductId`, `findByCompanyIdAndProductIdForUpdate` (JPQL con `:companyId` y `:productId`); `StockMovementJpaRepository`: `findByCompanyIdAndProductIdOrderByOccurredAtAsc` | `InventoryControllerIntegrationTest.shouldIsolateInventoryBetweenCompanies` (404 `PRODUCT_NOT_FOUND` en las cinco operaciones y stock/historial propios intactos); `InventoryIntegrationTest` verifica además que no se crean filas para la empresa ajena |
| Clientes | registrar, listar, obtener | `CustomerService` valida `companyId`/`customerId` | `CustomerJpaRepository`: `findByCompanyIdAndId`, `findAllByCompanyId` | `CustomerControllerIntegrationTest.shouldIsolateCustomersBetweenCompanies`; `CustomerIntegrationTest` verifica listado y datos persistidos por empresa |
| Pedidos | registrar, obtener, listar | `OrderService` valida `companyId`, obtiene cliente y productos con `companyId`, valida stock con inventario de la empresa y descuenta stock usando el caso de uso tenant-scoped; `companyId` del pedido proviene del contexto, nunca del cuerpo | `OrderJpaRepository`: `findByCompanyIdAndId`, `findAllByCompanyId` con `@EntityGraph(lines)`; líneas asociadas por FK compuesta `(company_id, order_id)` y `(company_id, product_id)` | `OrderControllerIntegrationTest` y `OrderIntegrationTest` (cliente/producto/pedido ajenos devuelven 404 y no crean pedidos ni movimientos); `SecurityMultitenancyIntegrationTest.shouldNotCreateOrderOrDeductStockWhenOrderMixesCompanies` verifica que un pedido mixto (producto propio + producto ajeno) no crea pedido ni descuenta stock propio ni ajeno |

Los intentos de acceso cruzado no distinguen entre un recurso inexistente y uno de otra empresa (`404` con código de recurso no encontrado), evitando enumeración de recursos ajenos. En creación/actualización de producto con categoría ajena se devuelve `400 INVALID_PRODUCT_CATEGORY`, también sin exponer datos de la categoría.

Los códigos de entidad se generan en servidor con `UUID.randomUUID()`; el cliente no puede imponer identificadores ni `companyId` en cuerpos o rutas más allá de la cabecera de tenant. Todas las escrituras mapean el `companyId` del modelo de dominio a la entidad JPA (`*Mapper.toEntity`), sin campos de tenant en DTOs de entrada.

### 3.2 Restricciones Flyway V1–V6

| Migración | Restricciones relevantes | Prueba/evidencia |
| --- | --- | --- |
| V1 productos | `uk_products_company_sku (company_id, sku)`, checks de precio no negativo y SKU/nombre no vacíos | `ProductPersistenceAdapterTest` (`shouldEnforceUniqueSkuWithinCompany`, `shouldAllowSameSkuForDifferentCompanies`) |
| V2 categorías | `uk_categories_company_name (company_id, name)`, check nombre no vacío | `CategoryPersistenceAdapterTest` (`shouldEnforceUniqueNameWithinCompany`, `shouldAllowSameNameForDifferentCompanies`) |
| V3 categoría en producto | `uk_categories_company_id_id (company_id, id)` y FK compuesta `fk_products_company_category (company_id, category_id) → categories(company_id, id)` | `ProductPersistenceAdapterTest.shouldEnforceProductCategoryBelongsToSameCompanyInDatabase` |
| V4 inventario y movimientos | `uk_inventories_company_product (company_id, product_id)`, FK compuesta a `products(company_id, id)` en `inventories` y `stock_movements`, checks de cantidad/resultado y tipo | `InventoryPersistenceAdapterTest` (`shouldEnforceInventoryProductBelongsToSameCompany`, `shouldEnforceStockMovementProductBelongsToSameCompany`, checks de stock y tipo) |
| V5 clientes | checks de nombre/email/teléfono no vacíos y formato de email | `CustomerPersistenceAdapterTest` (`shouldRejectBlankNameInDatabase`, `shouldRejectBlankEmailInDatabase`, `shouldRejectInvalidEmailFormatInDatabase`, `shouldRejectBlankPhoneInDatabase`) |
| V6 pedidos y líneas | `uk_customers_company_id_id`, `uk_orders_company_id_id`, `fk_orders_company_customer (company_id, customer_id) → customers(company_id, id)`, `uk_order_lines_company_order_line_index`, `fk_order_lines_company_order (company_id, order_id) → orders(company_id, id)`, `fk_order_lines_company_product (company_id, product_id) → products(company_id, id)`, checks de importes/cantidades | `OrderPersistenceAdapterTest` (`shouldRejectOrderWithCustomerFromAnotherCompanyInDatabase`, `shouldRejectOrderLineWithProductFromAnotherCompanyInDatabase`, nuevo `shouldRejectOrderLineWithOrderFromAnotherCompanyInDatabase`, checks de cantidad/precio/importe) |

Todas las claves foráneas que relacionan entidades incluyen `company_id`, por lo que PostgreSQL rechaza filas que mezclen empresas aunque se intente insertar directamente por JDBC/JPA.

### 3.3 Validación de entrada y respuestas de error

- `X-Company-Id` ausente, vacía, en blanco o con UUID inválido: `400 BAD_REQUEST` con `ErrorResponse` JSON. Evidencia: pruebas de cabecera ausente/inválida en los cinco módulos + escenarios de `SecurityMultitenancyIntegrationTest` (cabecera ausente, vacía, en blanco e inválida).
- UUID inválido en path o en cuerpo: `400 BAD_REQUEST` (`MethodArgumentTypeMismatchException` / `HttpMessageNotReadableException` manejados por `GlobalExceptionHandler`).
- JSON malformado, cuerpo vacío, tipo incorrecto o propiedad desconocida: `400 BAD_REQUEST`; `spring.jackson.deserialization.fail-on-unknown-properties=true` aplica `additionalProperties: false` de los contratos en todos los módulos y objetos anidados (incluidas líneas de pedido).
- Campos obligatorios, longitudes máximas, formato de email/teléfono, cantidades (`@Min(1)`, ajuste no cero), precio (`@DecimalMin`, `@Digits(integer=17, fraction=2)`) y motivo (`@Size(max=500)`): `400 VALIDATION_ERROR` o `400 BAD_REQUEST` de dominio, sin persistencia parcial.
- Errores de negocio: recursos ausentes/ajenos `404` (`PRODUCT_NOT_FOUND`, `CATEGORY_NOT_FOUND`, `CUSTOMER_NOT_FOUND`, `ORDER_NOT_FOUND`, `INVENTORY_NOT_FOUND`), duplicados `409` (`PRODUCT_SKU_DUPLICATE`, `CATEGORY_NAME_DUPLICATE`), stock insuficiente `409 INSUFFICIENT_STOCK`, operación inválida `400 INVALID_INVENTORY_OPERATION`, categoría inválida `400 INVALID_PRODUCT_CATEGORY`.
- `GlobalExceptionHandler.handleUnexpectedError` devuelve `500 INTERNAL_SERVER_ERROR` con mensaje fijo `An unexpected error occurred`; no propaga excepción, mensaje, stack trace ni clase. `ErrorResponse` solo contiene `status`, `code`, `message`.
- `SecurityMultitenancyIntegrationTest.shouldReturnSafeErrorResponsesForMalformedOrInvalidRequests` valida 13 escenarios de error y comprueba que el JSON tiene exactamente las claves `status`/`code`/`message` y que el cuerpo no contiene `Exception`, `stacktrace`, `trace`, `hibernate`, `org.springframework`, `com.retailflow`, `jdbc`, `postgresql`, `sqlstate`, `select `, `insert into`, `update `, `delete from`, `drop table` ni `table `.
- Sondeo adicional: `Accept: application/xml` devuelve `406` (sin cuerpo, comportamiento estándar de negociación); no expone detalles internos.
- Las pruebas de integración existentes confirman códigos `400/404/409` coherentes en los cinco módulos.

### 3.4 Consultas parametrizadas y ausencia de concatenación insegura

- En `src/main/java` solo existe una consulta declarada: `InventoryJpaRepository.findByCompanyIdAndProductIdForUpdate`, JPQL con parámetros nombrados `:companyId` y `:productId` y `@Lock(PESSIMISTIC_WRITE)`.
- El resto de accesos son consultas derivadas de Spring Data Methods (`findByCompanyIdAndId`, `findAllByCompanyId`, `existsByCompanyIdAnd...`, `findByCompanyIdAndProductIdOrderByOccurredAtAsc`) con parámetros enlazados.
- El escaneo estático no encontró `nativeQuery`, `createQuery`, `createNativeQuery`, `JdbcTemplate`, `EntityManager`, `PreparedStatement`, `Statement` ni `StringBuilder` en `src/main/java`.
- El escaneo no encontró invocaciones a `findById`, `findAll`, `deleteById`, `delete` ni `deleteAll` en `src/main/java`; los adaptadores usan exclusivamente métodos tenant-scoped.
- `SecurityMultitenancyIntegrationTest.shouldStoreSqlMetacharactersLiterallyAndKeepOperationsAvailable` crea un producto con SKU/nombre que contienen `'); DROP TABLE products;--`, verifica que se almacenan y devuelven literalmente y que las operaciones posteriores siguen funcionando.

### 3.5 Configuración, perfiles y secretos

- `.env` está ignorado por `.gitignore` (`.env`, `.env.*`, con excepción `!.env.example`). No está versionado ni se leyó en esta validación.
- `git ls-files` no contiene `.env`, claves ni certificados; el historial de nombres solo muestra `.env.example` como archivo relacionado con entorno.
- Escaneo de patrones de credenciales sobre `HEAD`: las únicas coincidencias son variables `${DB_PASSWORD}` en `compose.yaml`, `application-dev.properties` y `application-prod.properties`, y variables internas vacías del Maven Wrapper; no hay contraseñas, tokens ni credenciales reales versionadas.
- Perfiles: `spring.profiles.default=dev` en `application.properties`; `application-prod.properties` toma `DB_URL`, `DB_USERNAME` y `DB_PASSWORD` de variables de entorno.
- `spring.jpa.hibernate.ddl-auto=none`, `spring.jpa.open-in-view=false` y `spring.flyway.enabled=true` están presentes en `application.properties` y en `application-prod.properties`.
- Se completó `.env.example` con el placeholder `DB_PASSWORD=change-me` en la sección de producción, que faltaba pese a ser requerido por `application-prod.properties` (F-02).
- `compose.yaml` y `src/main/resources/application-dev.properties` tenían cambios locales preexistentes; no fueron modificados por esta Issue y se excluyeron de cualquier operación Git.

### 3.6 Integridad transaccional y concurrencia

- `InventoryService.registerInbound/registerOutbound/registerStockAdjustment` son `@Transactional` y bloquean la fila de inventario con `PESSIMISTIC_WRITE` antes de calcular y guardar; el movimiento se guarda en la misma transacción.
- `OrderService.registerOrder` es `@Transactional`: valida cliente, todos los productos, stock agregado por producto y solo después descuenta stock línea a línea mediante el caso de uso transaccional; si falla cualquier línea o el guardado del pedido, la transacción revierte todo.
- Pruebas existentes: `InventoryIntegrationTest.shouldRejectStockOperationsWithoutPersistingPartialChanges`, `InventoryIntegrationTest.shouldEnforcePostgresIntegrityConstraintsForInventoryAndMovements`, `InventoryPersistenceIntegrationTest.shouldRollbackInventoryUpdateWhenMovementCannotBePersisted`, `InventoryPersistenceIntegrationTest.shouldPreserveStockConsistencyUnderConcurrentInboundUpdates`, `OrderIntegrationTest.shouldNotRegisterOrderOrLeavePartialDeductionsWhenAnyLineHasInsufficientStock`, `OrderIntegrationTest.shouldRollBackStockDeductionsWhenOrderPersistenceFailsAfterDeduction`.
- Nueva prueba `SecurityMultitenancyIntegrationTest.shouldNotCreateOrderOrDeductStockWhenOrderMixesCompanies`: pedido de empresa A con cliente propio, producto propio y producto de empresa B → `404 PRODUCT_NOT_FOUND`, sin pedidos en A ni B, inventario y movimientos de ambas empresas intactos.

## 4. Hallazgos

### F-01 (LOW) — Servicios de catálogo sin validación explícita de tenant/ID nulos en la capa de aplicación

- **Ubicación:** `com.retailflow.application.service.CategoryService` (`createCategory`, `updateCategory`, `deactivateCategory`, `listCategories`, `getCategoryById`) y `com.retailflow.application.service.ProductService` (`createProduct`, `updateProduct`, `deactivateProduct`, `listProducts`, `getProductById`).
- **Evidencia:** a diferencia de `CustomerService`, `OrderService` e `InventoryService`, ambos servicios no rechazaban `companyId == null` (ni `categoryId`/`productId == null`) antes de invocar al repositorio. Una invocación directa con `null` ejecutaba la consulta derivada con `null` y devolvía lista vacía o `404`, en lugar de `400 BAD_REQUEST`; la creación fallaba por validación del dominio después de consultar `existsByCompanyIdAnd...`. Por HTTP, Spring rechaza cabecera ausente/vacía/inválida con `400`, por lo que no había explotación externa demostrada; el defecto era de defensa en profundidad y consistencia entre módulos.
- **Impacto:** si un adaptador de entrada futuro invocara los casos de uso sin validar el tenant, las operaciones de catálogo podrían consultar persistencia con `companyId` nulo en vez de fallar de forma homogénea.
- **Corrección:** añadidas validaciones `validateCompanyId` y `validateCategoryId`/`validateProductId` al inicio de todas las operaciones de ambos servicios, lanzando `IllegalArgumentException` (mapeada a `400 BAD_REQUEST`).
- **Pruebas:** `CategoryServiceTest.shouldRejectNullCompanyIdOnCategoryOperations` y `shouldRejectNullCategoryIdOnCategoryLookupAndMutation`; `ProductServiceTest.shouldRejectNullCompanyIdOnProductOperations` y `shouldRejectNullProductIdOnProductLookupAndMutation` (verifican `verifyNoInteractions` con el repositorio).

### F-02 (LOW) — `.env.example` incompleto para el perfil de producción

- **Ubicación:** `.env.example`, sección `# Production profile`.
- **Evidencia:** `src/main/resources/application-prod.properties` requiere `DB_URL`, `DB_USERNAME` y `DB_PASSWORD`; `.env.example` solo declaraba `DB_URL` y `DB_USERNAME` en producción.
- **Impacto:** riesgo de configuración incompleta al seguir la plantilla en producción; no afectaba a la seguridad del repositorio ni exponía credenciales.
- **Corrección:** añadido `DB_PASSWORD=change-me` como placeholder en la sección de producción, coherente con el placeholder de desarrollo.
- **Verificación:** revisión del archivo versionado; no contiene secretos reales y `.env` sigue ignorado.

## 5. Observaciones no bloqueantes y riesgos residuales aceptados

| ID | Severidad | Observación / riesgo | Evidencia y decisión |
| --- | --- | --- | --- |
| O-01 | Aceptado (MVP) | Ausencia de autenticación/autorización: `X-Company-Id` es confiado desde el cliente; cualquier cliente que conozca un UUID de empresa puede operar como ella. | Explícitamente fuera del alcance del MVP y de ISSUE 48; no se implementa JWT/OAuth/RBAC/API keys. Documentado como riesgo residual principal. |
| O-02 | Bajo | No existe Row Level Security (RLS) en PostgreSQL; el aislamiento depende de la disciplina de consultas tenant-scoped y de las FKs compuestas. | Revisión de Flyway V1–V6: todas las FK relevantes incluyen `company_id` y todos los repositorios usan métodos scoped; RLS sería defensa adicional futura, fuera del alcance. |
| O-03 | Bajo | SpringDoc/Swagger UI está habilitado también con perfil `prod` (`application-prod.properties` no desactiva `springdoc`). Expone contratos y UI de documentación. | Revisión de propiedades: `ddl-auto=none`, `open-in-view=false` y Flyway están configurados; no hay secretos en los YAML. Riesgo aceptado para MVP; se recomienda desactivar en despliegues reales (EPIC 08/09). |
| O-04 | Bajo | `spring.config.import=optional:file:./.env[.properties]` está activo en todos los perfiles. | En producción las variables de entorno tienen precedencia y `.env` no está versionado; riesgo residual si se colocara un `.env` en el directorio de trabajo de producción. Documentado; no se modificó para no afectar el arranque local. |
| O-05 | Bajo | Caracteres NUL (`\u0000`) en campos de texto pasan la validación Jakarta/dominio y PostgreSQL los rechaza, devolviendo `500` genérico sin detalles internos. | Sondeo temporal: `POST /api/v1/categories` con `Pro\u0000be` → `500 INTERNAL_SERVER_ERROR` con mensaje fijo. Los contratos no restringen caracteres de control; se documenta sin añadir reglas de negocio no exigidas. |
| O-06 | Bajo | Violaciones de integridad no cubiertas por validaciones de servicio (carreras de unicidad, desbordamientos numéricos en importes extremos, NUL) se traducen a `500` genérico en lugar de `409`/`400` específicos. | No hay fuga de información ni corrupción parcial por rollback; se recomienda evaluación en ISSUE 49/50 o evolución futura. |
| O-07 | Bajo | Riesgo de deadlock en pedidos multilínea con productos en distinto orden entre transacciones concurrentes y ausencia de prueba de estrés concurrente de pedidos. | `OrderService` bloquea inventario línea a línea con `PESSIMISTIC_WRITE`; la transacción garantiza rollback sin descuentos parciales. Observación ya identificada en ISSUE 47 (O-05); prueba específica pendiente/no bloqueante. |

## 6. Pruebas añadidas o actualizadas

- `src/test/java/com/retailflow/application/service/CategoryServiceTest.java`: +2 pruebas de rechazo de `companyId`/`categoryId` nulos.
- `src/test/java/com/retailflow/application/service/ProductServiceTest.java`: +2 pruebas de rechazo de `companyId`/`productId` nulos.
- `src/test/java/com/retailflow/infrastructure/adapter/out/persistence/OrderPersistenceAdapterTest.java`: +1 prueba de FK compuesta `(company_id, order_id)` que rechaza una línea de pedido con empresa distinta a la del pedido.
- `src/test/java/com/retailflow/infrastructure/adapter/in/web/ProductControllerIntegrationTest.java`: la prueba de actualización por empresa ajena verifica ahora que el producto original conserva nombre, descripción, precio y estado activo.
- `src/test/java/com/retailflow/infrastructure/adapter/in/web/SecurityMultitenancyIntegrationTest.java` (nueva): 3 pruebas de integración sobre pedido mixto entre empresas sin descuento parcial, almacenamiento literal de metacaracteres SQL y 13 escenarios de error seguros sin detalles internos.
- Suite existente de aislamiento y restricciones revisada y ejecutada (controladores, persistencia, Flyway, rollback y concurrencia de inventario).

## 7. Comandos y resultados

- Pruebas unitarias dirigidas: `.\mvnw.cmd "-Dtest=CategoryServiceTest,ProductServiceTest" test` → **28 tests, 0 failures, 0 errors, 0 skipped; BUILD SUCCESS**.
- Pruebas dirigidas de persistencia/integración: `.\mvnw.cmd "-Dtest=OrderPersistenceAdapterTest,ProductControllerIntegrationTest,SecurityMultitenancyIntegrationTest" test` → **42 tests, 0 failures, 0 errors, 0 skipped; BUILD SUCCESS**.
- Contenedor PostgreSQL verificado antes de las pruebas: `retailflow-postgres`, imagen `postgres:17`, estado `running`, puerto `5433->5432`.
- Verificación final completa: `.\mvnw.cmd clean verify` → **378 tests, 0 failures, 0 errors, 0 skipped; BUILD SUCCESS**.

## 8. Criterios de aceptación

| # | Criterio | Estado | Evidencia |
| ---: | --- | --- | --- |
| 1 | Existe informe de validación con alcance, metodología, fecha y evidencia | PASS | Este documento `docs/quality/security-multitenancy-validation.md` |
| 2 | Todas las operaciones de negocio de productos, categorías, inventario, clientes y pedidos filtran por `companyId` en aplicación y persistencia | PASS | Sección 3.1; servicios y repositorios tenant-scoped; pruebas de aislamiento por módulo |
| 3 | Escenarios de acceso cruzado en consulta, listado, actualización, desactivación, stock y pedidos sin acceso ni modificación de datos ajenos | PASS | Pruebas de controladores y persistencia; actualización de producto/categoría verifica estado intacto; `SecurityMultitenancyIntegrationTest` |
| 4 | Restricciones y claves foráneas compuestas de Flyway impiden asociar entidades de empresas distintas | PASS | Sección 3.2; pruebas de FK compuestas V3–V6 incluidas product-category, inventory-product, stock-movement-product, order-customer, order-line-product y order-line-order |
| 5 | Registro de pedidos solo valida clientes, productos e inventario de la misma empresa y no descuenta stock ajeno | PASS | `OrderService.registerOrder` + `OrderControllerIntegrationTest`/`OrderIntegrationTest` + `SecurityMultitenancyIntegrationTest.shouldNotCreateOrderOrDeductStockWhenOrderMixesCompanies` |
| 6 | Validación de cabecera, UUID, JSON malformado, campos obligatorios, cantidades y precios con respuestas 400/404/409 coherentes | PASS | Sección 3.3; pruebas de controladores/integración y 13 escenarios de error en `SecurityMultitenancyIntegrationTest` |
| 7 | Respuestas de error no exponen stack traces, SQL, rutas internas ni entidades JPA | PASS | `GlobalExceptionHandler` con mensajes controlados; `GlobalExceptionHandlerTest`; escaneo de cuerpo en `SecurityMultitenancyIntegrationTest` |
| 8 | Consultas de persistencia parametrizadas y sin concatenación insegura SQL/JPQL | PASS | Sección 3.4; única JPQL con `:companyId`/`:productId`; sin SQL dinámico en `main`; prueba de metacaracteres SQL literales |
| 9 | No existen secretos ni credenciales versionados y la configuración usa perfiles/variables de entorno | PASS | Sección 3.5; `.env` ignorado y no versionado; escaneo de `HEAD` con solo placeholders; `.env.example` completado; `application-prod.properties` usa `${DB_*}` |
| 10 | Riesgos residuales y decisiones aceptadas documentados, incluida ausencia de autenticación fuera del alcance | PASS | Sección 5 (O-01 a O-07), con ausencia de autenticación y RLS explicitadas |
| 11 | Hallazgos clasificados por severidad con evidencia y recomendación; CRITICAL/HIGH/MEDIUM demostrados corregidos y verificados | PASS | Sección 4: 0 CRITICAL/HIGH/MEDIUM; 2 LOW demostrados y corregidos con pruebas; 7 observaciones documentadas |
| 12 | Escenarios de seguridad y aislamiento relevantes con pruebas automatizadas que finalizan correctamente | PASS | Sección 6 y 7; pruebas dirigidas y suite existente en verde |
| 13 | `.\mvnw.cmd clean verify` finaliza con `BUILD SUCCESS`, 0 failures, 0 errors y 0 skipped | PASS | `.\mvnw.cmd clean verify`: 378 tests, 0 failures, 0 errors, 0 skipped; `BUILD SUCCESS` |
