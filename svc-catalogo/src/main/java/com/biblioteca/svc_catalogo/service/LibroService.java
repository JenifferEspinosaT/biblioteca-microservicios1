package com.biblioteca.svc_catalogo.service;

import com.biblioteca.svc_catalogo.dto.LibroRequest;
import com.biblioteca.svc_catalogo.model.Libro;
import com.biblioteca.svc_catalogo.repository.LibroRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

@Service
public class LibroService {

    private static final String PREFIX = "libro:";
    private static final Duration TTL = Duration.ofSeconds(60);

    private final LibroRepository repository;
    private final RedisTemplate<String, Object> redis;

    @Value("${app.simulated-db-latency-ms:80}")
    private long simulatedLatencyMs;

    public LibroService(LibroRepository repository, RedisTemplate<String, Object> redis) {
        this.repository = repository;
        this.redis = redis;
    }

    /** Patron cache-aside: 1) buscar en Redis, 2) si no esta, consultar la BD y guardar en Redis con TTL 60 s. */
    public Optional<Map<String, Object>> buscarPorIsbn(String isbn) {
        long inicio = System.nanoTime();
        String key = PREFIX + isbn;

        Object enCache = redis.opsForValue().get(key);
        Libro libro;
        String fuente;

        if (enCache instanceof Libro cacheado) {
            libro = cacheado;
            fuente = "CACHE Redis (~2ms)";
        } else {
            simularLatenciaBD();
            libro = repository.findById(isbn).orElse(null);
            if (libro == null) {
                return Optional.empty();
            }
            redis.opsForValue().set(key, libro, TTL);
            fuente = "BASE DE DATOS (~80ms)";
        }

        long ms = (System.nanoTime() - inicio) / 1_000_000;
        Map<String, Object> respuesta = new LinkedHashMap<>();
        respuesta.put("fuente", fuente);
        respuesta.put("tiempoMs", ms);
        respuesta.put("libro", libro);
        return Optional.of(respuesta);
    }

    public Libro crear(LibroRequest dto) {
        Libro libro = new Libro();
        libro.setIsbn(dto.getIsbn());
        libro.setTitulo(dto.getTitulo());
        libro.setAutor(dto.getAutor());
        libro.setGenero(dto.getGenero());
        libro.setAnioPublicacion(dto.getAnioPublicacion());
        libro.setCopiasTotales(dto.getCopiasTotales());
        int disponibles = dto.getCopiasDisponibles() != null
                ? Math.min(dto.getCopiasDisponibles(), dto.getCopiasTotales())
                : dto.getCopiasTotales();
        libro.setCopiasDisponibles(Math.max(disponibles, 0));
        libro.setDisponible(libro.getCopiasDisponibles() > 0);
        Libro guardado = repository.save(libro);
        redis.delete(PREFIX + guardado.getIsbn());
        return guardado;
    }

    public boolean existe(String isbn) {
        return repository.existsById(isbn);
    }

    private void simularLatenciaBD() {
        try {
            Thread.sleep(simulatedLatencyMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
