CREATE TABLE resource (
                          id              BIGSERIAL    PRIMARY KEY,
                          organization_id BIGINT       NOT NULL REFERENCES organization (id),
                          name            VARCHAR(150) NOT NULL,
                          type            VARCHAR(30)  NOT NULL,
                          description     VARCHAR(500),
                          capacity        INT,
                          active          BOOLEAN      NOT NULL DEFAULT TRUE,
                          created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
                          updated_at      TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_resource_organization ON resource (organization_id);