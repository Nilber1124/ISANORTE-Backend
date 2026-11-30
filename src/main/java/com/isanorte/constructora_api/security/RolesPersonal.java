package com.isanorte.constructora_api.security;

import java.util.Map;
import java.util.Set;

/**
 * Roles del personal que entra al panel administrativo. El rol de administración total lo define
 * {@code app.auth.admin-role} (por defecto {@code ADMINISTRADOR}); los otros dos son fijos.
 */
public final class RolesPersonal {
    /** Edita el contenido de la web: landing, proyectos, servicios, textos y Home de ISADECOR. */
    public static final String EDITOR_WEB = "EDITOR_WEB";
    /** Gestiona la tienda: productos, categorías, pedidos, ventas y reseñas. */
    public static final String TIENDA = "TIENDA";

    /** Descripción que se muestra al asignar cada rol. */
    public static final Map<String, String> DESCRIPCIONES = Map.of(
            EDITOR_WEB, "Edita el contenido de la web: landing, proyectos, servicios, textos y Home de ISADECOR",
            TIENDA, "Gestiona la tienda: productos, categorías, pedidos, ventas y reseñas");

    public static final Set<String> FIJOS = Set.of(EDITOR_WEB, TIENDA);

    private RolesPersonal() {
    }
}
