package com.biblioteca.svc_catalogo.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Data;

import java.io.Serializable;

@Data
@Entity
@Table(name = "libros")
public class Libro implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    private String isbn;
    private String titulo;
    private String autor;
    private String genero;
    private Integer anioPublicacion;
    private Boolean disponible;
    private Integer copiasTotales;
    private Integer copiasDisponibles;
}
