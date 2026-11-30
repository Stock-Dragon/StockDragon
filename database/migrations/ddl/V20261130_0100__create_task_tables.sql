CREATE TABLE task (
    id           UUID          PRIMARY KEY,
    created_at   TIMESTAMP     NOT NULL,
    updated_at   TIMESTAMP     NOT NULL,
    task_key     VARCHAR(64)   NOT NULL UNIQUE,
    name         VARCHAR(255)  NOT NULL,
    description  TEXT,
    available    BOOLEAN       NOT NULL
);

CREATE TABLE task_execution (
    id                      UUID         PRIMARY KEY,
    created_at              TIMESTAMP    NOT NULL,
    updated_at              TIMESTAMP    NOT NULL,
    task_id                 UUID         NOT NULL REFERENCES task (id),
    status                  VARCHAR(32)  NOT NULL,
    triggered_by_user_id    UUID         REFERENCES users (id) ON DELETE SET NULL,
    started_at              TIMESTAMP,
    finished_at             TIMESTAMP,
    progress_done           INT,
    progress_total          INT,
    cancellation_requested  BOOLEAN      NOT NULL,
    error_message           TEXT,
    log                     TEXT
);

CREATE INDEX idx_task_execution_task ON task_execution (task_id, created_at DESC);

CREATE UNIQUE INDEX uq_task_execution_active ON task_execution (task_id)
    WHERE status IN ('PENDING', 'RUNNING');
