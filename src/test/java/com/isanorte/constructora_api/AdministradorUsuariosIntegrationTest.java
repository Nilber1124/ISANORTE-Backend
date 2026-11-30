package com.isanorte.constructora_api;

import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AdministradorUsuariosIntegrationTest {

    private static final String CLAVE = "clave-segura-123";

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper mapper;

    private static RequestPostProcessor admin(String email) {
        return jwt().jwt(token -> token.subject(email)).authorities(() -> "ROLE_ADMINISTRADOR");
    }

    private String rolId(String nombre) throws Exception {
        String json = mockMvc.perform(get("/api/administradores/roles").with(admin("root@test.com")))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        for (JsonNode rol : mapper.readTree(json)) {
            if (nombre.equals(rol.get("nombre").asText())) return rol.get("id").asText();
        }
        throw new AssertionError("No existe el rol " + nombre);
    }

    private JsonNode crear(String email, String rol) throws Exception {
        String body = """
                {"nombre":"Persona","email":"%s","password":"%s","rolIds":["%s"]}""".formatted(email, CLAVE, rolId(rol));
        String json = mockMvc.perform(post("/api/administradores").with(admin("root@test.com"))
                .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return mapper.readTree(json);
    }

    @Test
    @DisplayName("Los roles asignables son administrador, editor web y tienda")
    void listaLosRoles() throws Exception {
        mockMvc.perform(get("/api/administradores/roles").with(admin("root@test.com")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].nombre").value(hasItems("ADMINISTRADOR", "EDITOR_WEB", "TIENDA")));
    }

    @Test
    @DisplayName("Crear un usuario con rol, sin devolver su contraseña")
    void creaUnUsuario() throws Exception {
        JsonNode creado = crear("Tienda1@Test.com", "TIENDA");
        org.junit.jupiter.api.Assertions.assertEquals("tienda1@test.com", creado.get("email").asText());
        org.junit.jupiter.api.Assertions.assertEquals("TIENDA", creado.get("roles").get(0).get("nombre").asText());
        org.junit.jupiter.api.Assertions.assertFalse(creado.has("passwordHash"));
    }

    @Test
    @DisplayName("Rechaza correo repetido, clave corta y roles inexistentes")
    void validaLosDatos() throws Exception {
        crear("dup@test.com", "TIENDA");
        String repetido = """
                {"nombre":"X","email":"dup@test.com","password":"%s","rolIds":["%s"]}""".formatted(CLAVE, rolId("TIENDA"));
        mockMvc.perform(post("/api/administradores").with(admin("root@test.com"))
                .contentType(MediaType.APPLICATION_JSON).content(repetido)).andExpect(status().isConflict());
        String corta = """
                {"nombre":"X","email":"corta@test.com","password":"corta","rolIds":["%s"]}""".formatted(rolId("TIENDA"));
        mockMvc.perform(post("/api/administradores").with(admin("root@test.com"))
                .contentType(MediaType.APPLICATION_JSON).content(corta)).andExpect(status().isBadRequest());
        String sinRol = """
                {"nombre":"X","email":"sinrol@test.com","password":"%s","rolIds":["%s"]}""".formatted(CLAVE, UUID.randomUUID());
        mockMvc.perform(post("/api/administradores").with(admin("root@test.com"))
                .contentType(MediaType.APPLICATION_JSON).content(sinRol)).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Cambiar los roles de un usuario reemplaza los anteriores")
    void cambiaLosRoles() throws Exception {
        JsonNode creado = crear("cambia@test.com", "TIENDA");
        String body = "{\"rolIds\":[\"%s\"]}".formatted(rolId("EDITOR_WEB"));
        mockMvc.perform(put("/api/administradores/{id}/roles", creado.get("id").asText()).with(admin("root@test.com"))
                .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roles.length()").value(1))
                .andExpect(jsonPath("$.roles[0].nombre").value("EDITOR_WEB"));
    }

    @Test
    @DisplayName("Restablecer la contraseña exige 12 caracteres y no la devuelve")
    void restableceLaClave() throws Exception {
        String id = crear("clave@test.com", "TIENDA").get("id").asText();
        mockMvc.perform(patch("/api/administradores/{id}/password", id).with(admin("root@test.com"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"password\":\"corta\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(patch("/api/administradores/{id}/password", id).with(admin("root@test.com"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"password\":\"otra-clave-segura-1\"}"))
                .andExpect(status().isNoContent())
                .andExpect(content().string(not(containsString("otra-clave"))));
    }

    @Test
    @DisplayName("No se puede desactivar a uno mismo ni dejar el sistema sin administrador")
    void protegeAlAdministrador() throws Exception {
        JsonNode otro = crear("otro-admin@test.com", "ADMINISTRADOR");
        String id = otro.get("id").asText();
        // El solicitante es el propio usuario: no puede desactivarse.
        mockMvc.perform(patch("/api/administradores/{id}/activo", id).with(admin("otro-admin@test.com"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"activo\":false}"))
                .andExpect(status().isConflict());
        // Ni quitarse el rol de administrador.
        String soloTienda = "{\"rolIds\":[\"%s\"]}".formatted(rolId("TIENDA"));
        mockMvc.perform(put("/api/administradores/{id}/roles", id).with(admin("otro-admin@test.com"))
                .contentType(MediaType.APPLICATION_JSON).content(soloTienda))
                .andExpect(status().isConflict());
        // Se desactivan uno a uno todos los administradores activos: el último no se puede desactivar.
        String lista = mockMvc.perform(get("/api/administradores").with(admin("root@test.com")))
                .andReturn().getResponse().getContentAsString();
        java.util.List<String> ids = new java.util.ArrayList<>();
        for (JsonNode a : mapper.readTree(lista)) {
            boolean esAdmin = false;
            for (JsonNode r : a.get("roles")) esAdmin |= "ADMINISTRADOR".equals(r.get("nombre").asText());
            if (esAdmin && a.get("activo").asBoolean()) ids.add(a.get("id").asText());
        }
        for (int i = 0; i < ids.size(); i++) {
            var resultado = mockMvc.perform(patch("/api/administradores/{id}/activo", ids.get(i))
                    .with(admin("root@test.com")).contentType(MediaType.APPLICATION_JSON)
                    .content("{\"activo\":false}")).andReturn().getResponse().getStatus();
            org.junit.jupiter.api.Assertions.assertEquals(i < ids.size() - 1 ? 200 : 409, resultado);
        }
    }

    @Test
    @DisplayName("Un usuario con rol de personal puede iniciar sesión y recibe su rol")
    void personalPuedeIniciarSesion() throws Exception {
        crear("login-tienda@test.com", "TIENDA");
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"login-tienda@test.com\",\"password\":\"%s\"}".formatted(CLAVE)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usuario.roles[0]").value("TIENDA"));
    }
}
