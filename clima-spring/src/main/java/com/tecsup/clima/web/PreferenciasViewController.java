package com.tecsup.clima.web;

import java.util.List;
import java.util.Optional;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.tecsup.clima.persistence.UsuarioEntity;
import com.tecsup.clima.seguridad.VerificadorAcceso;
import com.tecsup.clima.service.PreferenciaAlertaService;

/**
 * Vista Thymeleaf para activar o desactivar alertas por nivel de riesgo.
 *
 * <p>El usuario se toma de la sesion. Solo un ADMIN puede abrir la pantalla de otra
 * cuenta con {@code ?usuarioId=}; antes cualquier visitante podia ver las
 * preferencias de cualquier id.</p>
 */
@Controller
@RequestMapping("/preferencias")
public class PreferenciasViewController {

    private final PreferenciaAlertaService preferenciaService;
    private final VerificadorAcceso verificador;

    public PreferenciasViewController(PreferenciaAlertaService preferenciaService, VerificadorAcceso verificador) {
        this.preferenciaService = preferenciaService;
        this.verificador = verificador;
    }

    @GetMapping
    public String pantalla(@RequestParam(name = "usuarioId", required = false) Integer usuarioIdSolicitado,
                           Authentication autenticacion,
                           Model model) {
        Optional<UsuarioEntity> sesion = verificador.usuarioActual(autenticacion);
        if (sesion.isEmpty()) {
            model.addAttribute("usuarioId", 0);
            model.addAttribute("error", "Inicia sesión para configurar tus alertas.");
            model.addAttribute("preferencias", List.of());
            return "preferencias";
        }

        Integer usuarioId = sesion.get().getId();
        if (usuarioIdSolicitado != null && !usuarioIdSolicitado.equals(usuarioId)) {
            if (!verificador.esAdminVigente(autenticacion)) {
                model.addAttribute("usuarioId", usuarioId);
                model.addAttribute("error", "Solo puedes consultar tus propias preferencias.");
                model.addAttribute("preferencias", List.of());
                return "preferencias";
            }
            usuarioId = usuarioIdSolicitado;
        }
        model.addAttribute("usuarioId", usuarioId);

        try {
            UsuarioEntity usuario = preferenciaService.obtenerUsuario(usuarioId);
            model.addAttribute("usuario", usuario);
            model.addAttribute("preferencias", preferenciaService.listar(usuarioId));
        } catch (IllegalArgumentException error) {
            model.addAttribute("error", error.getMessage());
            model.addAttribute("preferencias", List.of());
        }

        return "preferencias";
    }
}
