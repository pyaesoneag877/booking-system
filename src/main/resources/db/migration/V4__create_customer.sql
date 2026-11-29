CREATE TABLE customer (
                          id              BIGSERIAL    PRIMARY KEY,
                          organization_id BIGINT       NOT NULL REFERENCES organization (id),
                          full_name       VARCHAR(150) NOT NULL,
                          email           VARCHAR(150) NOT NULL,
                          phone           VARCHAR(30),
                          created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
                          updated_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
                          CONSTRAINT uq_customer_org_email UNIQUE (organization_id, email)
);