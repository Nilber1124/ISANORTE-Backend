package com.isanorte.constructora_api.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AdministradorPasswordRequest(@NotBlank @Size(min = 12, max = 72) String password) {
}
