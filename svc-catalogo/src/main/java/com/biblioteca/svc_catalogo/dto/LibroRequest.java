package com.biblioteca.svc_catalogo.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class LibroRequest {

    @NotBlank(message = "El ISBN es obligatorio")
    private String isbn;

    @NotBlank(message = "El titulo es obligatorio")
    private String titulo;

    @NotBlank(message = "El autor es obligatorio")
    private String autor;

    private String genero;

    private Integer anioPublicacion;

    @NotNull(message = "Las copias totales son obligatorias")
    @Min(value = 1, message = "Debe haber al menos 1 copia")
    private Integer copiasTotales;

    // Opcional: si no se envia, se asume igual a copiasTotales
    private Integer copiasDisponibles;
}
