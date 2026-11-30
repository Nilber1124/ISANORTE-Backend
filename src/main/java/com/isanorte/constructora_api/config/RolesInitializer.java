package com.isanorte.constructora_api.config;

import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import com.isanorte.constructora_api.model.Rol;
import com.isanorte.constructora_api.repository.RolRepository;
import com.isanorte.constructora_api.security.RolesPersonal;
import lombok.RequiredArgsConstructor;

/** Crea, si faltan, los roles del personal (administración total, edición de la web y tienda). */
@Component
@Order(1)
@RequiredArgsConstructor
public class RolesInitializer implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(RolesInitializer.class);
    private final RolRepository rolRepository;
    private final AuthProperties properties;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        String admin = properties.adminRole() == null ? "" : properties.adminRole().trim().toUpperCase(Locale.ROOT);
        if (!admin.isBlank()) {
            crearSiFalta(admin, "Acceso total al panel administrativo");
        }
        RolesPersonal.DESCRIPCIONES.forEach(this::crearSiFalta);
    }

    private void crearSiFalta(String nombre, String descripcion) {
        if (rolRepository.findByNombreIgnoreCase(nombre).isEmpty()) {
            rolRepository.save(Rol.builder().nombre(nombre).descripcion(descripcion).activo(true).build());
            log.info("Rol {} creado.", nombre);
        }
    }
}
