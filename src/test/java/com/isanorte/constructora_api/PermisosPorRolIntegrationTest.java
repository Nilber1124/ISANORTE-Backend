package com.isanorte.constructora_api;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PermisosPorRolIntegrationTest {

    @Autowired private MockMvc mockMvc;

    private static RequestPostProcessor como(String rol) {
        return jwt().authorities(() -> "ROLE_" + rol);
    }

    @Test
    @DisplayName("El administrador entra a todas las áreas, incluida la gestión de usuarios")
    void administradorEntraATodo() throws Exception {
        for (String ruta : new String[] { "/api/faqs", "/api/pedidos", "/api/administradores", "/api/empresa" }) {
            mockMvc.perform(get(ruta).with(como("ADMINISTRADOR"))).andExpect(status().isOk());
        }
    }

    @Test
    @DisplayName("El editor web llega al contenido de la web y no a la tienda ni a los usuarios")
    void editorWebSoloContenidoWeb() throws Exception {
        mockMvc.perform(get("/api/faqs").with(como("EDITOR_WEB"))).andExpect(status().isOk());
        mockMvc.perform(get("/api/servicios").with(como("EDITOR_WEB"))).andExpect(status().isOk());
        mockMvc.perform(get("/api/pedidos").with(como("EDITOR_WEB"))).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/ventas").with(como("EDITOR_WEB"))).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/administradores").with(como("EDITOR_WEB"))).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("El rol de tienda llega a productos, pedidos y ventas y no al contenido de la web")
    void tiendaSoloTienda() throws Exception {
        mockMvc.perform(get("/api/pedidos").with(como("TIENDA"))).andExpect(status().isOk());
        mockMvc.perform(get("/api/ventas").with(como("TIENDA"))).andExpect(status().isOk());
        mockMvc.perform(get("/api/categorias").with(como("TIENDA"))).andExpect(status().isOk());
        mockMvc.perform(get("/api/faqs").with(como("TIENDA"))).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/isadecor/hero").with(como("TIENDA"))).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/administradores").with(como("TIENDA"))).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Quien solo lee el catálogo compartido no puede modificarlo ni tocar la empresa")
    void lecturaCompartidaNoPermiteEscribir() throws Exception {
        mockMvc.perform(get("/api/productos").with(como("EDITOR_WEB"))).andExpect(status().isOk());
        mockMvc.perform(post("/api/categorias").with(como("EDITOR_WEB")).contentType(MediaType.APPLICATION_JSON)
                .content("{}")).andExpect(status().isForbidden());
        mockMvc.perform(post("/api/productos").with(como("EDITOR_WEB")).contentType(MediaType.APPLICATION_JSON)
                .content("{}")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/empresa").with(como("TIENDA"))).andExpect(status().isOk());
        mockMvc.perform(post("/api/empresa").with(como("TIENDA")).contentType(MediaType.APPLICATION_JSON)
                .content("{}")).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Un cliente de la tienda no entra a ninguna parte del panel")
    void clienteNoEntraAlPanel() throws Exception {
        for (String ruta : new String[] { "/api/faqs", "/api/pedidos", "/api/notificaciones", "/api/administradores" }) {
            mockMvc.perform(get(ruta).with(como("CLIENTE"))).andExpect(status().isForbidden());
        }
    }
}
