USE pedidosdb;
-- Sustituir 123 por el ID real devuelto por Postman.
SELECT id, cliente, producto_codigo, cantidad, precio_unitario, total FROM pedido WHERE id = 123;
