package com.tecsup.clima.auditoria;

import java.time.OffsetDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Registro de una operacion administrativa con efectos: quien, que, cuando y con
 * que resultado. No guarda cuerpos de peticion (pueden traer contrasenas).
 */
@Entity
@Table(name = "auditoria_admin")
public class AuditoriaAdminEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "actor", nullable = false, length = 160)
    private String actor;

    @Column(name = "metodo", nullable = false, length = 10)
    private String metodo;

    @Column(name = "ruta", nullable = false, length = 300)
    private String ruta;

    @Column(name = "estado_http", nullable = false)
    private int estadoHttp;

    @Column(name = "fecha", nullable = false)
    private OffsetDateTime fecha;

    protected AuditoriaAdminEntity() {
    }

    public AuditoriaAdminEntity(String actor, String metodo, String ruta, int estadoHttp, OffsetDateTime fecha) {
        this.actor = actor;
        this.metodo = metodo;
        this.ruta = ruta;
        this.estadoHttp = estadoHttp;
        this.fecha = fecha;
    }

    public Long getId() { return id; }
    public String getActor() { return actor; }
    public String getMetodo() { return metodo; }
    public String getRuta() { return ruta; }
    public int getEstadoHttp() { return estadoHttp; }
    public OffsetDateTime getFecha() { return fecha; }
}
