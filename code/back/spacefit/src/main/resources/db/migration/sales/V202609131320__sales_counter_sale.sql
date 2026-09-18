create schema if not exists sales;

create sequence sales.sale_number_seq start with 1;

create table sales.counter_sale (
    id uuid primary key,
    request_id uuid not null unique,
    request_fingerprint char(64) not null,
    sale_number varchar(32) not null unique,
    actor_user_id uuid not null,
    payment_id uuid not null unique,
    status varchar(16) not null check (status in ('COMPLETED', 'DELETED')),
    subtotal numeric(14,2) not null check (subtotal > 0),
    discount numeric(14,2) not null default 0 check (discount >= 0),
    total numeric(14,2) not null check (total > 0 and total = subtotal - discount),
    cost_total_snapshot numeric(14,2) not null check (cost_total_snapshot >= 0),
    payment_method varchar(16) not null check (payment_method = 'FAKE'),
    completed_at timestamptz not null,
    created_at timestamptz not null,
    updated_at timestamptz not null,
    deleted_at timestamptz,
    deletion_reason text,
    version bigint not null default 0 check (version >= 0)
);

create index counter_sale_completed_at_idx on sales.counter_sale(completed_at desc);
create index counter_sale_actor_idx on sales.counter_sale(actor_user_id, completed_at desc);

create table sales.counter_sale_item (
    sale_id uuid not null references sales.counter_sale(id),
    product_variant_id uuid not null,
    product_id uuid not null,
    product_name varchar(255) not null,
    sku varchar(120) not null,
    color varchar(120),
    size varchar(120),
    quantity bigint not null check (quantity > 0),
    unit_price numeric(14,2) not null check (unit_price >= 0),
    unit_cost_snapshot numeric(14,2) not null check (unit_cost_snapshot >= 0),
    line_total numeric(14,2) not null check (line_total = unit_price * quantity),
    primary key (sale_id, product_variant_id)
);

create index counter_sale_item_variant_idx on sales.counter_sale_item(product_variant_id);
