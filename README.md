# PelucheMania (Android · Kotlin · Jetpack Compose · Supabase)

App de comercio electrónico de peluches. Consume la API REST de Supabase (PostgREST + Auth).

## 1. Configurar Supabase (gratis, sin tarjeta)
1. Crea un proyecto en https://supabase.com.
2. SQL Editor > New query > pega `supabase/01_esquema_y_datos.sql` > Run.
3. Authentication > Providers > Email: para pruebas desactiva "Confirm email".
4. Project Settings > API: copia la **Project URL** y la llave **anon / publishable**.

## 2. Configurar la app
Agrega al archivo `local.properties` (en la raíz del proyecto, junto a `sdk.dir`):

```
SUPABASE_URL=https://TU-PROYECTO.supabase.co
SUPABASE_KEY=TU_ANON_O_PUBLISHABLE_KEY
```

Abre la carpeta en Android Studio, espera el Gradle Sync y ejecuta en un emulador o teléfono con internet.

## 3. Endpoints de la API que usa la app
| Función | Llamada de la librería | Petición HTTP equivalente |
|---|---|---|
| Registro | `auth.signUpWith(Email)` | `POST /auth/v1/signup` |
| Inicio de sesión | `auth.signInWith(Email)` | `POST /auth/v1/token?grant_type=password` |
| Categorías | `from("categorias").select()` | `GET /rest/v1/categorias` |
| Catálogo / búsqueda | `from("productos").select { filter {…} }` | `GET /rest/v1/productos?categoria_id=eq.1&or=(nombre.ilike.*x*,…)` |
| Crear pedido | `postgrest.rpc("crear_pedido", …)` | `POST /rest/v1/rpc/crear_pedido` |
| Mis pedidos (con JOIN) | `from("pedidos").select(Columns.raw("*, detalle_pedido(…)"))` | `GET /rest/v1/pedidos?select=*,detalle_pedido(...)` |

## 4. Estructura
```
app/src/main/java/com/peluchemania/
  MainActivity.kt
  data/   Models.kt · SupabaseProvider.kt · PelucheRepository.kt   (capa de API)
  ui/     MainViewModel.kt · PelucheManiaApp.kt (navegación)
  ui/screens/  AuthScreens · CatalogoScreens · PedidoScreens · Util
supabase/01_esquema_y_datos.sql
```

## 5. Si Android Studio da problemas al abrir
Crea un proyecto nuevo "Empty Activity" (Kotlin, paquete `com.peluchemania`, minSdk 26) y copia dentro:
`app/src/main/`, `app/build.gradle.kts`, `build.gradle.kts`, `settings.gradle.kts` y `gradle.properties`.
Si pide actualizar versiones de AGP/Kotlin/Compose BOM, acepta.
