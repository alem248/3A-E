package com.tecsup.clima.seguridad;

import static org.mockito.Mockito.when;

import java.util.Optional;

import com.tecsup.clima.persistence.RolEntity;
import com.tecsup.clima.persistence.UsuarioEntity;
import com.tecsup.clima.persistence.UsuarioRepository;

/** Cuentas simuladas para las pruebas de autorizacion con @WebMvcTest. */
public final class UsuariosDePrueba {

    public static final String POBLADOR = "poblador@clima.test";
    public static final String OTRO = "otro@clima.test";
    public static final String ADMIN = "admin@clima.test";

    private UsuariosDePrueba() {
    }

    /** POBLADOR id 1, OTRO id 2 (POBLADOR) y ADMIN id 3. */
    public static void registrar(UsuarioRepository repository) {
        when(repository.findByEmail(POBLADOR)).thenReturn(Optional.of(usuario(1, POBLADOR, "POBLADOR")));
        when(repository.findByEmail(OTRO)).thenReturn(Optional.of(usuario(2, OTRO, "POBLADOR")));
        when(repository.findByEmail(ADMIN)).thenReturn(Optional.of(usuario(3, ADMIN, "ADMIN")));
    }

    public static UsuarioEntity usuario(int id, String email, String rolNombre) {
        RolEntity rol = new RolEntity();
        rol.setNombre(rolNombre);
        UsuarioEntity usuario = new UsuarioEntity();
        usuario.setId(id);
        usuario.setEmail(email);
        usuario.setRol(rol);
        return usuario;
    }
}
