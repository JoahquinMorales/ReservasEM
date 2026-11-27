package cl.duoc.reservasem.backend.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(
        name = "reservas",
        indexes = {
                @Index(name = "idx_reservas_folio", columnList = "folio", unique = true),
                @Index(name = "idx_reservas_correo", columnList = "correoSolicitante"),
                @Index(name = "idx_reservas_estado", columnList = "estado")
        }
)
public class ReservaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 64)
    private String folio;

    @Column(nullable = false)
    private Integer canchaId;

    @Column(nullable = false)
    private String nombreCancha = "";

    @Column(nullable = false, length = 32)
    private String fecha = "";

    @Column(length = 32)
    private String diaSemana = "";

    @Column(nullable = false, length = 64)
    private String bloqueHorario;

    @Column(length = 32)
    private String rutSolicitante = "";

    @Column(nullable = false)
    private String nombreSolicitante;

    @Column(nullable = false)
    private String correoSolicitante;

    @Column(nullable = false)
    private String tipoInstitucion = "Cadete Escuela Militar";

    @Column(nullable = false, length = 1000)
    private String motivo;

    @Column(nullable = false, length = 24)
    private String estado = "PENDIENTE";

    @Column(length = 1000)
    private String motivoRechazo = "";

    @Column(length = 64)
    private String codigoPase = "";

    @Column(nullable = false)
    private Integer cantidadAsistentes = 1;

    @Column(length = 500)
    private String implementosSolicitados = "";

    @Column(length = 24)
    private String estadoAsistencia = "PENDIENTE";

    @Column(length = 16)
    private String horaCheckIn = "";

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    @PrePersist
    public void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    public void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getFolio() {
        return folio;
    }

    public void setFolio(String folio) {
        this.folio = folio;
    }

    public Integer getCanchaId() {
        return canchaId;
    }

    public void setCanchaId(Integer canchaId) {
        this.canchaId = canchaId;
    }

    public String getNombreCancha() {
        return nombreCancha;
    }

    public void setNombreCancha(String nombreCancha) {
        this.nombreCancha = nombreCancha;
    }

    public String getFecha() {
        return fecha;
    }

    public void setFecha(String fecha) {
        this.fecha = fecha;
    }

    public String getDiaSemana() {
        return diaSemana;
    }

    public void setDiaSemana(String diaSemana) {
        this.diaSemana = diaSemana;
    }

    public String getBloqueHorario() {
        return bloqueHorario;
    }

    public void setBloqueHorario(String bloqueHorario) {
        this.bloqueHorario = bloqueHorario;
    }

    public String getRutSolicitante() {
        return rutSolicitante;
    }

    public void setRutSolicitante(String rutSolicitante) {
        this.rutSolicitante = rutSolicitante;
    }

    public String getNombreSolicitante() {
        return nombreSolicitante;
    }

    public void setNombreSolicitante(String nombreSolicitante) {
        this.nombreSolicitante = nombreSolicitante;
    }

    public String getCorreoSolicitante() {
        return correoSolicitante;
    }

    public void setCorreoSolicitante(String correoSolicitante) {
        this.correoSolicitante = correoSolicitante;
    }

    public String getTipoInstitucion() {
        return tipoInstitucion;
    }

    public void setTipoInstitucion(String tipoInstitucion) {
        this.tipoInstitucion = tipoInstitucion;
    }

    public String getMotivo() {
        return motivo;
    }

    public void setMotivo(String motivo) {
        this.motivo = motivo;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public String getMotivoRechazo() {
        return motivoRechazo;
    }

    public void setMotivoRechazo(String motivoRechazo) {
        this.motivoRechazo = motivoRechazo;
    }

    public String getCodigoPase() {
        return codigoPase;
    }

    public void setCodigoPase(String codigoPase) {
        this.codigoPase = codigoPase;
    }

    public Integer getCantidadAsistentes() {
        return cantidadAsistentes;
    }

    public void setCantidadAsistentes(Integer cantidadAsistentes) {
        this.cantidadAsistentes = cantidadAsistentes;
    }

    public String getImplementosSolicitados() {
        return implementosSolicitados;
    }

    public void setImplementosSolicitados(String implementosSolicitados) {
        this.implementosSolicitados = implementosSolicitados;
    }

    public String getEstadoAsistencia() {
        return estadoAsistencia;
    }

    public void setEstadoAsistencia(String estadoAsistencia) {
        this.estadoAsistencia = estadoAsistencia;
    }

    public String getHoraCheckIn() {
        return horaCheckIn;
    }

    public void setHoraCheckIn(String horaCheckIn) {
        this.horaCheckIn = horaCheckIn;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
