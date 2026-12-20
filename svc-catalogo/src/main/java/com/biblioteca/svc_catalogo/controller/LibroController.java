package com.biblioteca.svc_catalogo.controller;

import com.biblioteca.svc_catalogo.dto.LibroRequest;
import com.biblioteca.svc_catalogo.model.Libro;
import com.biblioteca.svc_catalogo.service.LibroService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
public class LibroController {

    private final LibroService service;

    public LibroController(LibroService service) {
        this.service = service;
    }

    @GetMapping("/libros/{isbn}")
    public ResponseEntity<Map<String, Object>> obtener(@PathVariable String isbn) {
        return service.buscarPorIsbn(isbn)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("error", "Libro no encontrado: " + isbn)));
    }

    @PostMapping("/libros")
    public ResponseEntity<Object> crear(@Valid @RequestBody LibroRequest dto) {
        if (service.existe(dto.getIsbn())) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", "Ya existe un libro con ISBN " + dto.getIsbn()));
        }
        Libro creado = service.crear(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    @GetMapping("/catalogo/health")
    public Map<String, String> health() {
        return Map.of("servicio", "svc-catalogo", "estado", "UP", "puerto", "8091");
    }
}
