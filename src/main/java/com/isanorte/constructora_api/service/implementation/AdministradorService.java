package com.isanorte.constructora_api.service.implementation;

import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.isanorte.constructora_api.dto.request.ActivoRequest;
import com.isanorte.constructora_api.config.AuthProperties;
import com.isanorte.constructora_api.dto.request.AdministradorCreateRequest;
import com.isanorte.constructora_api.dto.request.AdministradorPasswordRequest;
import com.isanorte.constructora_api.dto.request.AdministradorRolesRequest;
import com.isanorte.constructora_api.dto.request.AdministradorUpdateRequest;
import com.isanorte.constructora_api.dto.response.AdministradorResponse;
import com.isanorte.constructora_api.exception.ModelNotFoundException;
import com.isanorte.constructora_api.mapper.AdministradorMapper;
import com.isanorte.constructora_api.model.Administrador;
import com.isanorte.constructora_api.model.Rol;
import com.isanorte.constructora_api.repository.AdministradorRepository;
import com.isanorte.constructora_api.repository.IGenericRepository;
import com.isanorte.constructora_api.repository.RolRepository;
import com.isanorte.constructora_api.service.IAdministradorService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AdministradorService extends GenericService<Administrador, UUID> implements IAdministradorService {

    private final AdministradorRepository administradorRepository;
    private final AdministradorMapper administradorMapper;
    private final RolRepository rolRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthProperties authProperties;

    @Override
    protected IGenericRepository<Administrador, UUID> getRepo() {
        return administradorRepository;
    }

    @Override
    public Administrador findByEmail(String email) {
        Administrador administrador = administradorRepository.findByEmail(email)
                .orElseThrow(() -> new ModelNotFoundException("Administrador no encontrado con email: " + email));
        initializeForResponse(administrador);
        return administrador;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Administrador> findAll() {
        List<Administrador> administradores = super.findAll();
        administradores.forEach(this::initializeForResponse);
        return administradores;
    }

    @Override
    @Transactional(readOnly = true)
    public Administrador findById(UUID id) {
        Administrador administrador = super.findById(id);
        initializeForResponse(administrador);
        return administrador;
    }

    @Override
    @Transactional(readOnly = true)
    public List<AdministradorResponse> findAllResponse() {
        return super.findAll().stream().map(administradorMapper::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public AdministradorResponse findByIdResponse(UUID id) {
        return administradorMapper.toResponse(super.findById(id));
    }

    @Override
    @Transactional
    public AdministradorResponse update(UUID id, AdministradorUpdateRequest request, String solicitante) {
        Administrador administrador = super.findById(id);
        if (!Boolean.TRUE.equals(request.activo()) && Boolean.TRUE.equals(administrador.getActivo())) {
            if (administrador.getEmail().equalsIgnoreCase(solicitante)) {
                throw new IllegalStateException("No puedes desactivar tu propio usuario.");
            }
            asegurarOtroAdministrador(administrador);
        }
        if (administradorRepository.existsByEmailAndIdNot(request.email(), id)) {
            throw new IllegalStateException("Ya existe un administrador con email: " + request.email());
        }
        administradorMapper.updateEntity(request, administrador);
        return administradorMapper.toResponse(administradorRepository.saveAndFlush(administrador));
    }

    @Override
    @Transactional
    public AdministradorResponse updateActivo(UUID id, ActivoRequest request, String solicitante) {
        Administrador administrador = super.findById(id);
        if (!Boolean.TRUE.equals(request.activo())) {
            if (administrador.getEmail().equalsIgnoreCase(solicitante)) {
                throw new IllegalStateException("No puedes desactivar tu propio usuario.");
            }
            asegurarOtroAdministrador(administrador);
        }
        administrador.setActivo(request.activo());
        return administradorMapper.toResponse(administradorRepository.saveAndFlush(administrador));
    }

    @Override
    @Transactional
    public AdministradorResponse create(AdministradorCreateRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (administradorRepository.findByEmailIgnoreCase(email).isPresent()) {
            throw new IllegalStateException("Ya existe un usuario con el correo " + email + ".");
        }
        validarClave(request.password());
        Administrador administrador = Administrador.builder()
                .nombre(request.nombre().trim())
                .apellido(blankToNull(request.apellido()))
                .email(email)
                .telefono(blankToNull(request.telefono()))
                .passwordHash(passwordEncoder.encode(request.password()))
                .activo(true)
                .build();
        cargarRoles(request.rolIds()).forEach(administrador::addRol);
        return administradorMapper.toResponse(administradorRepository.saveAndFlush(administrador));
    }

    @Override
    @Transactional
    public AdministradorResponse updateRoles(UUID id, AdministradorRolesRequest request, String solicitante) {
        Administrador administrador = super.findById(id);
        Set<Rol> nuevos = cargarRoles(request.rolIds());
        boolean seguiraSiendoAdmin = nuevos.stream().anyMatch(this::esRolAdministrador);
        if (!seguiraSiendoAdmin && administrador.getRoles().stream().anyMatch(this::esRolAdministrador)) {
            if (administrador.getEmail().equalsIgnoreCase(solicitante)) {
                throw new IllegalStateException("No puedes quitarte a ti mismo el rol de administrador.");
            }
            asegurarOtroAdministrador(administrador);
        }
        new HashSet<>(administrador.getRoles()).forEach(administrador::removeRol);
        nuevos.forEach(administrador::addRol);
        return administradorMapper.toResponse(administradorRepository.saveAndFlush(administrador));
    }

    @Override
    @Transactional
    public void resetPassword(UUID id, AdministradorPasswordRequest request) {
        Administrador administrador = super.findById(id);
        validarClave(request.password());
        administrador.setPasswordHash(passwordEncoder.encode(request.password()));
        administradorRepository.saveAndFlush(administrador);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AdministradorResponse.RolResumen> findRoles() {
        return rolRepository.findAll().stream()
                .filter(rol -> Boolean.TRUE.equals(rol.getActivo()))
                .sorted(Comparator.comparing((Rol rol) -> !esRolAdministrador(rol)).thenComparing(Rol::getNombre))
                .map(administradorMapper::toRolResumen)
                .toList();
    }

    private Set<Rol> cargarRoles(Set<UUID> ids) {
        Set<Rol> roles = new HashSet<>(rolRepository.findAllById(ids));
        if (roles.size() != ids.size()) {
            throw new IllegalArgumentException("Alguno de los roles indicados no existe.");
        }
        if (roles.stream().anyMatch(rol -> !Boolean.TRUE.equals(rol.getActivo()))) {
            throw new IllegalStateException("No se puede asignar un rol inactivo.");
        }
        return roles;
    }

    private boolean esRolAdministrador(Rol rol) {
        return rol.getNombre().equalsIgnoreCase(authProperties.adminRole());
    }

    /** Siempre debe quedar al menos otro administrador activo con acceso total. */
    private void asegurarOtroAdministrador(Administrador afectado) {
        if (afectado.getRoles().stream().noneMatch(this::esRolAdministrador)
                || !Boolean.TRUE.equals(afectado.getActivo())) {
            return;
        }
        boolean hayOtro = administradorRepository.findAll().stream()
                .filter(a -> !a.getId().equals(afectado.getId()))
                .filter(a -> Boolean.TRUE.equals(a.getActivo()))
                .anyMatch(a -> a.getRoles().stream().anyMatch(this::esRolAdministrador));
        if (!hayOtro) {
            throw new IllegalStateException("Debe quedar al menos un administrador activo con acceso total.");
        }
    }

    private static void validarClave(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("La contraseña no puede superar los 72 bytes.");
        }
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private void initializeForResponse(Administrador administrador) {
        administrador.getRoles().size();
    }
}
