package com.biblioteca.svc_prestamos.controller;

import com.biblioteca.svc_prestamos.dto.PrestamoRequest;
import com.biblioteca.svc_prestamos.model.Prestamo;
import com.biblioteca.svc_prestamos.service.PrestamoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
public class PrestamoController {

    private final PrestamoService service;

    public PrestamoController(PrestamoService service) {
        this.service = service;
    }

    @PostMapping("/prestamos")
    public ResponseEntity<Prestamo> crear(@Valid @RequestBody PrestamoRequest dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.crear(dto));
    }

    @GetMapping("/prestamos/{id}")
    public ResponseEntity<Map<String, Object>> obtener(@PathVariable String id) {
        return service.buscarPorId(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("error", "Prestamo no encontrado: " + id)));
    }

    @PutMapping("/prestamos/{id}/devolver")
    public ResponseEntity<Object> devolver(@PathVariable String id) {
        return service.devolver(id)
                .<ResponseEntity<Object>>map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("error", "Prestamo no encontrado: " + id)));
    }

    @GetMapping("/prestamos/health")
    public Map<String, String> health() {
        return Map.of("servicio", "svc-prestamos", "estado", "UP", "puerto", "8092");
    }
}
