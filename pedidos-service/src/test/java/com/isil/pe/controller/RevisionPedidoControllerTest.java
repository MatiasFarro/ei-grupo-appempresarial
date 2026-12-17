package com.isil.pe.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

/** Verifica el contrato HTTP de revisión duplicada mediante MockMvc. */
@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
    "spring.datasource.url=jdbc:h2:mem:revisionhttpdb;DB_CLOSE_DELAY=-1;MODE=MySQL",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=none",
    "spring.cloud.discovery.enabled=false",
    "eureka.client.enabled=false"
})
class RevisionPedidoControllerTest {

  @Autowired private MockMvc mockMvc;
  @Autowired private JdbcTemplate jdbc;

  @BeforeEach
  void prepararBase() {
    jdbc.execute("DROP TABLE IF EXISTS pedido_revision");
    jdbc.execute("DROP TABLE IF EXISTS pedido");
    jdbc.execute("CREATE TABLE pedido (id BIGINT AUTO_INCREMENT PRIMARY KEY, cliente VARCHAR(120) NOT NULL, "
        + "producto_codigo VARCHAR(30) NOT NULL, producto_nombre VARCHAR(120) NOT NULL, "
        + "precio_unitario DECIMAL(12,2) NOT NULL, cantidad INT NOT NULL, total DECIMAL(12,2) NOT NULL, "
        + "fecha TIMESTAMP NOT NULL, revisado BOOLEAN NOT NULL DEFAULT FALSE)");
    jdbc.execute("CREATE TABLE pedido_revision (id BIGINT AUTO_INCREMENT PRIMARY KEY, pedido_id BIGINT NOT NULL UNIQUE, "
        + "observacion VARCHAR(500) NOT NULL, fecha_revision TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, "
        + "CONSTRAINT fk_revision_pedido FOREIGN KEY (pedido_id) REFERENCES pedido(id))");
    jdbc.update("INSERT INTO pedido(cliente, producto_codigo, producto_nombre, precio_unitario, cantidad, total, fecha, revisado) "
        + "VALUES ('Cliente HTTP', 'P-HTTP', 'Producto HTTP', 5.00, 1, 5.00, CURRENT_TIMESTAMP, TRUE)");
    jdbc.update("INSERT INTO pedido_revision(pedido_id, observacion) VALUES (1, 'Primera revisión')");
  }

  @Test
  void pedidoRevisadoDevuelve409() throws Exception {
    mockMvc.perform(post("/api/v1/pedidos/1/revisiones")
        .contentType("application/json")
        .content("{\"observacion\":\"Intento duplicado\"}"))
        .andExpect(status().isConflict());
  }
}
