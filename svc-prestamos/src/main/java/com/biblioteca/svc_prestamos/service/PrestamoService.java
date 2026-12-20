package com.biblioteca.svc_prestamos.service;

import com.biblioteca.svc_prestamos.dto.PrestamoRequest;
import com.biblioteca.svc_prestamos.model.Prestamo;
import com.biblioteca.svc_prestamos.repository.PrestamoRepository;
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
public class PrestamoService {

    private static final String PREFIX = "prestamo:";
    private static final Duration TTL = Duration.ofSeconds(60);
    private static final int DIAS_PRESTAMO = 14;
    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("EEE MMM dd yyyy", Locale.ENGLISH);

    private final PrestamoRepository repository;
    private final RedisTemplate<String, Object> redis;

    @Value("${app.simulated-db-latency-ms:80}")
    private long simulatedLatencyMs;

    public PrestamoService(PrestamoRepository repository, RedisTemplate<String, Object> redis) {
        this.repository = repository;
        this.redis = redis;
    }

    public Prestamo crear(PrestamoRequest dto) {
        LocalDate hoy = LocalDate.now();
        Prestamo prestamo = new Prestamo();
        prestamo.setId("PRE-" + System.currentTimeMillis());
        prestamo.setIsbn(dto.getIsbn());
        prestamo.setMiembroId(dto.getMiembroId());
        prestamo.setFechaPrestamo(hoy.format(FORMATO));
        prestamo.setFechaDevolucionEstimada(hoy.plusDays(DIAS_PRESTAMO).format(FORMATO));
        prestamo.setFechaDevolucionReal(null);
        prestamo.setEstado("ACTIVO");
        return repository.save(prestamo);
    }

    /** Patron cache-aside con TTL de 60 segundos. */
    public Optional<Map<String, Object>> buscarPorId(String id) {
        long inicio = System.nanoTime();
        String key = PREFIX + id;

        Object enCache = redis.opsForValue().get(key);
        Prestamo prestamo;
        String fuente;

        if (enCache instanceof Prestamo cacheado) {
            prestamo = cacheado;
            fuente = "CACHE Redis (~2ms)";
        } else {
            simularLatenciaBD();
            prestamo = repository.findById(id).orElse(null);
            if (prestamo == null) {
                return Optional.empty();
            }
            redis.opsForValue().set(key, prestamo, TTL);
            fuente = "BASE DE DATOS (~80ms)";
        }

        long ms = (System.nanoTime() - inicio) / 1_000_000;
        Map<String, Object> respuesta = new LinkedHashMap<>();
        respuesta.put("fuente", fuente);
        respuesta.put("tiempoMs", ms);
        respuesta.put("prestamo", prestamo);
        return Optional.of(respuesta);
    }

    /** Marca el prestamo como DEVUELTO e invalida la cache para no servir datos viejos. */
    public Optional<Prestamo> devolver(String id) {
        Optional<Prestamo> encontrado = repository.findById(id);
        if (encontrado.isEmpty()) {
            return Optional.empty();
        }
        Prestamo prestamo = encontrado.get();
        if (!"DEVUELTO".equals(prestamo.getEstado())) {
            prestamo.setEstado("DEVUELTO");
            prestamo.setFechaDevolucionReal(LocalDate.now().format(FORMATO));
            prestamo = repository.save(prestamo);
        }
        redis.delete(PREFIX + id);
        return Optional.of(prestamo);
    }

    private void simularLatenciaBD() {
        try {
            Thread.sleep(simulatedLatencyMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
