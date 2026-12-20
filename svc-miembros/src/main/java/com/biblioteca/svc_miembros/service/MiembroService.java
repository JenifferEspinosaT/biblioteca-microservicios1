package com.biblioteca.svc_miembros.service;

import com.biblioteca.svc_miembros.dto.MiembroRequest;
import com.biblioteca.svc_miembros.model.Miembro;
import com.biblioteca.svc_miembros.repository.MiembroRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

@Service
public class MiembroService {

    private static final String PREFIX = "miembro:";
    private static final Duration TTL = Duration.ofSeconds(120);
    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("EEE MMM dd yyyy", Locale.ENGLISH);

    private final MiembroRepository repository;
    private final RedisTemplate<String, Object> redis;

    @Value("${app.simulated-db-latency-ms:80}")
    private long simulatedLatencyMs;

    public MiembroService(MiembroRepository repository, RedisTemplate<String, Object> redis) {
        this.repository = repository;
        this.redis = redis;
    }

    public synchronized Miembro crear(MiembroRequest dto) {
        long siguiente = repository.count() + 1;
        String id = String.format("M%03d", siguiente);
        while (repository.existsById(id)) {
            siguiente++;
            id = String.format("M%03d", siguiente);
        }
        Miembro miembro = new Miembro();
        miembro.setId(id);
        miembro.setNombre(dto.getNombre());
        miembro.setEmail(dto.getEmail());
        miembro.setTipoMiembro(dto.getTipoMiembro());
        miembro.setFechaRegistro(LocalDate.now().format(FORMATO));
        miembro.setPrestamosActivos(0);
        return repository.save(miembro);
    }

    /** Patron cache-aside con TTL de 120 segundos. */
    public Optional<Map<String, Object>> buscarPorId(String id) {
        long inicio = System.nanoTime();
        String key = PREFIX + id;

        Object enCache = redis.opsForValue().get(key);
        Miembro miembro;
        String fuente;

        if (enCache instanceof Miembro cacheado) {
            miembro = cacheado;
            fuente = "CACHE Redis (~2ms)";
        } else {
            simularLatenciaBD();
            miembro = repository.findById(id).orElse(null);
            if (miembro == null) {
                return Optional.empty();
            }
            redis.opsForValue().set(key, miembro, TTL);
            fuente = "BASE DE DATOS (~80ms)";
        }

        long ms = (System.nanoTime() - inicio) / 1_000_000;
        Map<String, Object> respuesta = new LinkedHashMap<>();
        respuesta.put("fuente", fuente);
        respuesta.put("tiempoMs", ms);
        respuesta.put("miembro", miembro);
        return Optional.of(respuesta);
    }

    private void simularLatenciaBD() {
        try {
            Thread.sleep(simulatedLatencyMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
