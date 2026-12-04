# SOLECRAFT – REST API Quick Reference

Base URL: `http://localhost:1234/api/v1`

## Auth
- `POST /auth/register` — Register customer (`CUSTOMER`)
- `POST /auth/login` — Authenticate and receive Bearer JWT
- `POST /auth/forgot-password` — Generate 15-min reset token (logged locally)
- `POST /auth/reset-password` — Reset password using token

## Public Catalog & Reviews
- `GET /categories`, `GET /categories/{id}`
- `GET /products` — Query params: `keyword`, `categoryId`, `minPrice`, `maxPrice`, `shoeSize`, `color`, `brand`, `featured`, `inStockOnly`, `page`, `size`, `sort`
- `GET /products/featured`, `GET /products/{id}`, `GET /products/slug/{slug}`
- `GET /products/{productId}/reviews`

## Customer (`/customer/**` — `ROLE_CUSTOMER`)
- `GET /customer/dashboard`
- `GET/PUT /customer/profile`, `POST /customer/profile/change-password`
- `GET/POST /customer/addresses`, `GET/PUT/DELETE /customer/addresses/{id}`, `PATCH /customer/addresses/{id}/default`
- `GET/DELETE /customer/cart`, `POST /customer/cart/items`, `PUT/DELETE /customer/cart/items/{itemId}`
- `GET/POST /customer/wishlist`, `DELETE /customer/wishlist/{productId}`, `GET /customer/wishlist/status/{productId}`
- `POST/GET /customer/orders`, `GET /customer/orders/{orderId}`, `POST /customer/orders/{orderId}/cancel`, `POST /customer/orders/{orderId}/return`, `GET /customer/orders/{orderId}/tracking`
- `POST/GET /customer/payments`, `POST /customer/payments/verify`, `GET /customer/payments/{paymentId}`, `GET /customer/payments/order/{orderId}`
- `POST /customer/reviews`, `PUT/DELETE /customer/reviews/{reviewId}`, `GET /customer/reviews/my`

## Inventory (`/inventory/**` — `ADMIN`, `INVENTORY_MANAGER`, read-only `MANAGER`)
- `GET /inventory`, `GET /inventory/summary`, `GET /inventory/low-stock`, `GET /inventory/out-of-stock`, `GET /inventory/sku/{sku}`, `GET /inventory/transactions`
- `POST /inventory/stock-in`, `POST /inventory/stock-out`, `POST /inventory/adjustments` (`ADMIN`, `INVENTORY_MANAGER`)

## Manager (`/manager/**` — `ADMIN`, `MANAGER`, `INVENTORY_MANAGER`, `ORDER_MANAGER`)
- `GET /manager/dashboard` (role-scoped)
- `GET /manager/reports` (`ADMIN`, `MANAGER`)
- `GET /manager/products`, `GET /manager/products/{id}`, `PUT/PATCH /manager/products/{id}`
- `GET /manager/orders`, `GET /manager/orders/{orderId}`, `PUT/PATCH /manager/orders/{orderId}/status` (`ADMIN`, `MANAGER`, `ORDER_MANAGER`)
- `POST/GET /manager/shipments`, `GET/PUT /manager/shipments/{shipmentId}` (`ADMIN`, `MANAGER`, `ORDER_MANAGER`)

## Admin (`/admin/**` — `ROLE_ADMIN`)
- `GET /admin/dashboard`, `GET /admin/reports`
- `GET/POST /admin/users`, `GET /admin/users/{id}`, `PUT /admin/users/{id}/roles`, `PATCH /admin/users/{id}/status`
- `POST/GET /admin/categories`, `GET/PUT/DELETE /admin/categories/{id}`
- `POST/GET /admin/products`, `GET/PUT/DELETE /admin/products/{id}`, `PATCH /admin/products/{id}/status`
- `POST /admin/products/{productId}/variants`, `PUT/DELETE /admin/variants/{variantId}`
- `POST /admin/products/{productId}/images`, `POST /admin/products/{productId}/images/upload`, `PATCH /admin/products/{productId}/images/{imageId}/primary`, `DELETE /admin/products/{productId}/images/{imageId}`
- `GET /admin/orders`, `GET /admin/orders/{orderId}`, `PUT/PATCH /admin/orders/{orderId}/status`
- `GET /admin/payments`, `POST /admin/payments/{paymentId}/refund`
- `POST/GET /admin/shipments`, `GET/PUT /admin/shipments/{shipmentId}`
- `GET /admin/reviews`, `PATCH /admin/reviews/{reviewId}/moderate`, `DELETE /admin/reviews/{reviewId}`
