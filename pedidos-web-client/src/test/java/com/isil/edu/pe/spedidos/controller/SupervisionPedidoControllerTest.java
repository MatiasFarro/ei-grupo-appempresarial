package com.isil.edu.pe.spedidos.controller;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import com.isil.edu.pe.spedidos.controller.dto.ResumenRevisionDto;
import com.isil.edu.pe.spedidos.exception.PedidosRemotoException;
import com.isil.edu.pe.spedidos.exception.RevisionPedidoException;
import com.isil.edu.pe.spedidos.service.SupervisionRemotoService;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
@ActiveProfiles("test")
class SupervisionPedidoControllerTest {

  private MockMvc mockMvc;

  @Autowired
  private WebApplicationContext context;

  @MockitoBean
  private SupervisionRemotoService supervisionService;

  @BeforeEach
  void setUp() {
    mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
  }

  @Test
  @DisplayName("Muestra la supervisión con resumen para CONSULTA, sin permiso para revisar")
  void muestraSupervisionParaConsulta() throws Exception {
    when(supervisionService.listarRevisiones("")).thenReturn(List.of());
    when(supervisionService.obtenerResumen()).thenReturn(new ResumenRevisionDto());

    mockMvc.perform(get("/supervision/pedidos").with(user("consulta").roles("CONSULTA")))
        .andExpect(status().isOk())
        .andExpect(view().name("supervision-pedidos"))
        .andExpect(model().attributeExists("revisiones", "resumen", "estado"))
        .andExpect(model().attribute("puedeRevisar", false));
  }

  @Test
  @DisplayName("Revisión válida: llama al servicio y redirige (PRG) con mensaje de éxito")
  void revisionValidaRedirigeConPrg() throws Exception {
    mockMvc.perform(post("/supervision/pedidos/5/revisar")
            .with(user("operador").roles("OPERADOR")).with(csrf())
            .param("observacion", "Conforme"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/supervision/pedidos"))
        .andExpect(flash().attributeExists("exito"));

    verify(supervisionService).revisar(5L, "Conforme");
  }

  @Test
  @DisplayName("Pedido ya revisado: responde 409 con mensaje comprensible")
  void pedidoYaRevisadoResponde409() throws Exception {
    doThrow(new RevisionPedidoException(HttpStatus.CONFLICT, "El pedido #5 ya fue revisado.", null))
        .when(supervisionService).revisar(5L, "Conforme");

    mockMvc.perform(post("/supervision/pedidos/5/revisar")
            .with(user("operador").roles("OPERADOR")).with(csrf())
            .param("observacion", "Conforme"))
        .andExpect(status().isConflict())
        .andExpect(view().name("supervision-pedidos"))
        .andExpect(model().attribute("error", "El pedido #5 ya fue revisado."));
  }

  @Test
  @DisplayName("Observación vacía: 400 y no se llama al servicio remoto")
  void observacionVaciaResponde400SinLlamarAlServicio() throws Exception {
    mockMvc.perform(post("/supervision/pedidos/5/revisar")
            .with(user("operador").roles("OPERADOR")).with(csrf())
            .param("observacion", "   "))
        .andExpect(status().isBadRequest())
        .andExpect(view().name("supervision-pedidos"));

    verify(supervisionService, never()).revisar(anyLong(), anyString());
  }

  @Test
  @DisplayName("CONSULTA no puede revisar: 403 aunque envíe un CSRF válido")
  void consultaNoPuedeRevisar() throws Exception {
    mockMvc.perform(post("/supervision/pedidos/5/revisar")
            .with(user("consulta").roles("CONSULTA")).with(csrf())
            .param("observacion", "Conforme"))
        .andExpect(status().isForbidden());

    verify(supervisionService, never()).revisar(anyLong(), anyString());
  }

  @Test
  @DisplayName("Gateway o Reportes caídos: 503 con vista de error, sin trazas técnicas")
  void servicioNoDisponibleResponde503() throws Exception {
    when(supervisionService.listarRevisiones("")).thenThrow(new PedidosRemotoException("No disponible", null));

    mockMvc.perform(get("/supervision/pedidos").with(user("operador").roles("OPERADOR")))
        .andExpect(status().isServiceUnavailable())
        .andExpect(view().name("error"));
  }
}
