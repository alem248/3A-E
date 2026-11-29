package com.tecsup.clima.auditoria;

import java.io.IOException;
import java.time.OffsetDateTime;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpMethod;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import com.tecsup.clima.seguridad.VerificadorAcceso;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Guarda en {@code auditoria_admin} cada operacion con efectos (POST, PUT, PATCH,
 * DELETE) sobre rutas administrativas, venga del panel Django o de la app movil.
 * Se ejecuta despues de Spring Security, asi que el actor ya esta autenticado y es
 * ADMIN; las peticiones que la seguridad rechaza (401/403) no llegan a este filtro.
 * Se guarda el estado HTTP final, incluidos los errores de validacion (400/404/422).
 *
 * <p>Se registra en {@link AuditoriaConfig} (no con @Component) para que las pruebas
 * {@code @WebMvcTest} no necesiten la base de datos de auditoria.</p>
 */
public class AuditoriaAdminFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger("AUDITORIA");
    private static final Set<String> METODOS_CON_EFECTO = Set.of(
        HttpMethod.POST.name(), HttpMethod.PUT.name(), HttpMethod.PATCH.name(), HttpMethod.DELETE.name());

    private final AuditoriaAdminRepository repository;

    public AuditoriaAdminFilter(AuditoriaAdminRepository repository) {
        this.repository = repository;
    }

    static boolean esRutaAuditada(String metodo, String ruta) {
        if (!METODOS_CON_EFECTO.contains(metodo)) {
            return false;
        }
        return ruta.startsWith("/api/admin/")
            || ruta.startsWith("/api/v1/admin/")
            || ruta.equals("/api/reglas/evaluar")
            || (ruta.startsWith("/api/alertas/") && ruta.endsWith("/notificar"))
            || ruta.startsWith("/api/zonas-prioritarias/");
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !esRutaAuditada(request.getMethod(), rutaDe(request));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
        String actor = VerificadorAcceso.estaAutenticado(autenticacion) ? autenticacion.getName() : "desconocido";
        try {
            chain.doFilter(request, response);
        } finally {
            registrar(actor, request.getMethod(), rutaDe(request), response.getStatus());
        }
    }

    private void registrar(String actor, String metodo, String ruta, int estado) {
        try {
            repository.save(new AuditoriaAdminEntity(recortar(actor, 160), metodo, recortar(ruta, 300),
                estado, OffsetDateTime.now()));
            log.info("actor={} metodo={} ruta={} estado={}", actor, metodo, ruta, estado);
        } catch (RuntimeException error) {
            // La auditoria no debe convertir una operacion exitosa en error 500.
            log.warn("No se pudo guardar la auditoria de {} {}: {}", metodo, ruta, error.getMessage());
        }
    }

    private static String rutaDe(HttpServletRequest request) {
        String contexto = request.getContextPath() == null ? "" : request.getContextPath();
        return request.getRequestURI().substring(contexto.length());
    }

    private static String recortar(String valor, int maximo) {
        return valor.length() <= maximo ? valor : valor.substring(0, maximo);
    }
}
