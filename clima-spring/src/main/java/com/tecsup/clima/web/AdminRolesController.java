package com.tecsup.clima.web;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.tecsup.clima.persistence.RolEntity;
import com.tecsup.clima.persistence.RolRepository;

/** Roles disponibles para asignar a usuarios. Protegido por /api/admin/**. */
@RestController
@RequestMapping("/api/admin/roles")
public class AdminRolesController {

    private final RolRepository rolRepository;

    public AdminRolesController(RolRepository rolRepository) {
        this.rolRepository = rolRepository;
    }

    @GetMapping
    public List<Map<String, Object>> listar() {
        return rolRepository.findAll().stream()
            .sorted(Comparator.comparing(RolEntity::getId))
            .map(rol -> {
                Map<String, Object> fila = new LinkedHashMap<>();
                fila.put("id", rol.getId());
                fila.put("nombre", rol.getNombre());
                fila.put("descripcion", rol.getDescripcion());
                return fila;
            })
            .toList();
    }
}
