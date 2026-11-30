package com.isanorte.constructora_api.dto.request;

import java.util.Set;
import java.util.UUID;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

public record AdministradorCreateRequest(
    @NotBlank @Size(max = 120) String nombre,
    @Size(max = 120) String apellido,
    @NotBlank @Email @Size(max = 150) String email,
    @Size(max = 30) String telefono,
    @NotBlank @Size(min = 12, max = 72) String password,
    @NotEmpty Set<UUID> rolIds) {
}
