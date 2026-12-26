CREATE TABLE app_users (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    actor_id UUID,

    role VARCHAR(20) NOT NULL,

    phone VARCHAR(20) NOT NULL,

    password_hash VARCHAR(255) NOT NULL,

    enabled BOOLEAN NOT NULL DEFAULT TRUE,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_app_users_role
        CHECK (role IN ('CUSTOMER', 'RESTAURANT', 'RIDER', 'ADMIN')),

    CONSTRAINT chk_app_users_actor
        CHECK (
            (role = 'ADMIN' AND actor_id IS NULL)
            OR
            (role <> 'ADMIN' AND actor_id IS NOT NULL)
        ),

    CONSTRAINT uq_app_users_role_phone
        UNIQUE (role, phone),

    CONSTRAINT uq_app_users_role_actor
        UNIQUE (role, actor_id)
);