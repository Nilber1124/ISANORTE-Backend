package com.isanorte.constructora_api.dto.request;

import java.util.Set;
import java.util.UUID;

import jakarta.validation.constraints.NotEmpty;

public record AdministradorRolesRequest(@NotEmpty Set<UUID> rolIds) {
}
