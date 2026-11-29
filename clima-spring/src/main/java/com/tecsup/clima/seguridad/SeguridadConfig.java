package com.tecsup.clima.seguridad;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;

import jakarta.servlet.http.HttpServletResponse;

/**
 * Configuracion de seguridad.
 *
 * <ul>
 *   <li>Lecturas publicas del mapa, zonas, clima, historicos, reglas e indice Nino: abiertas.</li>
 *   <li>Recursos de un usuario (ubicacion, comparacion, favoritas, preferencias): solo su
 *       duenio o un ADMIN vigente. El id de la URL ya no se acepta sin comprobar la sesion.</li>
 *   <li>Administracion (/api/admin/**, /api/v1/admin/**) y operaciones con efectos
 *       globales (evaluar reglas, enviar push, marcar zonas prioritarias): solo ADMIN
 *       vigente, con el rol leido de la base de datos en cada peticion.</li>
 *   <li>Peticiones anonimas a rutas protegidas reciben 401; sesiones sin permiso, 403.
 *       Ambas como JSON {status, error, mensaje}, igual que ApiExceptionHandler.</li>
 * </ul>
 */
@Configuration
@EnableWebSecurity
public class SeguridadConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuracion) throws Exception {
        return configuracion.getAuthenticationManager();
    }

    @Bean
    public SecurityFilterChain cadenaSeguridad(HttpSecurity http, VerificadorAcceso verificador) throws Exception {
        AuthorizationManager<RequestAuthorizationContext> soloAdmin =
            (autenticacion, contexto) -> new AuthorizationDecision(verificador.esAdminVigente(autenticacion.get()));
        AuthorizationManager<RequestAuthorizationContext> duenioOAdmin =
            (autenticacion, contexto) -> new AuthorizationDecision(verificador.puedeAccederUsuario(
                autenticacion.get(), contexto.getVariables().get("usuarioId")));

        http
            // Las llamadas JSON de /api se hacen desde la misma pagina o desde la app movil;
            // el CSRF sigue desactivado solo para la API. Revisar antes de produccion.
            .csrf(csrf -> csrf.ignoringRequestMatchers("/api/**"))
            // Permite mostrar la consola H2 en desarrollo dentro de un marco.
            .headers(cabeceras -> cabeceras.frameOptions(marco -> marco.sameOrigin()))
            .exceptionHandling(errores -> errores
                .authenticationEntryPoint((request, response, excepcion) ->
                    escribirError(response, HttpServletResponse.SC_UNAUTHORIZED, "Unauthorized",
                        "Inicia sesión para continuar."))
                .accessDeniedHandler((request, response, excepcion) ->
                    escribirError(response, HttpServletResponse.SC_FORBIDDEN, "Forbidden",
                        "No tienes permiso para realizar esta acción.")))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/admin/**", "/api/v1/admin/**").access(soloAdmin)
                .requestMatchers(HttpMethod.POST, "/api/reglas/evaluar").access(soloAdmin)
                .requestMatchers(HttpMethod.POST, "/api/alertas/*/notificar").access(soloAdmin)
                .requestMatchers(HttpMethod.PATCH, "/api/zonas-prioritarias/**").access(soloAdmin)
                .requestMatchers("/api/usuarios/{usuarioId}/**").access(duenioOAdmin)
                .requestMatchers("/api/preferencias/{usuarioId}/**").access(duenioOAdmin)
                .requestMatchers("/api/auth/yo/fcm-token").authenticated()
                .anyRequest().permitAll());
        return http.build();
    }

    private static void escribirError(HttpServletResponse response, int estado, String error, String mensaje)
            throws IOException {
        response.setStatus(estado);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write("{\"status\":" + estado + ",\"error\":\"" + error
            + "\",\"mensaje\":\"" + mensaje + "\"}");
    }
}
