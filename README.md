# Libris E-Commerce — Backend (`book-store-back`)

API backend para una tienda de libros construida como un **Monolito Modular** con **Clean / Hexagonal Architecture** y principios de **Domain-Driven Design (DDD)**. Gestiona catálogo, identidad, inventario con reservas temporales, órdenes y pagos con **Stripe Checkout**, comunicando los módulos mediante eventos de dominio en memoria y APIs internas explícitas.

---

## Stack Tecnológico

| Capa | Tecnología |
| --- | --- |
| **Lenguaje / Framework** | Java 21 · Spring Boot `4.1.0` |
| **Persistencia** | Spring Data JPA (Hibernate 7) · Microsoft SQL Server 2022 |
| **Migraciones** | Flyway (`flyway-sqlserver`) |
| **Seguridad** | Spring Security · OAuth2 Resource Server (Firebase JWT — `libris-ecommerce`) |
| **Pagos** | Stripe Java SDK `33.4.2` (Checkout Sessions + Webhooks) |
| **Resiliencia / AOP** | Spring Retry `2.0.13` · Spring AOP |
| **Validación / Utilidades** | Bean Validation (`spring-boot-starter-validation`) · Lombok `1.18.46` |
| **Infraestructura local** | Docker Compose (SQL Server 2022 Developer) · Gradle Wrapper · `dev.ps1` |

---

## Arquitectura General

Cada módulo de negocio vive bajo `src/main/java/com/example/book_store_back/<modulo>/` y está aislado en tres capas:

- **`domain`**: Entidades, agregados, Value Objects, enums, excepciones y eventos de dominio puros (sin depender de Spring ni JPA).
- **`application`**: Casos de uso (`*UseCase` / `*Interactor`), DTOs (Commands, Queries, Results), estrategias, puertos de salida (`ports`), listeners y APIs internas (`application/api`).
- **`infrastructure`** *(nota: `infraestructure` en `identity` y `orders`)*: Controladores REST, configuración de beans (`*Config`), adaptadores de persistencia JPA, mappers, clientes externos (Stripe) y listeners de eventos de Spring.

```mermaid
flowchart TB
    Client["Frontend (Angular / HTTP)"] --> API["REST Controllers & SecurityConfig"]

    subgraph Monolith["book-store-back (Monolito Modular)"]
        Identity["Identity\n(Firebase JWT Sync)"]
        Catalog["Catalog\n(Books, Authors, Reviews)"]
        Inventory["Inventory\n(Stock, Reservations, Movements)"]
        Orders["Orders\n(Order Lifecycle)"]
        Payment["Payment\n(Stripe Sessions & Webhooks)"]
        Shared["Shared\n(DomainEventPublisher & Events)"]
    end

    API --> Identity & Catalog & Inventory & Orders & Payment
    Catalog -->|"CatalogInternalApi"| Orders
    Orders -->|"OrderInternalApi"| Payment
    Catalog -.->|"BookCreatedEvent"| Shared
    Orders -.->|"OrderCreatedEvent"| Shared
    Inventory -.->|"StockReservedEvent\nStockReservedFailedEvent"| Shared
    Payment -.->|"PaymentApprovedEvent"| Shared
    Shared -.-> Inventory & Orders
    Payment --> Stripe["Stripe API / Webhook"]
    Monolith --> DB[("SQL Server 2022\n(Flyway V1-V5)")]
```

---

## Módulos del Sistema

### 1. `catalog`
Gestión de libros, autores y reseñas del e-commerce.
- **Controladores:** `BookController`, `AuthorController`, `ReviewController`, `GlobalExceptionHandler`.
- **Funcionalidades clave:**
  - Registro, actualización, archivado/desarchivado y recomendación de libros.
  - Búsqueda y consulta por ID, ISBN, paginación y categorías mediante el patrón **Strategy** (`BestSellersStrategy`, `NewReleasesStrategy`, `RecommendedStrategy`).
  - Reseñas con actualización automática del rating promedio vía eventos internos (`ReviewCreatedEvent`, `ReviewUpdatedEvent`, `ReviewArchivedEvent`).
- **Integración:** Expone `CatalogInternalApi` (`BookSnapshotDTO`) para que `orders` obtenga snapshots de precios e información de libros sin acoplarse al dominio de catálogo.

### 2. `identity`
Autenticación y sincronización de usuarios contra Firebase Auth.
- **Controladores:** `AuthController`.
- **Seguridad:** `SecurityConfig` configura la API como **OAuth2 Resource Server** validando JWT emitidos por Firebase (`https://securetoken.google.com/libris-ecommerce`).
- **Funcionalidades clave:** Sincronización de usuarios de Firebase (`SyncFirebaseUserUseCase`) y obtención del usuario actual (`GetCurrentUserUseCase`).

### 3. `inventory`
Control de stock físico, movimientos y reservas temporales por orden.
- **Controladores:** `InventoryController`.
- **Modelo de dominio:** Agregado `InventoryItem`, `Reservation`, `StockMovement` (`MovementType`).
- **Funcionalidades clave:**
  - Creación automática de ítem de inventario al recibir `BookCreatedEvent` (`InventoryEventListener`).
  - Alta y baja manual de stock (`AddStock`, `RemoveStock`) y listado paginado.
  - **Reserva de stock:** `OrderCreatedEventListener` + `CreateReservationInteractor` con `@Retryable` para manejar concurrencia optimista.
  - **Confirmación definitiva:** `PaymentApprovedEventListener` + `CommitReservationInteractor` para descontar el stock físico tras el pago aprobado.

### 4. `orders`
Ciclo de vida completo de una orden de compra.
- **Controladores:** `OrderController`.
- **Modelo de dominio:** `Order`, `OrderItem`, `OrderStatus`, `PriceSnapshot`, `ShippingAddress`, `ShippingCost`, `BillingDetails`.
- **Funcionalidades clave:**
  - Creación de órdenes consultando precios reales desde `CatalogInternalApi` y costo de envío (`LocalShippingPricingAdapter`).
  - Transiciones de estado manejadas por eventos (`MarkOrderAsAwaitingPayment`, `MarkOrderAsPaid`, `CancelOrder`).
- **Integración:** Expone `OrderInternalApi` (`OrderTotalDTO`) para que `payment` obtenga el monto real a cobrar desde el backend.

### 5. `payment`
Integración con **Stripe Checkout** y recepción segura de webhooks.
- **Controladores:** `PaymentSessionController`, `StripeWebhookController`.
- **Funcionalidades clave:**
  - Creación de sesiones de pago en Stripe (`CreatePaymentSessionInteractor`) usando el total validado desde `orders`.
  - Verificación criptográfica de la firma `Stripe-Signature` sobre el payload crudo (`raw body`).
  - Procesamiento de pagos exitosos (`ProcessSuccessfulPaymentInteractor`) y fallidos (`ProcessFailedPaymentInteractor`).

### 6. `shared`
Kernel compartido para desacoplar la comunicación basada en eventos.
- **Puerto e implementación:** `DomainEventPublisher` → `SpringDomainEventPublisher` (wrapper sobre `ApplicationEventPublisher`).
- **Configuración transversal:** `WebConfig` (CORS).
- **Eventos de dominio:**
  - `BookCreatedEvent(productId, occurredOn)`
  - `OrderCreatedEvent(orderId, items[])`
  - `StockReservedEvent(orderId)`
  - `StockReservedFailedEvent(orderId, reason)`
  - `PaymentApprovedEvent(orderId, paymentId)`

---

## Flujo Principal: Compra, Reserva y Pago

```mermaid
sequenceDiagram
    actor User
    participant Orders as Orders
    participant Catalog as Catalog
    participant Inventory as Inventory
    participant Payment as Payment
    participant Stripe as Stripe

    User->>Orders: POST crear orden
    Orders->>Catalog: CatalogInternalApi (precios y snapshot)
    Orders-->>Inventory: OrderCreatedEvent
    Inventory->>Inventory: Reservar stock (expiración temporal)
    alt Stock disponible
        Inventory-->>Orders: StockReservedEvent
        Orders->>Orders: Estado → Awaiting Payment
    else Sin stock / no encontrado
        Inventory-->>Orders: StockReservedFailedEvent
        Orders->>Orders: Cancelar orden
    end

    User->>Payment: Crear sesión de pago (orderId)
    Payment->>Orders: OrderInternalApi (total real)
    Payment->>Stripe: Create Checkout Session
    Stripe-->>User: Checkout URL

    Stripe->>Payment: Webhook checkout.session.completed (paid)
    Payment->>Payment: Validar firma y marcar pago aprobado
    Payment-->>Orders: PaymentApprovedEvent
    Payment-->>Inventory: PaymentApprovedEvent
    Orders->>Orders: Estado → Paid
    Inventory->>Inventory: CommitReservation (descuenta stock físico)
```

---

## Endpoints REST

### `catalog` — Libros (`/books`)
| Método | Ruta | Auth | Descripción | Parámetros / Body |
| --- | --- | --- | --- | --- |
| `GET` | `/books` | Pública | Lista el catálogo paginado | `page` (`0`), `size` (`10`) |
| `GET` | `/books/{id}` | Pública | Obtiene detalle de un libro por UUID | `id` (UUID) |
| `GET` | `/books/isbn/{isbn}` | Pública | Obtiene detalle de un libro por ISBN | `isbn` |
| `GET` | `/books/category/{code}` | Pública | Lista libros por categoría (`BEST_SELLERS`, `NEW_RELEASES`, `RECOMMENDED`) | `page` (`0`), `size` (`10`), `onlyInStock` (`false`) |
| `GET` | `/books/search` | Pública | Busca libros por palabra clave | `keyword`, `page` (`0`), `size` (`0`), `onlyInStock` (`false`) |
| `POST` | `/books` | Pública* | Registra un nuevo libro (`201 Created` + header `Location`) | `RegisterBookRequest` |
| `PUT` | `/books/{id}` | Pública* | Actualiza los datos de un libro (`204 No Content`) | `UpdateBookRequest` |
| `PUT` | `/books/{id}/archive` | Pública* | Archiva un libro (`204 No Content`) | `id` (UUID) |
| `PUT` | `/books/{id}/unarchive` | Pública* | Desarchiva un libro (`204 No Content`) | `id` (UUID) |
| `PUT` | `/books/{id}/recommend` | Pública* | Marca un libro como recomendado (`204 No Content`) | `id` (UUID) |
| `DELETE` | `/books/{id}/recommend` | Pública* | Quita la recomendación de un libro (`204 No Content`) | `id` (UUID) |

### `catalog` — Autores (`/authors`)
| Método | Ruta | Auth | Descripción | Parámetros / Body |
| --- | --- | --- | --- | --- |
| `GET` | `/authors` | JWT | Busca autores por nombre | `name` (mínimo 2 caracteres) |
| `POST` | `/authors` | JWT | Registra un autor (`201 Created`) | `RegisterAuthorRequest` |
| `PUT` | `/authors/{id}` | JWT | Actualiza un autor (`204 No Content`) | `id` (UUID), `UpdateAuthorRequest` |

### `catalog` — Reseñas (`/reviews`)
| Método | Ruta | Auth | Descripción | Parámetros / Body |
| --- | --- | --- | --- | --- |
| `POST` | `/reviews` | JWT | Crea una reseña (`201 Created`) | `WriteReviewRequest` |
| `PUT` | `/reviews/{id}` | JWT | Actualiza una reseña (`204 No Content`) | `id` (UUID), `UpdateReviewRequest` |
| `DELETE` | `/reviews/{id}` | JWT | Archiva una reseña (`204 No Content`) | `id` (UUID) |

### `identity` — Autenticación (`/auth`)
| Método | Ruta | Auth | Descripción |
| --- | --- | --- | --- |
| `POST` | `/auth/sync` | JWT | Sincroniza el usuario autenticado en Firebase (`sub`, `email`, `name`, `picture`) con SQL Server |
| `GET` | `/auth/me` | JWT | Obtiene el perfil del usuario actual usando el `sub` del JWT |

### `inventory` — Inventario (`/inventory`)
| Método | Ruta | Auth | Descripción | Parámetros / Body |
| --- | --- | --- | --- | --- |
| `GET` | `/inventory` | Pública* | Lista los ítems de inventario paginados | `page` (`0`), `size` (`10`) |
| `POST` | `/inventory/{productId}/add` | Pública* | Agrega stock físico a un producto | `AddStockRequest` (`quantity`) |
| `POST` | `/inventory/{id}/remove` | Pública* | Descuenta stock físico de un producto | `RemoveStockRequest` (`quantity`) |

### `orders` — Órdenes (`/orders`)
| Método | Ruta | Auth | Descripción | Parámetros / Body |
| --- | --- | --- | --- | --- |
| `POST` | `/orders` | JWT | Crea una orden para el usuario del JWT (`201 Created` + header `Location`) | `CreateOrderRequest` |
| `GET` | `/orders/{id}` | JWT | Obtiene el detalle de una orden | `id` |
| `PUT` | `/orders/{id}/cancel` | JWT | Cancela una orden (`CANCELLED_BY_USER`) | `id` |

### `payment` — Pagos y Webhooks
| Método | Ruta | Auth | Descripción | Parámetros / Body |
| --- | --- | --- | --- | --- |
| `POST` | `/api/payments/create-session` | JWT | Crea una Stripe Checkout Session y retorna `sessionId` y `url` | `CreatePaymentWebRequest` (`orderId`) |
| `POST` | `/webhooks/payments/stripe` | Pública (firma Stripe) | Recibe webhooks de Stripe (`checkout.session.completed`) verificando `Stripe-Signature` sobre el raw body | Raw JSON + header `Stripe-Signature` |

*\*Actualmente `SecurityConfig` permite todo bajo `/books/**`, `/inventory/**` y `/webhooks/payments/**`.*

---

## Estructura de Directorios

```text
book-store-back/
├── build.gradle
├── settings.gradle
├── dev.ps1                                 # Script local para levantar entorno y app
└── src/main/
    ├── java/com/example/book_store_back/
    │   ├── BookStoreBackApplication.java
    │   ├── catalog/                        # Libros, autores, reseñas y estrategias
    │   ├── identity/                       # Usuarios, Firebase Auth y SecurityConfig
    │   ├── inventory/                      # Stock, movimientos y reservas
    │   ├── orders/                         # Órdenes, precios y envío
    │   ├── payment/                        # Stripe Checkout Sessions y webhooks
    │   └── shared/                         # Eventos, publisher y CORS
    └── resources/
        ├── application.properties
        └── db/migration/
            ├── V1__create_catalog_tables.sql
            ├── V2__create_users_table.sql
            ├── V3__create_inventory_tables.sql
            ├── V4__create_order_tables.sql
            └── V5__create_payments_table.sql
```

---

## Base de Datos y Migraciones (Flyway)

El esquema se valida automáticamente con Hibernate (`spring.jpa.hibernate.ddl-auto=validate`) y se versiona con Flyway:

| Versión | Archivo | Descripción |
| --- | --- | --- |
| `V1` | `V1__create_catalog_tables.sql` | Tablas del módulo `catalog` (`books`, `authors`, `reviews`, etc.) |
| `V2` | `V2__create_users_table.sql` | Tabla de usuarios (`identity`) |
| `V3` | `V3__create_inventory_tables.sql` | Ítems de inventario, reservas y movimientos |
| `V4` | `V4__create_order_tables.sql` | Órdenes y sus ítems |
| `V5` | `V5__create_payments_table.sql` | Registros de pago (`payment_jpa_entity`) |

---

## Variables de Entorno

| Variable | Valor por defecto | Descripción |
| --- | --- | --- |
| `DB_HOST` | `localhost` | Host de SQL Server (`sqlserver` si corre dentro de Docker Compose) |
| `DB_PORT` | `1433` | Puerto de SQL Server |
| `DB_NAME` | `bookstore` | Nombre de la base de datos |
| `DB_USERNAME` | `hy` | Usuario de conexión |
| `DB_PASSWORD` | *(requerida)* | Contraseña del usuario de aplicación |
| `DB_SA_PASSWORD` | *(requerida en Docker)* | Contraseña `sa` del contenedor SQL Server |
| `JPA_DDL_AUTO` | `validate` | Estrategia DDL de Hibernate |
| `STRIPE_SECRET_KEY` | *(requerida)* | Clave secreta de API de Stripe |
| `STRIPE_WEBHOOK_SECRET` | *(requerida)* | Secreto de firma para validar webhooks de Stripe |

---

## Ejecución en Local

### 1. Levantar SQL Server con Docker Compose
```bash
docker compose up -d
```

### 2. Iniciar el backend
En Windows PowerShell (usando el script del repo):
```powershell
.\dev.ps1
```
O directamente con Gradle (con las variables de entorno cargadas):
```bash
./gradlew bootRun
```

### 3. Probar webhooks de Stripe en local (opcional)
Si necesitas recibir eventos `checkout.session.completed` en tu máquina local, redirígelos con Stripe CLI hacia `http://localhost:8080/webhooks/payments/stripe`.
