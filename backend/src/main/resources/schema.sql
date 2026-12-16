CREATE TABLE IF NOT EXISTS users (
    user_id         SERIAL PRIMARY KEY,
    name            VARCHAR(100),
    mobile          VARCHAR(16) NOT NULL UNIQUE,
    role            VARCHAR(10) NOT NULL DEFAULT 'customer'
                    CHECK (role IN ('customer', 'staff', 'admin')),
    priority_status VARCHAR(20) NOT NULL DEFAULT 'none',
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);
