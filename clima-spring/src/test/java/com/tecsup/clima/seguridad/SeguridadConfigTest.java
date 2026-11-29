package com.tecsup.clima.seguridad;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.tecsup.clima.persistence.RolEntity;
import com.tecsup.clima.persistence.RolRepository;
import com.tecsup.clima.persistence.UsuarioRepository;
import com.tecsup.clima.service.AdminHistoryService;
import com.tecsup.clima.service.ZonaPrioritariaService;
import com.tecsup.clima.web.AdminHistoryController;
import com.tecsup.clima.web.AdminHistoryResponse;
import com.tecsup.clima.web.AdminRolesController;
import com.tecsup.clima.web.ZonaPrioritariaController;
import com.tecsup.clima.web.dto.PrioridadZonaResponse;

@WebMvcTest({AdminRolesController.class, AdminHistoryController.class, ZonaPrioritariaController.class})
@Import({SeguridadConfig.class, VerificadorAcceso.class})
class SeguridadConfigTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private UsuarioRepository usuarioRepository;

    @MockitoBean
    private RolRepository rolRepository;

    @MockitoBean
    private AdminHistoryService historyService;

    @MockitoBean
    private ZonaPrioritariaService prioridades;

    @BeforeEach
    void preparar() {
        UsuariosDePrueba.registrar(usuarioRepository);
        RolEntity admin = new RolEntity();
        admin.setId(3);
        admin.setNombre("ADMIN");
        when(rolRepository.findAll()).thenReturn(List.of(admin));
    }

    @Test
    void administracionSinSesionDa401EnJson() throws Exception {
        mvc.perform(get("/api/admin/roles"))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.status").value(401))
            .andExpect(jsonPath("$.mensaje").exists());
    }

    @Test
    void administracionConUsuarioNormalDa403() throws Exception {
        mvc.perform(get("/api/admin/roles").with(user(UsuariosDePrueba.POBLADOR).roles("POBLADOR")))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void administracionConAdminVigenteDa200() throws Exception {
        mvc.perform(get("/api/admin/roles").with(user(UsuariosDePrueba.ADMIN).roles("ADMIN")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].nombre").value("ADMIN"));
    }

    @Test
    void unAdminDegradadoEnBaseDeDatosPierdeElAccesoAunqueSuSesionDigaAdmin() throws Exception {
        when(usuarioRepository.findByEmail(UsuariosDePrueba.ADMIN))
            .thenReturn(Optional.of(UsuariosDePrueba.usuario(3, UsuariosDePrueba.ADMIN, "POBLADOR")));

        mvc.perform(get("/api/admin/roles").with(user(UsuariosDePrueba.ADMIN).roles("ADMIN")))
            .andExpect(status().isForbidden());
    }

    @Test
    void elHistorialV1AdminYaNoEsPublico() throws Exception {
        when(historyService.consultar(1, null, null))
            .thenReturn(new AdminHistoryResponse("1", "Tumbes", "°C", 28.0, false, List.of()));

        mvc.perform(get("/api/v1/admin/zonas/1/historial")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/admin/zonas/1/historial").with(user(UsuariosDePrueba.POBLADOR)))
            .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/admin/zonas/1/historial").with(user(UsuariosDePrueba.ADMIN)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.zonaNombre").value("Tumbes"));
    }

    @Test
    void lasZonasPrioritariasSeLeenSinSesionPeroSoloUnAdminLasCambia() throws Exception {
        when(prioridades.listarOrdenadas()).thenReturn(List.of(new PrioridadZonaResponse(1, true)));
        when(prioridades.actualizar(1, false)).thenReturn(new PrioridadZonaResponse(1, false));
        String cuerpo = "{\"prioritaria\": false}";

        mvc.perform(get("/api/zonas-prioritarias")).andExpect(status().isOk());
        mvc.perform(patch("/api/zonas-prioritarias/1").contentType(MediaType.APPLICATION_JSON).content(cuerpo))
            .andExpect(status().isUnauthorized());
        mvc.perform(patch("/api/zonas-prioritarias/1").with(user(UsuariosDePrueba.POBLADOR))
                .contentType(MediaType.APPLICATION_JSON).content(cuerpo))
            .andExpect(status().isForbidden());
        mvc.perform(patch("/api/zonas-prioritarias/1").with(user(UsuariosDePrueba.ADMIN))
                .contentType(MediaType.APPLICATION_JSON).content(cuerpo))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.prioritaria").value(false));
    }
}
