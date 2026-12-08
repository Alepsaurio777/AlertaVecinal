# AlertaVecinal

Aplicación móvil nativa en Android (Kotlin + Jetpack Compose) para el reporte ciudadano geolocalizado de incidencias urbanas, diseñada con **Clean Architecture**, **Inyección de Dependencias con Dagger Hilt** y **persistencia híbrida (Supabase + Room + DataStore + WorkManager)** para operar en línea y sin conexión.

---

## Funcionalidades principales

* **Exploración en Mapa (OSMDroid) y Lista:** visualización de incidencias cercanas filtradas por radio (`1–20 km`) y 6 categorías urbanas, con marcadores diferenciados por estado y categoría, separación visual de reportes en el mismo punto GPS y actualización en vivo mediante **Supabase Realtime**.
* **Soporte Offline-First:** caché local en **Room** con reemplazo transaccional por zona, aviso automático de modo sin conexión y cola de sincronización en segundo plano con **WorkManager** (`SincronizarIncidenciasWorker`) con reintentos idempotentes por UUID.
* **Creación de reportes en 3 pasos:** captura desde cámara (`FileProvider` + permiso en ejecución) o galería (`PickVisualMedia`), compresión automática a **WebP** (`1280 px`, calidad `80`, rotación EXIF), geolocalización automática con `FusedLocationProviderClient` y validación con reglas de dominio.
* **Validación comunitaria y ciclo de vida:** voto único por usuario (`votos_incidencia`), promoción automática en servidor de `PENDIENTE` a `EN_REVISION` al alcanzar 2 confirmaciones vecinales, y cambio de estado a `RESUELTO` restringido por autoría (reglas de dominio + RLS + triggers en PostgreSQL).
* **Preferencias persistentes y tema:** radio de cobertura, categorías visibles y apariencia (`Claro`, `Oscuro`, `Sistema`) almacenados localmente con **Jetpack DataStore**.

---

## Arquitectura (Clean Architecture + UDF)

```mermaid
flowchart TB
    subgraph presentation["presentation (Jetpack Compose + ViewModels)"]
        UI["Pantallas Compose<br/>(Mapa, Lista, Filtros, Nuevo Reporte, Detalle, Login, Ajustes)"]
        VM["@HiltViewModel<br/>(UiState en StateFlow + UiEvent)"]
        UIMap["Mappers UI<br/>(ErrorDominio, Categoria, Estado)"]
        UI --> VM
        VM --> UIMap
    end

    subgraph domain["domain (Kotlin puro — cero imports Android/SDK)"]
        UC["6 Casos de Uso<br/>(CrearReporte, Observar, Refrescar, AlternarVoto, CambiarEstado, Sincronizar)"]
        Rules["ReglasDominio"]
        ReposI["Interfaces<br/>(IncidenciaRepository, AutenticacionRepository, PreferenciasRepository,<br/>RastreadorUbicacion, ProcesadorFoto)"]
        UC --> Rules
        UC --> ReposI
    end

    subgraph data["data (Persistencia híbrida, sensores y sync)"]
        RepoImpl["Implementaciones de Repositorio"]
        Room["Room (SQLite)<br/>IncidenciaDao + IncidenciaEntity"]
        DS["Jetpack DataStore<br/>Preferencias"]
        Supa["Supabase<br/>(Auth, PostgREST + PostGIS RPC, Storage WebP, Realtime)"]
        Sync["WorkManager (@HiltWorker)<br/>SincronizarIncidenciasWorker"]
        Sensor["GPS (FusedLocation) + CompresorImagenWebp"]
        RepoImpl --> Room
        RepoImpl --> DS
        RepoImpl --> Supa
        RepoImpl --> Sync
    end

    subgraph di["di (Dagger Hilt)"]
        Mod["DatabaseModule · NetworkModule · RepositoryModule (@Binds)<br/>LocationModule (@Binds) · MediaModule (@Binds) · UseCaseModule"]
    end

    VM --> UC
    VM --> ReposI
    Sync --> UC
    Mod -. inyecta .-> VM
    Mod -. vincula .-> RepoImpl
    RepoImpl -. implementa .-> ReposI
    Sensor -. implementa .-> ReposI
```

### Estructura de paquetes

```text
app/src/main/java/edu/itvo/alertavecinal/
├── domain/          # Modelos puros, ReglasDominio, interfaces (repositorio/sensor/multimedia) y 6 UseCases
├── data/            # Room, DataStore, DTOs/DataSource Supabase, Mappers, Compresor WebP, GPS y WorkManager
├── di/              # Módulos Hilt (Database, Network, Repository @Binds, Location @Binds, Media @Binds, UseCase)
└── presentation/    # Tema Material 3, Mappers UI, Navegación tipada y 7 pantallas con UDF
```

---

## Requisitos y configuración de credenciales

1. **Requisitos:** Android Studio (AGP `8.13.0`, Kotlin `2.2.20`, JDK `17`) y un proyecto en [Supabase](https://supabase.com/).
2. **Credenciales locales (nunca se suben a Git):**
   Copia `local.properties.example` a `local.properties` en la raíz del proyecto y completa tus claves:
   ```properties
   sdk.dir=C\:\\Users\\TU_USUARIO\\AppData\\Local\\Android\\Sdk
   SUPABASE_URL=https://tu-proyecto.supabase.co
   SUPABASE_ANON_KEY=tu_clave_publica_anon_o_publishable
   ```
   Gradle inyecta ambos valores en `BuildConfig` al compilar y falla con un mensaje claro si faltan. `local.properties` está excluido en `.gitignore`.

---

## Migraciones de Supabase (ejecutar en orden)

En el **SQL Editor** de tu proyecto de Supabase, ejecuta los scripts ubicados en `supabase/migrations/` en este orden exacto:

1. `supabase/migrations/001_esquema_inicial.sql` — Habilita PostGIS en `extensions`, crea `incidencias` (con columna `geography(Point, 4326)` generada e índice `GiST`), `votos_incidencia`, el RPC `obtener_incidencias_cercanas`, políticas RLS, bucket `fotos-incidencias` y publicación de Realtime.
2. `supabase/migrations/002_verificacion_postgis.sql` — Script de verificación del esquema `extensions`, índice espacial y plan de ejecución del RPC.
3. `supabase/migrations/003_correciones.sql` — Ajusta el umbral comunitario a 2 votos (alineado con `ReglasDominio.VOTOS_PARA_EN_REVISION`), habilita lectura pública controlada del RPC para `anon`, restringe lectura de `votos_incidencia` al propio usuario y blinda transiciones de estado e inmutabilidad en `BEFORE INSERT OR UPDATE`.

> **Nota sobre Supabase Auth:** en *Authentication → Providers → Email*, puedes desactivar **Confirm email** si deseas que las cuentas creadas en pruebas o en la demostración inicien sesión inmediatamente. Si permanece activo, la app detecta la confirmación pendiente y solicita verificar el correo antes de iniciar sesión.

---

## Compilación y pruebas unitarias

Todas las pruebas unitarias corren en la **JVM local sin necesidad de emulador** (JUnit 4, MockK, Coroutines Test y Turbine):

```powershell
# Ejecutar pruebas unitarias (UseCases de dominio, Mappers de data y LoginViewModel)
.\gradlew.bat testDebugUnitTest --rerun-tasks --info

# Compilar APK de depuración
.\gradlew.bat assembleDebug

# Instalar en dispositivo físico o emulador conectado por USB
.\gradlew.bat installDebug
```

### Pruebas incluidas (`app/src/test/java`)
* `CrearReporteUseCaseTest` — validación de sesión, título, descripción, coordenadas y creación exitosa.
* `CambiarEstadoIncidenciaUseCaseTest` — validación de sesión, existencia, autoría y transiciones válidas/inválidas.
* `IncidenciaMapperTest` — mapeo `DTO → Entity`, ida y vuelta `Domain ↔ Entity` y respaldos seguros.
* `LoginViewModelTest` — validaciones locales, errores de credenciales, emisión de `LoginEfecto.AccesoExitoso` con Turbine y flujo de confirmación pendiente de correo.
