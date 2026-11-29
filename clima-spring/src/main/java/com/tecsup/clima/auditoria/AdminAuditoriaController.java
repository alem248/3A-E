package com.tecsup.clima.auditoria;

import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Ultimas 100 operaciones administrativas registradas. Protegido por /api/admin/**. */
@RestController
@RequestMapping("/api/admin/auditoria")
public class AdminAuditoriaController {

    private final AuditoriaAdminRepository repository;

    public AdminAuditoriaController(AuditoriaAdminRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public List<Map<String, Object>> listar() {
        return repository.findTop100ByOrderByFechaDescIdDesc().stream().map(registro -> {
            Map<String, Object> fila = new LinkedHashMap<>();
            fila.put("id", registro.getId());
            fila.put("actor", registro.getActor());
            fila.put("metodo", registro.getMetodo());
            fila.put("ruta", registro.getRuta());
            fila.put("estadoHttp", registro.getEstadoHttp());
            fila.put("fecha", registro.getFecha());
            return fila;
        }).toList();
    }
}
