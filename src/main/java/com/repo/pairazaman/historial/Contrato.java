package com.repo.pairazaman.historial;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.repo.pairazaman.cliente.Cliente;
import com.repo.pairazaman.model.EstadoContrato;
import com.repo.pairazaman.model.PlanServicio;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

@Entity
@Table(name = "contratos")
public class Contrato {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 30)
    private String codigo;

    @Column(name = "fecha_inicio")
    private LocalDate fechaInicio;

    @Column(length = 20)
    private String estado;


    @Column(name = "fecha_fin")
    private LocalDate fechaFin;

    @Column(name = "vigencia_meses")
    private Integer vigenciaMeses;

    @Column(name = "precio_pactado", precision = 10, scale = 2)
    private BigDecimal precioPactado;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "plan_id")
    @JsonIgnore
    private PlanServicio plan;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cliente_id", nullable = false)
    @JsonIgnore
    private Cliente cliente;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    public LocalDate getFechaInicio() {
        return fechaInicio;
    }

    public void setFechaInicio(LocalDate fechaInicio) {
        this.fechaInicio = fechaInicio;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public Cliente getCliente() {
        return cliente;
    }

    public void setCliente(Cliente cliente) {
        this.cliente = cliente;
    }

    public LocalDate getFechaFin() {
        return fechaFin;
    }

    public void setFechaFin(LocalDate fechaFin) {
        this.fechaFin = fechaFin;
    }

    public Integer getVigenciaMeses() {
        return vigenciaMeses;
    }

    public void setVigenciaMeses(Integer vigenciaMeses) {
        this.vigenciaMeses = vigenciaMeses;
    }

    public BigDecimal getPrecioPactado() {
        return precioPactado;
    }

    public void setPrecioPactado(BigDecimal precioPactado) {
        this.precioPactado = precioPactado;
    }

    public PlanServicio getPlan() {
        return plan;
    }

    public void setPlan(PlanServicio plan) {
        this.plan = plan;
    }

    public EstadoContrato getEstadoContrato() {
        return EstadoContrato.desde(estado);
    }

    public Long getDiasParaVencer() {
        return fechaFin != null ? ChronoUnit.DAYS.between(LocalDate.now(), fechaFin) : null;
    }
}