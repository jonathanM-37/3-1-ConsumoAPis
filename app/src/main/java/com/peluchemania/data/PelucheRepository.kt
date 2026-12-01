package com.peluchemania.data

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** Todas las llamadas a la API externa (Supabase) están concentradas aquí. */
class PelucheRepository(
    private val supabase: SupabaseClient = SupabaseProvider.client
) {

    // ---------- Autenticación (Supabase Auth: /auth/v1) ----------

    suspend fun haySesion(): Boolean {
        supabase.auth.awaitInitialization()
        return supabase.auth.currentSessionOrNull() != null
    }

    suspend fun iniciarSesion(correo: String, contrasena: String) {
        supabase.auth.signInWith(Email) {
            email = correo
            password = contrasena
        }
    }

    /** Devuelve true si la cuenta quedó con sesión activa (false si pide confirmar el correo). */
    suspend fun registrar(nombre: String, telefono: String, correo: String, contrasena: String): Boolean {
        supabase.auth.signUpWith(Email) {
            email = correo
            password = contrasena
            data = buildJsonObject {
                put("nombre", nombre)
                put("telefono", telefono)
            }
        }
        return supabase.auth.currentSessionOrNull() != null
    }

    suspend fun cerrarSesion() = supabase.auth.signOut()

    fun correoActual(): String = supabase.auth.currentUserOrNull()?.email ?: ""

    // ---------- Catálogo (PostgREST: GET /rest/v1/categorias y /productos) ----------

    suspend fun categorias(): List<Categoria> =
        supabase.from("categorias").select {
            order("id", Order.ASCENDING)
        }.decodeList<Categoria>()

    suspend fun productos(categoriaId: Long?, texto: String): List<Producto> =
        supabase.from("productos").select {
            filter {
                if (categoriaId != null) eq("categoria_id", categoriaId)
                if (texto.isNotBlank()) {
                    or {
                        ilike("nombre", "%$texto%")
                        ilike("franquicia", "%$texto%")
                    }
                }
            }
            order("nombre", Order.ASCENDING)
        }.decodeList<Producto>()

    suspend fun producto(id: Long): Producto =
        supabase.from("productos").select {
            filter { eq("id", id) }
        }.decodeSingle<Producto>()

    // ---------- Pedidos ----------

    /** Llama a la función SQL crear_pedido (POST /rest/v1/rpc/crear_pedido). Devuelve el id del pedido. */
    suspend fun crearPedido(items: List<CartItem>, direccion: String, metodoPago: String): Long {
        val parametros = buildJsonObject {
            put("p_direccion", direccion)
            put("p_metodo_pago", metodoPago)
            put("p_items", buildJsonArray {
                items.forEach { item ->
                    add(buildJsonObject {
                        put("producto_id", item.producto.id)
                        put("cantidad", item.cantidad)
                    })
                }
            })
        }
        return supabase.postgrest.rpc("crear_pedido", parametros).decodeAs<Long>()
    }

    /** Historial del usuario con sus renglones (JOIN anidado). RLS limita a los pedidos propios. */
    suspend fun misPedidos(): List<Pedido> =
        supabase.from("pedidos").select(
            Columns.raw("*, detalle_pedido(cantidad, precio_unitario, productos(nombre))")
        ) {
            order("created_at", Order.DESCENDING)
        }.decodeList<Pedido>()
}