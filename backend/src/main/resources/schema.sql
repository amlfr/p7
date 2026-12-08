-- Runs after Hibernate generates the schema: a partial index can't be expressed with annotations.
-- One open conversation per client, enforced by the database even when opened concurrently.
CREATE UNIQUE INDEX IF NOT EXISTS conversation_open_unique
    ON conversation (client_id) WHERE status <> 'CLOSED';
