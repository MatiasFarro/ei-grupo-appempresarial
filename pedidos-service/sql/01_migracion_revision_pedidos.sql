-- Ejecutar una sola vez sobre la base pedidosdb antes de iniciar pedidos-service.
-- La columna comienza en FALSE para todos los pedidos existentes.
ALTER TABLE pedido
    ADD COLUMN revisado BOOLEAN NOT NULL DEFAULT FALSE;

-- Una sola revisión por pedido. La FK garantiza que la revisión pertenezca
-- a un pedido existente. Si se elimina un pedido, se elimina su revisión.
CREATE TABLE pedido_revision (
    id BIGINT NOT NULL AUTO_INCREMENT,
    pedido_id BIGINT NOT NULL,
    observacion VARCHAR(500) NOT NULL,
    fecha_revision DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_pedido_revision PRIMARY KEY (id),
    CONSTRAINT uk_pedido_revision_pedido UNIQUE (pedido_id),
    CONSTRAINT fk_pedido_revision_pedido
        FOREIGN KEY (pedido_id) REFERENCES pedido(id)
);
