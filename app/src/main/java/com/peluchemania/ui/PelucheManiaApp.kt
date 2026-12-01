package com.peluchemania.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.peluchemania.ui.screens.BienvenidaScreen
import com.peluchemania.ui.screens.CarritoScreen
import com.peluchemania.ui.screens.CheckoutScreen
import com.peluchemania.ui.screens.ConfirmacionScreen
import com.peluchemania.ui.screens.DetalleScreen
import com.peluchemania.ui.screens.InicioScreen
import com.peluchemania.ui.screens.LoginScreen
import com.peluchemania.ui.screens.PedidosScreen
import com.peluchemania.ui.screens.PerfilScreen
import com.peluchemania.ui.screens.RegistroScreen

object Rutas {
    const val BIENVENIDA = "bienvenida"
    const val LOGIN = "login"
    const val REGISTRO = "registro"
    const val INICIO = "inicio"
    const val CARRITO = "carrito"
    const val PEDIDOS = "pedidos"
    const val PERFIL = "perfil"
    const val CHECKOUT = "checkout"
    const val DETALLE = "detalle/{id}"
    const val CONFIRMACION = "confirmacion/{id}"
}

private data class Pestana(val ruta: String, val titulo: String, val icono: ImageVector)

private val pestanas = listOf(
    Pestana(Rutas.INICIO, "Inicio", Icons.Default.Home),
    Pestana(Rutas.CARRITO, "Carrito", Icons.Default.ShoppingCart),
    Pestana(Rutas.PEDIDOS, "Pedidos", Icons.Default.Receipt),
    Pestana(Rutas.PERFIL, "Perfil", Icons.Default.Person)
)

@Composable
fun PelucheManiaApp(vm: MainViewModel = viewModel()) {
    val nav = rememberNavController()
    val sesion by vm.sesion.collectAsStateWithLifecycle()
    val mensaje by vm.mensaje.collectAsStateWithLifecycle()
    val carrito by vm.carrito.collectAsStateWithLifecycle()
    val snack = remember { SnackbarHostState() }
    val entrada by nav.currentBackStackEntryAsState()
    val rutaActual = entrada?.destination?.route

    // Mensajes de éxito/error en un Snackbar
    LaunchedEffect(mensaje) {
        mensaje?.let {
            snack.showSnackbar(it)
            vm.limpiarMensaje()
        }
    }

    // Un solo lugar decide si se muestra la zona pública o la de la tienda
    LaunchedEffect(sesion, rutaActual) {
        val enAcceso = rutaActual in setOf(Rutas.BIENVENIDA, Rutas.LOGIN, Rutas.REGISTRO)
        if (sesion == true && enAcceso) {
            nav.navigate(Rutas.INICIO) { popUpTo(nav.graph.id) { inclusive = true } }
        } else if (sesion == false && rutaActual != null && !enAcceso) {
            nav.navigate(Rutas.LOGIN) { popUpTo(nav.graph.id) { inclusive = true } }
        } else if (sesion == false && rutaActual == Rutas.BIENVENIDA) {
            nav.navigate(Rutas.LOGIN) { popUpTo(nav.graph.id) { inclusive = true } }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snack) },
        bottomBar = {
            if (rutaActual in pestanas.map { it.ruta }) {
                NavigationBar {
                    pestanas.forEach { tab ->
                        NavigationBarItem(
                            selected = rutaActual == tab.ruta,
                            onClick = {
                                nav.navigate(tab.ruta) {
                                    popUpTo(Rutas.INICIO) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                if (tab.ruta == Rutas.CARRITO && carrito.isNotEmpty()) {
                                    BadgedBox(badge = { Badge { Text("${carrito.sumOf { it.cantidad }}") } }) {
                                        Icon(tab.icono, contentDescription = tab.titulo)
                                    }
                                } else {
                                    Icon(tab.icono, contentDescription = tab.titulo)
                                }
                            },
                            label = { Text(tab.titulo) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = Rutas.BIENVENIDA,
            modifier = Modifier.padding(padding)
        ) {
            composable(Rutas.BIENVENIDA) { BienvenidaScreen() }
            composable(Rutas.LOGIN) {
                LoginScreen(vm, onIrARegistro = { nav.navigate(Rutas.REGISTRO) })
            }
            composable(Rutas.REGISTRO) {
                RegistroScreen(vm, onVolver = { nav.popBackStack() })
            }
            composable(Rutas.INICIO) {
                InicioScreen(vm, onProducto = { nav.navigate("detalle/$it") })
            }
            composable(
                Rutas.DETALLE,
                arguments = listOf(navArgument("id") { type = NavType.LongType })
            ) { backStack ->
                DetalleScreen(
                    vm = vm,
                    id = backStack.arguments?.getLong("id") ?: 0L,
                    onVolver = { nav.popBackStack() }
                )
            }
            composable(Rutas.CARRITO) {
                CarritoScreen(vm, onContinuar = { nav.navigate(Rutas.CHECKOUT) })
            }
            composable(Rutas.CHECKOUT) {
                CheckoutScreen(
                    vm = vm,
                    onVolver = { nav.popBackStack() },
                    onPedidoCreado = { id ->
                        nav.navigate("confirmacion/$id") {
                            popUpTo(Rutas.INICIO)
                        }
                    }
                )
            }
            composable(
                Rutas.CONFIRMACION,
                arguments = listOf(navArgument("id") { type = NavType.LongType })
            ) { backStack ->
                ConfirmacionScreen(
                    idPedido = backStack.arguments?.getLong("id") ?: 0L,
                    onVerPedidos = {
                        nav.navigate(Rutas.PEDIDOS) { popUpTo(Rutas.INICIO) }
                    },
                    onSeguirComprando = {
                        nav.navigate(Rutas.INICIO) { popUpTo(Rutas.INICIO) { inclusive = true } }
                    }
                )
            }
            composable(Rutas.PEDIDOS) { PedidosScreen(vm) }
            composable(Rutas.PERFIL) { PerfilScreen(vm) }
        }
    }
}
