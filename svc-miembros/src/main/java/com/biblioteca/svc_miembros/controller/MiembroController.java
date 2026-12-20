package com.biblioteca.svc_miembros.controller;

import com.biblioteca.svc_miembros.dto.MiembroRequest;
import com.biblioteca.svc_miembros.model.Miembro;
import com.biblioteca.svc_miembros.service.MiembroService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
public class MiembroController {

    private final MiembroService service;

    public MiembroController(MiembroService service) {
        this.service = service;
    }

    @PostMapping("/miembros")
    public ResponseEntity<Miembro> crear(@Valid @RequestBody MiembroRequest dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.crear(dto));
    }

    @GetMapping("/miembros/{id}")
    public ResponseEntity<Map<String, Object>> obtener(@PathVariable String id) {
        return service.buscarPorId(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("error", "Miembro no encontrado: " + id)));
    }

    @GetMapping("/miembros/health")
    public Map<String, String> health() {
        return Map.of("servicio", "svc-miembros", "estado", "UP", "puerto", "8093");
    }
}
