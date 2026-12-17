package com.isil.edu.pe.pedidos.reportes.controller;

import com.isil.edu.pe.pedidos.reportes.client.dto.RevisionPedidoDto;
import com.isil.edu.pe.pedidos.reportes.controller.dto.EstadisticasRevisionDto;
import com.isil.edu.pe.pedidos.reportes.service.RevisionReporteService;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Rutas internas de Reportes. El Gateway publica:
 * <ul>
 *   <li>/api/v1/reportes/revisiones?estado= → /pedidos-reportes-service/api/v1/pedidos/revisiones</li>
 *   <li>/api/v1/reportes/estadisticas/revisiones → /pedidos-reportes-service/api/v1/pedidos/estadisticas/revisiones</li>
 * </ul>
 * Las rutas literales tienen prioridad sobre /api/v1/pedidos/{id}, así que las previas siguen funcionando.
 */
@RestController
@RequestMapping("/api/v1/pedidos")
public class RevisionReporteController {

  private final RevisionReporteService service;

  public RevisionReporteController(RevisionReporteService service) {
    this.service = service;
  }

  @GetMapping(value = "/revisiones", produces = MediaType.APPLICATION_JSON_VALUE)
  public List<RevisionPedidoDto> listar(@RequestParam(name = "estado", required = false) String estado) {
    return service.listar(estado);
  }

  @GetMapping(value = "/estadisticas/revisiones", produces = MediaType.APPLICATION_JSON_VALUE)
  public EstadisticasRevisionDto estadisticas() {
    return service.estadisticas();
  }
}
