package com.peluchemania.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.peluchemania.data.CartItem
import com.peluchemania.data.Categoria
import com.peluchemania.data.Pedido
import com.peluchemania.data.PelucheRepository
import com.peluchemania.data.Producto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class MainViewModel : ViewModel() {

    private val repo = PelucheRepository()

    // null = verificando sesión (pantalla de bienvenida), true = con sesión, false = sin sesión
    private val _sesion = MutableStateFlow<Boolean?>(null)
    val sesion: StateFlow<Boolean?> = _sesion.asStateFlow()

    private val _mensaje = MutableStateFlow<String?>(null)
    val mensaje: StateFlow<String?> = _mensaje.asStateFlow()

    private val _ocupado = MutableStateFlow(false)
    val ocupado: StateFlow<Boolean> = _ocupado.asStateFlow()

    private val _categorias = MutableStateFlow<List<Categoria>>(emptyList())
    val categorias: StateFlow<List<Categoria>> = _categorias.asStateFlow()

    private val _productos = MutableStateFlow<List<Producto>>(emptyList())
    val productos: StateFlow<List<Producto>> = _productos.asStateFlow()

    private val _cargandoCatalogo = MutableStateFlow(false)
    val cargandoCatalogo: StateFlow<Boolean> = _cargandoCatalogo.asStateFlow()

    private val _errorCatalogo = MutableStateFlow<String?>(null)
    val errorCatalogo: StateFlow<String?> = _errorCatalogo.asStateFlow()

    private val _categoriaSel = MutableStateFlow<Long?>(null)
    val categoriaSel: StateFlow<Long?> = _categoriaSel.asStateFlow()

    private val _busqueda = MutableStateFlow("")
    val busqueda: StateFlow<String> = _busqueda.asStateFlow()

    private val _carrito = MutableStateFlow<List<CartItem>>(emptyList())
    val carrito: StateFlow<List<CartItem>> = _carrito.asStateFlow()

    private val _pedidos = MutableStateFlow<List<Pedido>>(emptyList())
    val pedidos: StateFlow<List<Pedido>> = _pedidos.asStateFlow()

    private var catalogoJob: Job? = null

    init {
        viewModelScope.launch {
            delay(1200) // la bienvenida se alcanza a ver
            _sesion.value = try {
                repo.haySesion()
            } catch (e: Exception) {
                false
            }
        }
    }

    private fun Throwable.legible(): String =
        message?.lineSequence()?.firstOrNull()?.takeIf { it.isNotBlank() } ?: "Error de conexión"

    fun limpiarMensaje() { _mensaje.value = null }

    // ---------- Sesión ----------

    fun iniciarSesion(correo: String, contrasena: String) {
        if (correo.isBlank() || contrasena.isBlank()) {
            _mensaje.value = "Captura tu correo y contraseña"
            return
        }
        viewModelScope.launch {
            _ocupado.value = true
            try {
                repo.iniciarSesion(correo.trim(), contrasena)
                _sesion.value = true
            } catch (e: Exception) {
                _mensaje.value = "No se pudo iniciar sesión: ${e.legible()}"
            } finally {
                _ocupado.value = false
            }
        }
    }

    fun registrar(nombre: String, telefono: String, correo: String, contrasena: String) {
        if (nombre.isBlank() || correo.isBlank()) {
            _mensaje.value = "Captura tu nombre y correo"
            return
        }
        if (contrasena.length < 6) {
            _mensaje.value = "La contraseña debe tener al menos 6 caracteres"
            return
        }
        viewModelScope.launch {
            _ocupado.value = true
            try {
                val conSesion = repo.registrar(nombre.trim(), telefono.trim(), correo.trim(), contrasena)
                if (conSesion) {
                    _sesion.value = true
                } else {
                    _mensaje.value = "Cuenta creada. Confirma tu correo e inicia sesión."
                }
            } catch (e: Exception) {
                _mensaje.value = "No se pudo registrar: ${e.legible()}"
            } finally {
                _ocupado.value = false
            }
        }
    }

    fun cerrarSesion() {
        viewModelScope.launch {
            try {
                repo.cerrarSesion()
            } catch (e: Exception) {
                // si falla la red igual se cierra localmente
            }
            _carrito.value = emptyList()
            _pedidos.value = emptyList()
            _sesion.value = false
        }
    }

    fun correo(): String = repo.correoActual()

    // ---------- Catálogo ----------

    private fun lanzarCatalogo(espera: Long = 0) {
        catalogoJob?.cancel()
        catalogoJob = viewModelScope.launch {
            if (espera > 0) delay(espera)
            _cargandoCatalogo.value = true
            _errorCatalogo.value = null
            try {
                if (_categorias.value.isEmpty()) _categorias.value = repo.categorias()
                _productos.value = repo.productos(_categoriaSel.value, _busqueda.value)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _errorCatalogo.value = e.legible()
            } finally {
                _cargandoCatalogo.value = false
            }
        }
    }

    fun cargarCatalogo() = lanzarCatalogo()

    fun seleccionarCategoria(id: Long?) {
        _categoriaSel.value = id
        lanzarCatalogo()
    }

    fun buscar(texto: String) {
        _busqueda.value = texto
        lanzarCatalogo(espera = 400)
    }

    suspend fun obtenerProducto(id: Long): Producto? =
        _productos.value.find { it.id == id } ?: try {
            repo.producto(id)
        } catch (e: Exception) {
            null
        }

    // ---------- Carrito (en memoria) ----------

    fun agregarAlCarrito(p: Producto) {
        val actual = _carrito.value
        val item = actual.find { it.producto.id == p.id }
        val cantidad = (item?.cantidad ?: 0) + 1
        if (cantidad > p.existencias) {
            _mensaje.value = "No hay más existencias de ${p.nombre}"
            return
        }
        _carrito.value = if (item == null) {
            actual + CartItem(p, 1)
        } else {
            actual.map { if (it.producto.id == p.id) it.copy(cantidad = cantidad) else it }
        }
        _mensaje.value = "${p.nombre} agregado al carrito"
    }

    fun cambiarCantidad(id: Long, delta: Int) {
        _carrito.value = _carrito.value.mapNotNull { item ->
            if (item.producto.id != id) {
                item
            } else {
                val nueva = item.cantidad + delta
                when {
                    nueva <= 0 -> null
                    nueva > item.producto.existencias -> item
                    else -> item.copy(cantidad = nueva)
                }
            }
        }
    }

    fun quitarDelCarrito(id: Long) {
        _carrito.value = _carrito.value.filter { it.producto.id != id }
    }

    // ---------- Pedidos ----------

    fun confirmarPedido(direccion: String, metodoPago: String, alExito: (Long) -> Unit) {
        if (direccion.isBlank()) {
            _mensaje.value = "Captura la dirección de envío"
            return
        }
        val items = _carrito.value
        if (items.isEmpty()) return
        viewModelScope.launch {
            _ocupado.value = true
            try {
                val id = repo.crearPedido(items, direccion.trim(), metodoPago)
                _carrito.value = emptyList()
                alExito(id)
            } catch (e: Exception) {
                _mensaje.value = "No se pudo crear el pedido: ${e.legible()}"
            } finally {
                _ocupado.value = false
            }
        }
    }

    fun cargarPedidos() {
        viewModelScope.launch {
            try {
                _pedidos.value = repo.misPedidos()
            } catch (e: Exception) {
                _mensaje.value = "No se pudieron cargar tus pedidos: ${e.legible()}"
            }
        }
    }
}
