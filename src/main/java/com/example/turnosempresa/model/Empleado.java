package com.example.turnosempresa.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.ColumnDefault;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

@Entity
@Table(name = "empleado")
public class Empleado implements UserDetails { // IMPLEMENTACIÓN CRUCIAL

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nombre;

    @Column(nullable = false)
    private String apellido;

    @Column(nullable = false, unique = true)
    private String email; // Usado como Username

    @Column(nullable = false, unique = true)
    private String dni;

    @Column(name = "contrasena_hash", nullable = false)
    private String contrasenaHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "rol_empleado", nullable = false)
    private Rol rol;

    @Column(name = "es_activo", columnDefinition = "boolean default true")
    @ColumnDefault("true")
    private boolean activo = true;

    // Constructores
    public Empleado() {}

    // -------------------------------------------------------------------------
    //  MÉTODOS DE USERDETAILS (REQUERIDOS POR SPRING SECURITY)
    // -------------------------------------------------------------------------

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        // Devuelve el Rol como autoridad para Spring Security (con prefijo ROLE_)
        return List.of(new SimpleGrantedAuthority("ROLE_" + rol.name()));
    }

    @Override
    public String getPassword() {
        // Spring Security usará esto para comparar el hash de la contraseña
        return this.contrasenaHash;
    }

    @Override
    public String getUsername() {
        // Definimos el email como el nombre de usuario de inicio de sesión
        return this.email;
    }

    @Override
    public boolean isAccountNonExpired() {
        return activo;
    }

    @Override
    public boolean isAccountNonLocked() {
        return activo;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return activo;
    }

    @Override
    public boolean isEnabled() {
        return activo; // Solo si está activo puede iniciar sesión
    }

    // -------------------------------------------------------------------------
    //  MÉTODO PERSONALIZADO PARA THYMELEAF (SOLUCIÓN DEL PROBLEMA)
    // -------------------------------------------------------------------------

    /**
     * Combina el nombre y el apellido. Usado por Thymeleaf con principal.fullName.
     */
    public String getFullName() {
        return this.nombre + " " + this.apellido;
    }

    // -------------------------------------------------------------------------
    //  GETTERS AND SETTERS
    // -------------------------------------------------------------------------

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getApellido() { return apellido; }
    public void setApellido(String apellido) { this.apellido = apellido; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getDni() { return dni; }
    public void setDni(String dni) { this.dni = dni; }

    public String getContrasenaHash() { return contrasenaHash; }
    public void setContrasenaHash(String contrasenaHash) { this.contrasenaHash = contrasenaHash; }

    public Rol getRol() { return rol; }
    public void setRol(Rol rol) { this.rol = rol; }

    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }
}