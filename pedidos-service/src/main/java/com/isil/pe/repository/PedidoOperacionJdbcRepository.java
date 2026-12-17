package com.isil.pe.repository;

import com.isil.pe.service.dto.RevisionPedidoDto;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * Operaciones JDBC parametrizadas relacionadas con pedidos y revisiones.
 */
@Repository
public class PedidoOperacionJdbcRepository {

  private final JdbcTemplate jdbcTemplate;

  public PedidoOperacionJdbcRepository(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  public int actualizarPrecioUnitario(long pedidoId, BigDecimal nuevoPrecioUnitario) {
    String sql = "UPDATE pedido SET precio_unitario = ? WHERE id = ?";
    return jdbcTemplate.update(sql, nuevoPrecioUnitario, pedidoId);
  }

  public int recalcularTotalPedido(long pedidoId) {
    String sql = "UPDATE pedido SET total = precio_unitario * cantidad WHERE id = ?";
    return jdbcTemplate.update(sql, pedidoId);
  }

  /**
   * Marca únicamente pedidos pendientes. La condición evita que dos solicitudes
   * concurrentes puedan revisar el mismo pedido.
   */
  public int marcarComoRevisadoSiPendiente(long pedidoId) {
    String sql = "UPDATE pedido SET revisado = TRUE WHERE id = ? AND revisado = FALSE";
    return jdbcTemplate.update(sql, pedidoId);
  }

  public boolean existePedido(long pedidoId) {
    Integer cantidad = jdbcTemplate.queryForObject(
        "SELECT COUNT(*) FROM pedido WHERE id = ?", Integer.class, pedidoId);
    return cantidad != null && cantidad > 0;
  }

  public int insertarRevision(long pedidoId, String observacion) {
    String sql = """
        INSERT INTO pedido_revision (pedido_id, observacion, fecha_revision)
        VALUES (?, ?, CURRENT_TIMESTAMP)
        """;
    return jdbcTemplate.update(sql, pedidoId, observacion);
  }

  public Optional<Boolean> obtenerEstadoRevisado(long pedidoId) {
    List<Boolean> resultados = jdbcTemplate.query(
        "SELECT revisado FROM pedido WHERE id = ?",
        (rs, rowNum) -> rs.getBoolean("revisado"),
        pedidoId);
    return resultados.stream().findFirst();
  }

  /**
   * Devuelve pedidos con o sin revisión. PENDIENTE incluye registros sin fila
   * en pedido_revision; REVISADO incluye los que tienen revisión.
   */
  public List<RevisionPedidoDto> listarRevisiones(String estado) {
    StringBuilder sql = new StringBuilder("""
        SELECT p.id AS pedido_id,
               p.cliente,
               p.producto_codigo,
               p.total,
               p.revisado,
               pr.observacion,
               pr.fecha_revision
          FROM pedido p
          LEFT JOIN pedido_revision pr ON pr.pedido_id = p.id
        """);

    if ("REVISADO".equals(estado)) {
      sql.append(" WHERE p.revisado = TRUE");
    } else if ("PENDIENTE".equals(estado)) {
      sql.append(" WHERE p.revisado = FALSE");
    }
    sql.append(" ORDER BY p.id DESC");

    return jdbcTemplate.query(sql.toString(), (rs, rowNum) -> {
      Timestamp fecha = rs.getTimestamp("fecha_revision");
      return new RevisionPedidoDto(
          rs.getLong("pedido_id"),
          rs.getString("cliente"),
          rs.getString("producto_codigo"),
          rs.getBigDecimal("total"),
          rs.getBoolean("revisado"),
          rs.getString("observacion"),
          fecha == null ? null : fecha.toLocalDateTime());
    });
  }
}
