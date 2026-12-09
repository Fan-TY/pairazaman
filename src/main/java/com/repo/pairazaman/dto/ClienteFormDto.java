package com.repo.pairazaman.dto;

import com.repo.pairazaman.cliente.EstadoCliente;
import com.repo.pairazaman.cliente.TipoCliente;
import com.repo.pairazaman.cliente.dto.ClienteRegistroDTO;
import com.repo.pairazaman.cliente.dto.ClienteResponseDTO;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class ClienteFormDto {

    private Long id;

    @NotBlank(message = "El DNI/RUC es obligatorio")
    @Pattern(regexp = "\\d{10}|\\d{13}", message = "El DNI/RUC debe tener 10 dígitos (cédula) o 13 dígitos (RUC)")
    private String dniRuc;

    @NotBlank(message = "Los nombres o la razón social son obligatorios")
    @Size(max = 150, message = "Los nombres o razón social no pueden superar 150 caracteres")
    private String nombresRazonSocial;

    @Size(max = 200, message = "La dirección no puede superar 200 caracteres")
    private String direccion;

    @Size(max = 20, message = "El teléfono no puede superar 20 caracteres")
    private String telefono;

    @Email(message = "El correo no tiene un formato válido")
    @Size(max = 100, message = "El correo no puede superar 100 caracteres")
    private String correo;

    @NotNull(message = "El tipo de cliente es obligatorio")
    private TipoCliente tipo;

    private EstadoCliente estado = EstadoCliente.ACTIVO;

    public static ClienteFormDto desde(ClienteResponseDTO c) {
        ClienteFormDto f = new ClienteFormDto();
        f.id = c.id();
        f.dniRuc = c.dniRuc();
        f.nombresRazonSocial = c.nombresRazonSocial();
        f.direccion = c.direccion();
        f.telefono = c.telefono();
        f.correo = c.correo();
        f.tipo = c.tipo();
        f.estado = c.estado();
        return f;
    }

    public ClienteRegistroDTO aRegistro() {
        return new ClienteRegistroDTO(dniRuc, nombresRazonSocial, direccion, telefono, correo, tipo, estado);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getDniRuc() { return dniRuc; }
    public void setDniRuc(String dniRuc) { this.dniRuc = dniRuc; }
    public String getNombresRazonSocial() { return nombresRazonSocial; }
    public void setNombresRazonSocial(String nombresRazonSocial) { this.nombresRazonSocial = nombresRazonSocial; }
    public String getDireccion() { return direccion; }
    public void setDireccion(String direccion) { this.direccion = direccion; }
    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }
    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }
    public TipoCliente getTipo() { return tipo; }
    public void setTipo(TipoCliente tipo) { this.tipo = tipo; }
    public EstadoCliente getEstado() { return estado; }
    public void setEstado(EstadoCliente estado) { this.estado = estado; }
}