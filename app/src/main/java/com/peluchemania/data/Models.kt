package com.peluchemania.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Categoria(
    val id: Long,
    val nombre: String
)

@Serializable
data class Producto(
    val id: Long,
    val nombre: String,
    val descripcion: String? = null,
    val franquicia: String? = null,
    val tamano: String? = null,
    val precio: Double,
    val existencias: Int = 0,
    @SerialName("imagen_url") val imagenUrl: String? = null,
    @SerialName("categoria_id") val categoriaId: Long? = null,
    @SerialName("en_oferta") val enOferta: Boolean = false
)

/** Elemento del carrito (solo vive en memoria). */
data class CartItem(val producto: Producto, val cantidad: Int) {
    val subtotal: Double get() = producto.precio * cantidad
}

/** Pedido tal como lo devuelve la API, con sus renglones anidados (JOIN de PostgREST). */
@Serializable
data class Pedido(
    val id: Long,
    val total: Double,
    val direccion: String,
    @SerialName("metodo_pago") val metodoPago: String,
    val estado: String,
    @SerialName("created_at") val creadoEn: String,
    @SerialName("detalle_pedido") val detalle: List<DetallePedido> = emptyList()
)

@Serializable
data class DetallePedido(
    val cantidad: Int,
    @SerialName("precio_unitario") val precioUnitario: Double,
    val productos: ProductoNombre? = null
)

@Serializable
data class ProductoNombre(val nombre: String)

/** Parámetros de la función remota (RPC) crear_pedido. */
@Serializable
data class ItemPedidoParam(
    @SerialName("producto_id") val productoId: Long,
    val cantidad: Int
)

@Serializable
data class CrearPedidoParams(
    @SerialName("p_direccion") val direccion: String,
    @SerialName("p_metodo_pago") val metodoPago: String,
    @SerialName("p_items") val items: List<ItemPedidoParam>
)
