# Sistema de Gestión de Biblioteca Digital (Microservicios)

Arquitectura: **Cliente → NGINX (8080) → 3 microservicios Spring Boot → Redis (caché) + PostgreSQL**

| Servicio       | Puerto | Base de datos | TTL caché |
|----------------|--------|---------------|-----------|
| svc-catalogo   | 8091   | db_catalogo   | 60 s      |
| svc-prestamos  | 8092   | db_prestamos  | 60 s      |
| svc-miembros   | 8093   | db_miembros   | 120 s     |

Contenedores: `nginx-gateway`, `svc-catalogo`, `svc-prestamos`, `svc-miembros`, `redis-cache`, `postgres`.

## Levantar todo

```
docker compose up --build -d
docker compose ps
```
La primera vez tarda varios minutos (Maven descarga dependencias). Ver logs: `docker compose logs -f svc-catalogo`.

## Rutas del Gateway (puerto 8080)

| Servicio | Gateway | Directo |
|---|---|---|
| Catálogo | `POST /api/catalogo/libros`, `GET /api/catalogo/libros/{isbn}`, `GET /api/catalogo/health` (también funcionan `/api/libros...`) | 8091 |
| Préstamos | `POST /api/prestamos`, `GET /api/prestamos/{id}`, `PUT /api/prestamos/{id}/devolver`, `GET /api/prestamos/health` | 8092 |
| Miembros | `POST /api/miembros`, `GET /api/miembros/{id}`, `GET /api/miembros/health` | 8093 |

## Pruebas (PowerShell)

```powershell
# --- Catálogo ---
$libro = @{ isbn="978-3-16-148410-0"; titulo="Cien Años de Soledad"; autor="Gabriel García Márquez"; genero="Realismo mágico"; anioPublicacion=1967; copiasTotales=5; copiasDisponibles=3 } | ConvertTo-Json
Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/catalogo/libros -ContentType "application/json; charset=utf-8" -Body ([Text.Encoding]::UTF8.GetBytes($libro))
Invoke-RestMethod http://localhost:8080/api/catalogo/libros/978-3-16-148410-0   # 1ra vez: BASE DE DATOS
Invoke-RestMethod http://localhost:8080/api/catalogo/libros/978-3-16-148410-0   # 2da vez: CACHE Redis
Invoke-RestMethod http://localhost:8080/api/catalogo/health

# --- Miembros ---
$m = @{ nombre="Carla Mendoza"; email="carla.mendoza@uisrael.edu.ec"; tipoMiembro="ESTUDIANTE" } | ConvertTo-Json
Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/miembros -ContentType "application/json; charset=utf-8" -Body $m
Invoke-RestMethod http://localhost:8080/api/miembros/M001   # BASE DE DATOS
Invoke-RestMethod http://localhost:8080/api/miembros/M001   # CACHE Redis
Invoke-RestMethod http://localhost:8080/api/miembros/health

# --- Préstamos ---
$p = @{ isbn="978-3-16-148410-0"; miembroId="M001" } | ConvertTo-Json
$r = Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/prestamos -ContentType "application/json" -Body $p
$r
Invoke-RestMethod http://localhost:8080/api/prestamos/$($r.id)   # BASE DE DATOS
Invoke-RestMethod http://localhost:8080/api/prestamos/$($r.id)   # CACHE Redis
Invoke-RestMethod -Method Put http://localhost:8080/api/prestamos/$($r.id)/devolver
Invoke-RestMethod http://localhost:8080/api/prestamos/health
```
Para la captura "BASE DE DATOS" de cada servicio, haz el primer GET (o espera que expire el TTL);
para "CACHE Redis", repite el GET inmediatamente. Cada respuesta incluye `fuente` y `tiempoMs`.

## Verificar Redis y PostgreSQL

```
docker exec -it redis-cache redis-cli keys "*"
docker exec -it redis-cache redis-cli ttl "libro:978-3-16-148410-0"
docker exec -it postgres psql -U postgres -c "\l"
docker exec -it postgres psql -U postgres -d db_catalogo -c "select * from libros;"
```

## Notas
- La latencia de "base de datos" se simula con `app.simulated-db-latency-ms` (80 ms por defecto, variable `SIMULATED_DB_LATENCY_MS`), igual que la práctica guiada; `tiempoMs` es el tiempo real medido.
- Los 3 servicios son independientes: no se llaman entre sí.
- Si cambias `postgres/init.sql` después de la primera ejecución: `docker compose down -v` y vuelve a levantar.
- Detener: `docker compose down` (con `-v` borra también los datos).
