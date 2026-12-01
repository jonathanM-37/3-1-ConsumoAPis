@file:OptIn(ExperimentalMaterial3Api::class)

package com.peluchemania.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.peluchemania.R
import com.peluchemania.data.Producto
import com.peluchemania.ui.MainViewModel

@Composable
fun InicioScreen(vm: MainViewModel, onProducto: (Long) -> Unit) {
    val productos by vm.productos.collectAsStateWithLifecycle()
    val categorias by vm.categorias.collectAsStateWithLifecycle()
    val cargando by vm.cargandoCatalogo.collectAsStateWithLifecycle()
    val error by vm.errorCatalogo.collectAsStateWithLifecycle()
    val categoriaSel by vm.categoriaSel.collectAsStateWithLifecycle()
    val busqueda by vm.busqueda.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { vm.cargarCatalogo() }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
            Image(
                painter = painterResource(R.drawable.logo_peluchemania),
                contentDescription = null,
                modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp))
            )
            Text(
                "  PelucheMania",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }
        OutlinedTextField(
            value = busqueda,
            onValueChange = vm::buscar,
            placeholder = { Text("Buscar peluche o franquicia") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(vertical = 8.dp)
        ) {
            item {
                FilterChip(
                    selected = categoriaSel == null,
                    onClick = { vm.seleccionarCategoria(null) },
                    label = { Text("Todos") }
                )
            }
            items(categorias, key = { it.id }) { cat ->
                FilterChip(
                    selected = categoriaSel == cat.id,
                    onClick = { vm.seleccionarCategoria(cat.id) },
                    label = { Text(cat.nombre) }
                )
            }
        }

        when {
            cargando && productos.isEmpty() -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                CircularProgressIndicator()
            }
            error != null -> Column(
                Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("No se pudo cargar el catálogo", fontWeight = FontWeight.Bold)
                Text(error ?: "", color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = { vm.cargarCatalogo() }) { Text("Reintentar") }
            }
            productos.isEmpty() -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                Text("No encontramos peluches con ese filtro")
            }
            else -> LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(productos, key = { it.id }) { p ->
                    ProductoCard(p, onClick = { onProducto(p.id) })
                }
            }
        }
    }
}

@Composable
private fun ProductoCard(p: Producto, onClick: () -> Unit) {
    Card(onClick = onClick) {
        Box {
            AsyncImage(
                model = p.imagenUrl,
                contentDescription = p.nombre,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().aspectRatio(1f)
            )
            if (p.enOferta) Etiqueta("OFERTA", Modifier.align(Alignment.TopStart).padding(8.dp))
            if (p.existencias == 0) Etiqueta("AGOTADO", Modifier.align(Alignment.TopEnd).padding(8.dp))
        }
        Column(Modifier.padding(12.dp)) {
            Text(p.nombre, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                p.franquicia ?: "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(p.precio.mxn(), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun Etiqueta(texto: String, modifier: Modifier = Modifier) {
    Text(
        texto,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onPrimary,
        modifier = modifier
            .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    )
}

@Composable
fun DetalleScreen(vm: MainViewModel, id: Long, onVolver: () -> Unit) {
    var producto by remember { mutableStateOf<Producto?>(null) }
    var cargando by remember { mutableStateOf(true) }

    LaunchedEffect(id) {
        producto = vm.obtenerProducto(id)
        cargando = false
    }

    Column(Modifier.fillMaxSize()) {
        IconButton(onClick = onVolver) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Regresar")
        }
        val p = producto
        when {
            cargando -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
            p == null -> Box(Modifier.fillMaxSize(), Alignment.Center) { Text("No se encontró el producto") }
            else -> Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
                AsyncImage(
                    model = p.imagenUrl,
                    contentDescription = p.nombre,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(20.dp))
                )
                Spacer(Modifier.height(16.dp))
                Text(p.nombre, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(p.franquicia ?: "", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                Text(
                    p.precio.mxn(),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                Text("Tamaño: ${p.tamano ?: "N/D"}")
                Text(
                    if (p.existencias > 0) "Existencias: ${p.existencias}" else "Agotado",
                    color = if (p.existencias > 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error
                )
                Spacer(Modifier.height(12.dp))
                Text(p.descripcion ?: "")
                Spacer(Modifier.height(20.dp))
                Button(
                    onClick = { vm.agregarAlCarrito(p) },
                    enabled = p.existencias > 0,
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) { Text("Agregar al carrito") }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
