# SOLECRAFT – Role-Permission Matrix

| Module / Capability | Public | CUSTOMER | INVENTORY_MANAGER | ORDER_MANAGER | MANAGER | ADMIN |
|---------------------|:------:|:--------:|:-----------------:|:-------------:|:-------:|:-----:|
| Register / Login / Forgot & Reset Password | Yes | Yes | Yes | Yes | Yes | Yes |
| Browse Active Categories & Products / Reviews | Yes | Yes | Yes | Yes | Yes | Yes |
| Cart, Wishlist, Addresses, Checkout, My Orders, Track Order, Write Review | No | Own Only | No | No | No | No |
| Customer Profile & Dashboard | No | Own Only | No | No | No | No |
| View Active Products (`/api/v1/manager/products`) | No | No | Read | Read | Read/Edit | Full |
| Admin Product / Variant / Image / Category CRUD | No | No | No | No | No | Full |
| Inventory Read (`/api/v1/inventory/**` GET) | No | No | Yes | No | Yes | Yes |
| Inventory Mutation (`stock-in`, `stock-out`, `adjustments`) | No | No | Yes | No | No | Yes |
| Order List & Status Updates (`/api/v1/manager/orders`) | No | No | No | Yes | Yes | Yes |
| Shipments Create & Update (`/api/v1/manager/shipments`) | No | No | No | Yes | Yes | Yes |
| Manager Dashboard (`/api/v1/manager/dashboard`) | No | No | Inventory Scope | Order Scope | Both Scopes | Both Scopes |
| Operational Reports (`/api/v1/manager/reports`) | No | No | No | No | Yes | Yes |
| Admin Dashboard, Reports, User/Role Management, Payments & Refunds, Review Moderation | No | No | No | No | No | Full |
