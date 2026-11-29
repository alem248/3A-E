package com.tecsup.clima.seguridad;

import java.util.Objects;
import java.util.Optional;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.tecsup.clima.persistence.UsuarioEntity;
import com.tecsup.clima.persistence.UsuarioRepository;

/**
 * Reglas de autorizacion que dependen de la base de datos y no solo de la sesion.
 *
 * <p>El rol se vuelve a leer en cada peticion protegida: si un administrador cambia
 * el rol de otra cuenta o la elimina, la sesion abierta de esa cuenta pierde el
 * acceso en la siguiente llamada, sin esperar a que caduque.</p>
 */
@Component
public class VerificadorAcceso {

    static final String ROL_ADMIN = "ADMIN";

    private final UsuarioRepository usuarioRepository;

    public VerificadorAcceso(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    /** Usuario de la sesion, siempre que exista en la base de datos. */
    @Transactional(readOnly = true)
    public Optional<UsuarioEntity> usuarioActual(Authentication autenticacion) {
        if (!estaAutenticado(autenticacion)) {
            return Optional.empty();
        }
        return usuarioRepository.findByEmail(autenticacion.getName());
    }

    /** true si la sesion pertenece a una cuenta que hoy tiene rol ADMIN. */
    public boolean esAdminVigente(Authentication autenticacion) {
        return usuarioActual(autenticacion)
            .map(usuario -> usuario.getRol() != null && ROL_ADMIN.equals(usuario.getRol().getNombre()))
            .orElse(false);
    }

    /** true si la sesion es duena del recurso del usuario indicado o es un ADMIN vigente. */
    public boolean puedeAccederUsuario(Authentication autenticacion, String usuarioId) {
        Integer id = aEntero(usuarioId);
        if (id == null) {
            return false;
        }
        return usuarioActual(autenticacion)
            .map(usuario -> Objects.equals(usuario.getId(), id)
                || (usuario.getRol() != null && ROL_ADMIN.equals(usuario.getRol().getNombre())))
            .orElse(false);
    }

    public static boolean estaAutenticado(Authentication autenticacion) {
        return autenticacion != null
            && autenticacion.isAuthenticated()
            && !(autenticacion instanceof AnonymousAuthenticationToken);
    }

    private static Integer aEntero(String valor) {
        if (valor == null) {
            return null;
        }
        try {
            return Integer.valueOf(valor);
        } catch (NumberFormatException error) {
            return null;
        }
    }
}
