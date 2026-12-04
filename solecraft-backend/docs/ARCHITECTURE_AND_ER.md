# SOLECRAFT – Database ER & Workflow Diagrams

## 1. Entity-Relationship Diagram

```mermaid
erDiagram
    USERS ||--o{ USER_ROLES : has
    ROLES ||--o{ USER_ROLES : assigned_to
    USERS ||--o| CARTS : owns
    USERS ||--o| WISHLISTS : owns
    USERS ||--o{ ADDRESSES : saves
    USERS ||--o{ ORDERS : places
    USERS ||--o{ PAYMENTS : makes
    USERS ||--o{ REVIEWS : writes
    USERS ||--o{ INVENTORY_TRANSACTIONS : performs

    CATEGORIES ||--o{ PRODUCTS : contains
    PRODUCTS ||--o{ PRODUCT_VARIANTS : has
    PRODUCTS ||--o{ PRODUCT_IMAGES : has
    PRODUCTS ||--o{ WISHLIST_ITEMS : saved_in
    PRODUCTS ||--o{ REVIEWS : receives

    CARTS ||--o{ CART_ITEMS : contains
    PRODUCT_VARIANTS ||--o{ CART_ITEMS : referenced_by
    PRODUCT_VARIANTS ||--o{ INVENTORY_TRANSACTIONS : tracked_in

    WISHLISTS ||--o{ WISHLIST_ITEMS : contains

    ORDERS ||--|| ORDER_ADDRESSES : shipping_snapshot
    ORDERS ||--|| ORDER_ADDRESSES : billing_snapshot
    ORDERS ||--o{ ORDER_ITEMS : contains
    ORDERS ||--o{ ORDER_STATUS_HISTORY : tracks
    ORDERS ||--o{ PAYMENTS : paid_by
    ORDERS ||--o| SHIPMENTS : fulfilled_by
```

## 2. Order, Payment, Inventory & Shipping Workflow

```mermaid
flowchart LR
    A[Customer Browses Catalog] --> B[Select Variant & Add to Cart]
    B --> C[Checkout / Place Order]
    C --> D[Pessimistic Lock & Deduct Stock]
    D -->|COD| E[Order CONFIRMED]
    D -->|ONLINE| F[Order PENDING -> Initiate Payment]
    F -->|HMAC Signature Valid| G[Payment SUCCESS -> Order CONFIRMED]
    F -->|Signature Invalid| H[Payment FAILED]
    E --> I[Create Shipment & Tracking ID]
    G --> I
    I --> J[PACKED -> SHIPPED -> OUT_FOR_DELIVERY -> DELIVERED]
    J --> K[Customer Submits Verified Review]
    E -->|Customer Cancel / Return| L[Restore Stock via InventoryService]
```
