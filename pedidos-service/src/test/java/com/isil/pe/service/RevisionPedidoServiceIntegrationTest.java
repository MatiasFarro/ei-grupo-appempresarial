package com.isil.pe.service;

import static org.junit.jupiter.api.Assertions.*;

import com.isil.pe.controller.dto.RevisionCreadaResponse;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.TestPropertySource;

/** Pruebas de integración con H2: commit real y rollback real de JDBC. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@TestPropertySource(properties = {
    "spring.datasource.url=jdbc:h2:mem:revisiondb;DB_CLOSE_DELAY=-1;MODE=MySQL",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=none",
    "spring.cloud.discovery.enabled=false",
    "eureka.client.enabled=false"
})
class RevisionPedidoServiceIntegrationTest {

  @Autowired private RevisionPedidoService service;
  @Autowired private JdbcTemplate jdbc;

  @BeforeEach
  void prepararBase() {
    jdbc.execute("DROP TABLE IF EXISTS pedido_revision");
    jdbc.execute("DROP TABLE IF EXISTS pedido");
    jdbc.execute("CREATE TABLE pedido (id BIGINT AUTO_INCREMENT PRIMARY KEY, cliente VARCHAR(120) NOT NULL, "
        + "producto_codigo VARCHAR(30) NOT NULL, producto_nombre VARCHAR(120) NOT NULL, "
        + "precio_unitario DECIMAL(12,2) NOT NULL, cantidad INT NOT NULL, total DECIMAL(12,2) NOT NULL, "
        + "fecha TIMESTAMP NOT NULL, revisado BOOLEAN NOT NULL DEFAULT FALSE)");
    // La restricción CHECK permite provocar un fallo determinista después del UPDATE.
    jdbc.execute("CREATE TABLE pedido_revision (id BIGINT AUTO_INCREMENT PRIMARY KEY, pedido_id BIGINT NOT NULL UNIQUE, "
        + "observacion VARCHAR(500) NOT NULL CHECK (observacion <> 'FORZAR_FALLO'), "
        + "fecha_revision TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, "
        + "CONSTRAINT fk_revision_pedido FOREIGN KEY (pedido_id) REFERENCES pedido(id))");
    jdbc.update("INSERT INTO pedido(cliente, producto_codigo, producto_nombre, precio_unitario, cantidad, total, fecha, revisado) "
        + "VALUES (?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP, FALSE)",
        "Cliente prueba", "P-001", "Producto prueba", new BigDecimal("10.00"), 2, new BigDecimal("20.00"));
  }

  @Test
  void revisionValidaHaceCommitReal() {
    RevisionCreadaResponse respuesta = service.revisarPedido(1L, "Conforme");

    assertEquals(1L, respuesta.pedidoId());
    assertTrue(respuesta.revisado());
    assertEquals(Boolean.TRUE, jdbc.queryForObject("SELECT revisado FROM pedido WHERE id = 1", Boolean.class));
    assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM pedido_revision WHERE pedido_id = 1", Integer.class));
  }

  @Test
  void falloAlInsertarProvocaRollbackRealDelUpdate() {
    assertThrows(DataIntegrityViolationException.class,
        () -> service.revisarPedido(1L, "FORZAR_FALLO"));

    assertEquals(Boolean.FALSE, jdbc.queryForObject("SELECT revisado FROM pedido WHERE id = 1", Boolean.class));
    assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM pedido_revision", Integer.class));
  }
}
