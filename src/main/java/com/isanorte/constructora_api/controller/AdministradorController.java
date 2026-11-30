package com.isanorte.constructora_api.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.isanorte.constructora_api.dto.request.ActivoRequest;
import com.isanorte.constructora_api.dto.request.AdministradorCreateRequest;
import com.isanorte.constructora_api.dto.request.AdministradorPasswordRequest;
import com.isanorte.constructora_api.dto.request.AdministradorRolesRequest;
import com.isanorte.constructora_api.dto.request.AdministradorUpdateRequest;
import com.isanorte.constructora_api.dto.response.AdministradorResponse;
import com.isanorte.constructora_api.service.IAdministradorService;

import lombok.RequiredArgsConstructor;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/administradores")
@RequiredArgsConstructor
public class AdministradorController {

    private final IAdministradorService administradorService;

    @GetMapping
    public ResponseEntity<List<AdministradorResponse>> findAll() {
        return ResponseEntity.ok(administradorService.findAllResponse());
    }

    @GetMapping("/{id}")
    public ResponseEntity<AdministradorResponse> findById(@PathVariable UUID id) {
        return ResponseEntity.ok(administradorService.findByIdResponse(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<AdministradorResponse> update(
            @PathVariable UUID id, @Valid @RequestBody AdministradorUpdateRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(administradorService.update(id, request, authentication.getName()));
    }

    @PatchMapping("/{id}/activo")
    public ResponseEntity<AdministradorResponse> updateActivo(
            @PathVariable UUID id, @Valid @RequestBody ActivoRequest request, Authentication authentication) {
        return ResponseEntity.ok(administradorService.updateActivo(id, request, authentication.getName()));
    }

    @GetMapping("/roles")
    public ResponseEntity<List<AdministradorResponse.RolResumen>> findRoles() {
        return ResponseEntity.ok(administradorService.findRoles());
    }

    @PostMapping
    public ResponseEntity<AdministradorResponse> create(@Valid @RequestBody AdministradorCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(administradorService.create(request));
    }

    @PutMapping("/{id}/roles")
    public ResponseEntity<AdministradorResponse> updateRoles(
            @PathVariable UUID id, @Valid @RequestBody AdministradorRolesRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(administradorService.updateRoles(id, request, authentication.getName()));
    }

    @PatchMapping("/{id}/password")
    public ResponseEntity<Void> resetPassword(
            @PathVariable UUID id, @Valid @RequestBody AdministradorPasswordRequest request) {
        administradorService.resetPassword(id, request);
        return ResponseEntity.noContent().build();
    }
}
