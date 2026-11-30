CREATE TABLE app_user (
                          id              BIGSERIAL    PRIMARY KEY,
                          organization_id BIGINT       NOT NULL REFERENCES organization (id),
                          full_name       VARCHAR(150) NOT NULL,
                          email           VARCHAR(150) NOT NULL UNIQUE,
                          password_hash   VARCHAR(100) NOT NULL,
                          role            VARCHAR(20)  NOT NULL,
                          enabled         BOOLEAN      NOT NULL DEFAULT TRUE,
                          created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
                          updated_at      TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_app_user_org ON app_user (organization_id);