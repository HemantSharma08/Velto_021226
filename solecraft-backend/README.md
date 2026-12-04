# SOLECRAFT – Full Stack Shoes E-Commerce Management System

SOLECRAFT is a modular-monolith Java Full Stack footwear e-commerce platform with a **Spring Boot 4.1.3 / Java 25** backend, **MySQL 8** database, **HS256 JWT** stateless security, and a **React + Tailwind CSS + Redux Toolkit** frontend.

---

## 1. Technology Stack

### Backend (`c:\Users\ASUS\Desktop\GravityCodePpojectSTSproject\solecraft - Copy`)
- **Java 25**, **Spring Boot 4.1.3**, **Maven**
- **Spring Web MVC**, **Spring Data JPA / Hibernate**, **Bean Validation**
- **Spring Security** + **OAuth2 Resource Server** (Stateless HS256 JWT) + **BCrypt**
- **MapStruct 1.6.3** + **Lombok**
- **MySQL 8** (`solecraft_db`)

### Frontend (`w:\(Spring and React project)\solecraft-frontend`)
- **React 19**, **Vite**, **Tailwind CSS v4**
- **React Router**, **Redux Toolkit**, **Axios**, **Lucide Icons**

---

## 2. Project Structure

```text
solecraft - Copy/
├── src/main/java/com/solecraft/
│   ├── SolecraftApplication.java
│   ├── config/          # CorsConfig, PasswordConfig, WebConfig (/uploads/**)
│   ├── common/          # PagedResponse, SecurityUtils
│   ├── exception/       # GlobalExceptionHandler + domain exceptions
│   ├── auth/            # AuthController, AuthService, PasswordResetService, JWT/SecurityConfig
│   ├── role/            # Role, RoleName, RoleDataInitializer
│   ├── user/            # User, UserRoleService, CustomerProfileController, DemoUserInitializer
│   ├── category/        # Category CRUD (Admin) + PublicCategoryController
│   ├── product/         # Product, ProductVariant, ProductImage, ImageStorageService, Specification, Controllers
│   ├── inventory/       # InventoryTransaction, Pessimistic Locking, Stock Movements, LowStock Alerts
│   ├── cart/            # Cart, CartItem, backend pricing & stock checks
│   ├── wishlist/        # Wishlist, WishlistItem, duplicate guard
│   ├── address/         # Saved Customer Delivery Addresses
│   ├── order/           # Order, OrderItem/Address snapshots, OrderStatus state machine, History
│   ├── payment/         # Payment, PaymentProvider (COD + Razorpay Test / Mock HMAC Gateway)
│   ├── shipping/        # Shipment, tracking workflow synced with OrderStatus
│   ├── review/          # Verified-purchase Reviews, star breakdown, admin moderation
│   ├── event/           # LowStockEvent, Order/Payment/Shipping events + LocalNotificationEventListener
│   ├── admin/           # Admin Dashboard, User & Role Management, Sales Reports
│   ├── manager/         # Role-scoped Manager Dashboard & Reports
│   └── customer/        # Customer Dashboard summary
├── postman/             # Postman Collection & Local Environment JSON
├── docs/                # API Docs, ER & Workflow Diagrams, Role-Permission Matrix
└── PROJECT_STATUS.md    # Live verified module checklist
```

---

## 3. Environment Variables & Database Setup

1. Create a MySQL 8 database named `solecraft_db` (or set `SPRING_DATASOURCE_URL`).
2. Configure environment variables (local defaults are provided in `src/main/resources/application.properties` for development):

| Variable | Default (Dev) | Purpose |
|----------|---------------|---------|
| `JWT_SECRET` | *(local dev fallback)* | Base64 HS256 signing key (>= 32 bytes) |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173,http://localhost:3000` | Allowed React origins |
| `UPLOAD_DIR` | `uploads` | Local product image storage folder |
| `LOW_STOCK_THRESHOLD` | `5` | Variant stock alert threshold |
| `FREE_SHIPPING_THRESHOLD` | `2999.00` | Subtotal for free shipping |
| `STANDARD_SHIPPING_FEE` | `149.00` | Shipping charge below threshold |
| `ORDER_TAX_RATE` | `0.00` | Tax multiplier |
| `RAZORPAY_KEY_ID` / `RAZORPAY_KEY_SECRET` | *(empty -> uses `MOCK_GATEWAY`)* | Enable Razorpay Test Mode when set |

---

## 4. Startup Instructions

### Backend (Spring Tool Suite / Terminal)
```powershell
cd "c:\Users\ASUS\Desktop\GravityCodePpojectSTSproject\solecraft - Copy"
.\mvnw.cmd spring-boot:run
```
Server runs on **`http://localhost:1234`**.

### Frontend (React + Vite)
```powershell
cd "w:\(Spring and React project)\solecraft-frontend"
npm install
npm run dev
```
Frontend runs on **`http://localhost:5173`**.

---

## 5. Seeded Demo Accounts & Catalog

Seeded automatically on startup by `RoleDataInitializer`, `DemoUserInitializer`, and `DemoCatalogInitializer` (when catalog is empty):

| Role(s) | Email | Password |
|---------|-------|----------|
| `ADMIN` | `admin@solecraft.com` | `Admin@123` |
| `MANAGER`, `INVENTORY_MANAGER` | `manager@solecraft.com` | `Manager@123` |
| `CUSTOMER` | `customer@solecraft.com` | `Customer@123` |

*(Additional standalone `INVENTORY_MANAGER` or `ORDER_MANAGER` staff accounts can be created from Admin -> Users & Roles or `POST /api/v1/admin/users`.)*

---

## 6. Security & Auth Notes

- **JWT Bearer Flow:** `/api/v1/auth/login` issues a signed HS256 JWT containing `subject` (email), `userId`, `name`, and `roles`.
- **Frontend Token Handling:** The React app uses `sessionStorage` + Bearer headers for local development compatibility with the Spring Boot OAuth2 Resource Server. For production deployments behind an API gateway/same-origin proxy, prefer `HttpOnly`, `Secure`, `SameSite=Lax/Strict` cookies.
- **Backend Enforcement:** Every endpoint enforces `@PreAuthorize` / URL RBAC rules and strict resource ownership checks (`customer` can never read or modify another customer's cart, address, order, payment, tracking, or review).

---

## 7. Testing & Documentation Links

- Run backend integration test suite: `.\mvnw.cmd test` (verified `18/18` passing against MySQL).
- Build frontend bundle: `npm run build` in `solecraft-frontend`.
- Postman Collection: [solecraft.postman_collection.json](postman/solecraft.postman_collection.json) & [solecraft.postman_environment.json](postman/solecraft.postman_environment.json)
- Architecture & ER Diagrams: [docs/ARCHITECTURE_AND_ER.md](docs/ARCHITECTURE_AND_ER.md)
- Role-Permission Matrix: [docs/ROLE_PERMISSION_MATRIX.md](docs/ROLE_PERMISSION_MATRIX.md)
- API Reference: [docs/API_DOCS.md](docs/API_DOCS.md)
