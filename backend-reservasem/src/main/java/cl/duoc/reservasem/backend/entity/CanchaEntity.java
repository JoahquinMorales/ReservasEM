package cl.duoc.reservasem.backend.entity;

import java.time.LocalDateTime;

import jakarta.persistence.*;

@Entity
@Table(name = "canchas")
public class CanchaEntity {

    @Id
    private Integer id;

    @Column(nullable = false)
    private String nombre;

    @Column(nullable = false)
    private String tipo;

    @Column(nullable = false)
    private String ubicacion;

    @Column(nullable = false)
    private Integer capacidad;

    @Column(nullable = false)
    private Boolean enMantencion = false;

    @Column(length = 500)
    private String motivoMantencion = "";

    private LocalDateTime fechaMantencion;

    public CanchaEntity() {
    }

    public CanchaEntity(Integer id, String nombre, String tipo, String ubicacion, Integer capacidad, Boolean enMantencion, String motivoMantencion) {
        this.id = id;
        this.nombre = nombre;
        this.tipo = tipo;
        this.ubicacion = ubicacion;
        this.capacidad = capacidad;
        this.enMantencion = enMantencion;
        this.motivoMantencion = motivoMantencion;
    }

    public CanchaEntity(Integer id, String nombre, String tipo, String ubicacion, Integer capacidad, Boolean enMantencion, String motivoMantencion, LocalDateTime fechaMantencion) {
        this.id = id;
        this.nombre = nombre;
        this.tipo = tipo;
        this.ubicacion = ubicacion;
        this.capacidad = capacidad;
        this.enMantencion = enMantencion;
        this.motivoMantencion = motivoMantencion;
        this.fechaMantencion = fechaMantencion;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public String getUbicacion() {
        return ubicacion;
    }

    public void setUbicacion(String ubicacion) {
        this.ubicacion = ubicacion;
    }

    public Integer getCapacidad() {
        return capacidad;
    }

    public void setCapacidad(Integer capacidad) {
        this.capacidad = capacidad;
    }

    public Boolean getEnMantencion() {
        return enMantencion;
    }

    public void setEnMantencion(Boolean enMantencion) {
        this.enMantencion = enMantencion;
    }

    public String getMotivoMantencion() {
        return motivoMantencion;
    }

    public void setMotivoMantencion(String motivoMantencion) {
        this.motivoMantencion = motivoMantencion;
    }

    public LocalDateTime getFechaMantencion() {
        return fechaMantencion;
    }

    public void setFechaMantencion(LocalDateTime fechaMantencion) {
        this.fechaMantencion = fechaMantencion;
    }
}