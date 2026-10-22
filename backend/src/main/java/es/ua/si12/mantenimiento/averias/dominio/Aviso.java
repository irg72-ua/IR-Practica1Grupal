package es.ua.si12.mantenimiento.averias.dominio;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import es.ua.si12.mantenimiento.usuarios.dominio.Usuario;

/** Aviso urgente a los planificadores; solo para averías críticas. Común a todos ellos. */
@Entity
@Table(name = "aviso")
public class Aviso {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "averia_id", nullable = false, unique = true)
    private Averia averia;

    @Column(nullable = false)
    private LocalDateTime fechaHora;

    @Column(nullable = false)
    private boolean leido;

    /** Nulo hasta que un planificador lo marca como leído. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "leido_por_id")
    private Usuario leidoPor;

    private LocalDateTime fechaLectura;

    @Version
    @Column(nullable = false)
    private long version;

    protected Aviso() {
    }

    public Aviso(Averia averia, LocalDateTime fechaHora) {
        this.averia = averia;
        this.fechaHora = fechaHora;
    }

    public Long getId() {
        return id;
    }

    public Averia getAveria() {
        return averia;
    }

    public LocalDateTime getFechaHora() {
        return fechaHora;
    }

    public boolean isLeido() {
        return leido;
    }

    public void setLeido(boolean leido) {
        this.leido = leido;
    }

    public Usuario getLeidoPor() {
        return leidoPor;
    }

    public void setLeidoPor(Usuario leidoPor) {
        this.leidoPor = leidoPor;
    }

    public LocalDateTime getFechaLectura() {
        return fechaLectura;
    }

    public void setFechaLectura(LocalDateTime fechaLectura) {
        this.fechaLectura = fechaLectura;
    }

    public long getVersion() {
        return version;
    }
}
