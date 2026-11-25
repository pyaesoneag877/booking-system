CREATE TABLE organization (
                              id         BIGSERIAL PRIMARY KEY,
                              name       VARCHAR(150) NOT NULL,
                              slug       VARCHAR(100) NOT NULL UNIQUE,
                              created_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);