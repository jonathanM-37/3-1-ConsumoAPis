package com.peluchemania.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.peluchemania.data.CartItem
import com.peluchemania.data.Pedido
import com.peluchemania.ui.MainViewModel

@Composable
fun CarritoScreen(vm: MainViewModel, onContinuar: () -> Unit) {
    val carrito by vm.carrito.collectAsStateWithLifecycle()
    val total = carrito.sumOf { it.subtotal }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Mi carrito", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        if (carrito.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) {
                Text("Tu carrito está vacío", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(carrito, key = { it.producto.id }) { item ->
                    FilaCarrito(
                        item = item,
                        onMas = { vm.cambiarCantidad(item.producto.id, +1) },
                        onMenos = { vm.cambiarCantidad(item.producto.id, -1) },
                        onQuitar = { vm.quitarDelCarrito(item.producto.id) }
                    )
                }
            }
            HorizontalDivider(Modifier.padding(vertical = 12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Total", style = MaterialTheme.typography.titleMedium)
                Text(total.mxn(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(12.dp))
            Button(onClick = onContinuar, modifier = Modifier.fillMaxWidth().height(50.dp)) {
                Text("Continuar con el pedido")
            }
        }
    }
}

@Composable
private fun FilaCarrito(item: CartItem, onMas: () -> Unit, onMenos: () -> Unit, onQuitar: () -> Unit) {
    Card {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            AsyncImage(
                model = item.producto.imagenUrl,
                contentDescription = item.producto.nombre,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(72.dp).clip(RoundedCornerShape(12.dp))
            )
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(item.producto.nombre, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(item.producto.precio.mxn(), color = MaterialTheme.colorScheme.primary)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onMenos) { Icon(Icons.Default.Remove, contentDescription = "Quitar uno") }
                    Text("${item.cantidad}", fontWeight = FontWeight.Bold)
                    IconButton(onClick = onMas) { Icon(Icons.Default.Add, contentDescription = "Agregar uno") }
                }
            }
            IconButton(onClick = onQuitar) {
                Icon(Icons.Default.Delete, contentDescription = "Eliminar", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
fun CheckoutScreen(vm: MainViewModel, onVolver: () -> Unit, onPedidoCreado: (Long) -> Unit) {
    val carrito by vm.carrito.collectAsStateWithLifecycle()
    val ocupado by vm.ocupado.collectAsStateWithLifecycle()
    var direccion by remember { mutableStateOf("") }
    var metodo by remember { mutableStateOf("contra_entrega") }
    val total = carrito.sumOf { it.subtotal }

    Column(Modifier.fillMaxSize()) {
        IconButton(onClick = onVolver) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Regresar")
        }
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            Text("Finalizar pedido", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = direccion,
                onValueChange = { direccion = it },
                label = { Text("Dirección de envío") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(16.dp))
            Text("Método de pago", fontWeight = FontWeight.SemiBold)
            listOf("contra_entrega" to "Pago contra entrega", "transferencia" to "Transferencia").forEach { (valor, texto) ->
                Row(
                    Modifier.fillMaxWidth().selectable(selected = metodo == valor, onClick = { metodo = valor }, role = Role.RadioButton),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(selected = metodo == valor, onClick = null)
                    Text(texto, modifier = Modifier.padding(start = 8.dp, top = 12.dp, bottom = 12.dp))
                }
            }
            Spacer(Modifier.height(8.dp))
            Text("Resumen", fontWeight = FontWeight.SemiBold)
            carrito.forEach {
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${it.cantidad} × ${it.producto.nombre}", modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(it.subtotal.mxn())
                }
            }
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Total", style = MaterialTheme.typography.titleMedium)
                Text(total.mxn(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = { vm.confirmarPedido(direccion, metodo, onPedidoCreado) },
                enabled = !ocupado && carrito.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                if (ocupado) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                else Text("Confirmar pedido")
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun ConfirmacionScreen(idPedido: Long, onVerPedidos: () -> Unit, onSeguirComprando: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Default.CheckCircle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(88.dp)
        )
        Spacer(Modifier.height(16.dp))
        Text("¡Pedido realizado!", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Número de pedido: #$idPedido", style = MaterialTheme.typography.titleMedium)
        Text("Estado: Pendiente de confirmación", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(28.dp))
        Button(onClick = onVerPedidos, modifier = Modifier.fillMaxWidth().height(50.dp)) { Text("Ver mis pedidos") }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = onSeguirComprando, modifier = Modifier.fillMaxWidth().height(50.dp)) {
            Text("Seguir comprando")
        }
    }
}

@Composable
fun PedidosScreen(vm: MainViewModel) {
    val pedidos by vm.pedidos.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { vm.cargarPedidos() }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Mis pedidos", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        if (pedidos.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) {
                Text("Aún no tienes pedidos", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(pedidos, key = { it.id }) { TarjetaPedido(it) }
            }
        }
    }
}

@Composable
private fun TarjetaPedido(p: Pedido) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Pedido #${p.id}", fontWeight = FontWeight.Bold)
                Text(p.estado.estadoLegible(), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
            }
            Text(p.creadoEn.take(10), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            p.detalle.forEach {
                Text("${it.cantidad} × ${it.productos?.nombre ?: "Peluche"}  ·  ${it.precioUnitario.mxn()}")
            }
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(p.metodoPago.metodoLegible(), color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(p.total.mxn(), fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun PerfilScreen(vm: MainViewModel) {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Mi perfil", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))
        Text("Correo", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(vm.correo(), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(24.dp))
        OutlinedButton(onClick = { vm.cerrarSesion() }, modifier = Modifier.fillMaxWidth().height(50.dp)) {
            Text("Cerrar sesión")
        }
    }
}
