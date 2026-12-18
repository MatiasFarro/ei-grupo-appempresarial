package com.isil.edu.pe.spedidos.controller;

import com.isil.edu.pe.spedidos.exception.PedidosRemotoException;
import com.isil.edu.pe.spedidos.exception.RevisionPedidoException;
import com.isil.edu.pe.spedidos.service.SupervisionRemotoService;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/supervision/pedidos")
public class SupervisionPedidoController {

  private static final Logger log = LoggerFactory.getLogger(SupervisionPedidoController.class);
  private static final String VISTA = "supervision-pedidos";

  private final SupervisionRemotoService supervisionService;

  public SupervisionPedidoController(SupervisionRemotoService supervisionService) {
    this.supervisionService = supervisionService;
  }

  @GetMapping
  public String listar(@RequestParam(name = "estado", defaultValue = "") String estado,
      Authentication authentication, Model model, HttpServletResponse response) {
    try {
      cargarVista(model, normalizarEstado(estado), authentication);
      return VISTA;
    } catch (PedidosRemotoException e) {
      return servicioNoDisponible(model, response, e.getMessage());
    } catch (RuntimeException e) {
      log.error("Error inesperado al cargar la supervisión de pedidos.", e);
      return errorGeneral(model, response);
    }
  }

  @PostMapping("/{id}/revisar")
  public String revisar(@PathVariable Long id,
      @RequestParam(name = "observacion", defaultValue = "") String observacion,
      Authentication authentication, Model model, HttpServletResponse response,
      RedirectAttributes redirectAttributes) {
    String texto = observacion.trim();
    if (texto.isEmpty()) {
      return errorNegocio(HttpStatus.BAD_REQUEST, "La observación es obligatoria.",
          id, observacion, authentication, model, response);
    }
    try {
      supervisionService.revisar(id, texto);
      redirectAttributes.addFlashAttribute("exito", "Pedido #" + id + " revisado correctamente.");
      return "redirect:/supervision/pedidos";           // PRG
    } catch (RevisionPedidoException e) {
      return errorNegocio(e.getStatus(), e.getMessage(), id, observacion, authentication, model, response);
    } catch (PedidosRemotoException e) {
      return servicioNoDisponible(model, response, e.getMessage());
    } catch (RuntimeException e) {
      log.error("Error inesperado al revisar el pedido {}.", id, e);
      return errorGeneral(model, response);
    }
  }

  // ---------------- auxiliares ----------------

  private void cargarVista(Model model, String estado, Authentication authentication) {
    model.addAttribute("revisiones", supervisionService.listarRevisiones(estado));
    model.addAttribute("resumen", supervisionService.obtenerResumen());
    model.addAttribute("estado", estado);
    model.addAttribute("puedeRevisar", esOperador(authentication));
  }

  private String errorNegocio(HttpStatus status, String mensaje, Long id, String observacion,
      Authentication authentication, Model model, HttpServletResponse response) {
    response.setStatus(status.value());
    model.addAttribute("error", mensaje);
    model.addAttribute("pedidoConError", id);
    model.addAttribute("observacionIngresada", observacion);
    try {
      cargarVista(model, "", authentication);
      return VISTA;
    } catch (PedidosRemotoException e) {
      return servicioNoDisponible(model, response, e.getMessage());
    }
  }

  private String servicioNoDisponible(Model model, HttpServletResponse response, String mensaje) {
    response.setStatus(HttpStatus.SERVICE_UNAVAILABLE.value());
    model.addAttribute("error", mensaje);
    return "error";
  }

  private String errorGeneral(Model model, HttpServletResponse response) {
    response.setStatus(HttpStatus.INTERNAL_SERVER_ERROR.value());
    model.addAttribute("error", "Ocurrió un error interno al procesar la solicitud.");
    return "error";
  }

  private String normalizarEstado(String estado) {
    String valor = estado == null ? "" : estado.trim().toUpperCase();
    return ("PENDIENTE".equals(valor) || "REVISADO".equals(valor)) ? valor : "";
  }

  private boolean esOperador(Authentication authentication) {
    return authentication != null && authentication.getAuthorities().stream()
        .anyMatch(a -> "ROLE_OPERADOR".equals(a.getAuthority()));
  }
}
