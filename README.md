# Mi Biblioteca — Proyecto final de Aplicaciones Móviles

App Android (Java) para buscar libros en **Open Library** con **Volley**, guardarlos en una biblioteca personal con **SQLite** (estado de lectura, calificación, reseña) y respaldarlos en un **servicio REST** propio (POST / PUT / DELETE / GET).

| Requisito del proyecto | Dónde se cumple |
|---|---|
| Navegación: listado, detalle, formulario, consulta remota, sincronización | 5 pantallas en `ui/` (main, detalle, formulario, buscar, sync) |
| Diseño consistente, estados de carga/error, rotación | Material 3 con paleta propia día/noche, `view_estado.xml` reutilizable, `layout-land/`, `values-land/` (2 columnas) |
| SQLite: tablas, PK, tipos, CRUD | `data/local/` — 3 tablas, `CHECK`, `UNIQUE`, `FOREIGN KEY … ON DELETE CASCADE`, índices (`docs/schema.sql`) |
| Conexión limpia, sin bloquear el hilo principal | `DbHelper` singleton con ApplicationContext, `AppExecutors` (hilo de BD), cursores con try-with-resources |
| Volley: GET/POST/PUT/DELETE, JSON, errores de red | `data/remote/` — `OpenLibraryApi`, `SyncApi`, `JsonMapper`, `ErrorMapper` |
| Integración local + web | Caché de búsquedas e historial, detalle descargado y guardado, sincronización offline-first |

## Requisitos

- Android Studio (Ladybug 2024.2 o más reciente) con JDK 17 o 21.
- Emulador o teléfono con Android 7.0 (API 24) o superior.
- Node.js 18+ **solo** para el servidor de sincronización (opcional: la búsqueda y la biblioteca funcionan sin él).

## Cómo ejecutarlo

1. **Abrir el proyecto**: *File → Open* → carpeta `MiBiblioteca`. Espera a que termine *Gradle Sync*.
   - Si Android Studio ofrece actualizar AGP/Gradle, acepta el *Upgrade Assistant*.
   - Si aparece `Unsupported class file major version`, ve a *Settings → Build Tools → Gradle → Gradle JDK* y elige JDK 17 o 21.
2. **Ejecutar** ▶ en un emulador. Buscar libros funciona de inmediato (Open Library es pública, sin API key).
3. **Servidor de sincronización** (para POST/PUT/DELETE):
   ```bash
   cd mock-api
   npm install
   npm start          # json-server en http://localhost:3000/libros
   ```
   - **Emulador**: en la app, *Sincronización → URL* `http://10.0.2.2:3000/` (ya viene por defecto).
   - **Teléfono por USB**: `adb reverse tcp:3000 tcp:3000` y usa `http://localhost:3000/`.
   - **Teléfono por Wi-Fi**: usa `http://IP-DE-TU-PC:3000/` y agrega esa IP en `res/xml/network_security_config.xml`.
   - Alternativa en la nube: crea un recurso `libros` en [MockAPI.io](https://mockapi.io) y pega su URL `https://…mockapi.io/api/v1/`.
4. **Pruebas unitarias**: clic derecho en `app/src/test` → *Run Tests* (o `./gradlew test`).

## Arquitectura (MVVM + Repositorio)

```
Activity (UI) ──observa LiveData──► ViewModel ──► Repository ──┬──► DAO ──► SQLite (DbHelper)
                                                              └──► API ──► Volley (VolleyClient) ──► HTTP
```

```
com.proyecto.mibiblioteca
├── model/                 Libro, EstadoLectura, EstadoSync, ErrorApp, Recurso<T>, ResultadoBusqueda…
├── data/
│   ├── local/             DbContract (esquema), DbHelper (singleton), LibroDao, BusquedaDao
│   ├── remote/            VolleyClient, OpenLibraryApi, SyncApi, PeticionJson*, JsonMapper, ErrorMapper
│   ├── repository/        LibroRepository, BusquedaRepository, SyncRepository (deciden local vs. web)
│   └── Injector.java      arma las dependencias (inyección manual)
├── ui/
│   ├── main/              Mi biblioteca: lista, filtros, deslizar para eliminar + deshacer
│   ├── buscar/            Búsqueda en Open Library + historial + caché sin conexión
│   ├── detalle/           Detalle (local o remoto), descripción descargada y cacheada
│   ├── formulario/        Alta/edición con validación (ValidadorLibro)
│   ├── sync/              Subir cambios / restaurar + registro de peticiones HTTP
│   └── common/            VistaEstado (carga/vacío/error), MensajesError, Portadas…
└── util/                  AppExecutors (hilos), NetworkUtils, InsetsUtils, Preferencias, Evento
```

## Servicios web

| Método | URL | Uso |
|---|---|---|
| GET | `https://openlibrary.org/search.json?q={texto}&fields=…&limit=30` | Buscar libros |
| GET | `https://openlibrary.org/works/{id}.json` | Descripción y temas |
| GET | `https://covers.openlibrary.org/b/id/{cover_i}-M.jpg` | Portadas (`NetworkImageView`) |
| GET | `{servidor}/libros` | Restaurar respaldo |
| POST | `{servidor}/libros` | Crear registro remoto |
| PUT | `{servidor}/libros/{id}` | Actualizar registro remoto |
| DELETE | `{servidor}/libros/{id}` | Eliminar registro remoto |

Evidencia: en Logcat filtra por `MiBiblioteca-API` (método, URL, código HTTP, tiempo y tamaño de cada petición). La pantalla *Sincronización* muestra el mismo registro. Ver `docs/evidencias/`.

## Documentación

- `docs/schema.sql` — script de la base de datos con comentarios, datos y consultas de ejemplo.
- `docs/GUIA_DEFENSA.md` — flujo de datos UI ↔ SQLite ↔ Volley, guion de demostración y preguntas frecuentes.
- `docs/evidencias/` — registro de pruebas de conexión.
