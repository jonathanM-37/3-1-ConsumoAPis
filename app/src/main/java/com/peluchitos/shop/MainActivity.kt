package com.peluchitos.shop

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.stripe.android.PaymentConfiguration
import com.stripe.android.paymentsheet.PaymentSheet
import com.stripe.android.paymentsheet.PaymentSheetResult
import com.stripe.android.paymentsheet.rememberPaymentSheet
import kotlinx.coroutines.launch

data class Plush(val id: Int, val name: String, val franchise: String, val image: String, val price: Int)

class ShopVM : ViewModel() {
    var items by mutableStateOf(listOf<Plush>())
    val cart = mutableStateListOf<Plush>()
    var filter by mutableStateOf("Todas")
    var msg by mutableStateOf<String?>(null)
    var loading by mutableStateOf(true)

    private fun price(id: Int) = 199 + (id % 5) * 50 // MXN

    init { load() }

    fun load() = viewModelScope.launch {
        try {
            val poke = Api.poke.list().results.map {
                val id = it.url.trimEnd('/').substringAfterLast('/').toInt()
                Plush(id, "Peluche ${it.name.replaceFirstChar { c -> c.uppercase() }}", "Pokémon",
                    "https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/other/official-artwork/$id.png",
                    price(id))
            }
            val rick = Api.rick.list().results.take(12).map {
                Plush(1000 + it.id, "Peluche ${it.name}", "Rick and Morty", it.image, price(it.id))
            }
            items = poke + rick
        } catch (e: Exception) { msg = "Error al cargar catálogo: ${e.message}" }
        loading = false
    }

    fun checkout(onSecret: (String) -> Unit) = viewModelScope.launch {
        try {
            val cents = cart.sumOf { it.price } * 100L
            onSecret(Api.stripe.createIntent("Bearer ${Keys.STRIPE_SECRET}", cents, "mxn").client_secret)
        } catch (e: Exception) { msg = "Error con Stripe: ${e.message}" }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        PaymentConfiguration.init(applicationContext, Keys.STRIPE_PUBLISHABLE)
        setContent { MaterialTheme { ShopScreen() } }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShopScreen(vm: ShopVM = viewModel()) {
    val snack = remember { SnackbarHostState() }
    val sheet = rememberPaymentSheet { r ->
        when (r) {
            is PaymentSheetResult.Completed -> { vm.cart.clear(); vm.msg = "¡Pago exitoso! 🧸" }
            is PaymentSheetResult.Canceled -> vm.msg = "Pago cancelado"
            is PaymentSheetResult.Failed -> vm.msg = "Error: ${r.error.message}"
        }
    }
    LaunchedEffect(vm.msg) { vm.msg?.let { snack.showSnackbar(it); vm.msg = null } }

    val franchises = listOf("Todas") + vm.items.map { it.franchise }.distinct()
    val shown = vm.items.filter { vm.filter == "Todas" || it.franchise == vm.filter }
    val total = vm.cart.sumOf { it.price }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Peluchitos 🧸") }) },
        snackbarHost = { SnackbarHost(snack) },
        bottomBar = {
            if (vm.cart.isNotEmpty()) Surface(tonalElevation = 8.dp) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${vm.cart.size} peluches · \$$total MXN", Modifier.weight(1f))
                    TextButton(onClick = { vm.cart.clear() }) { Text("Vaciar") }
                    Button(onClick = {
                        vm.checkout { secret ->
                            sheet.presentWithPaymentIntent(secret, PaymentSheet.Configuration("Peluchitos"))
                        }
                    }) { Text("Pagar") }
                }
            }
        }
    ) { pad ->
        Column(Modifier.padding(pad)) {
            LazyRow(contentPadding = PaddingValues(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(franchises.size) { i ->
                    FilterChip(vm.filter == franchises[i], { vm.filter = franchises[i] }, { Text(franchises[i]) })
                }
            }
            if (vm.loading) Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
            LazyVerticalGrid(GridCells.Fixed(2), contentPadding = PaddingValues(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(shown.size) { i ->
                    val p = shown[i]
                    Card {
                        Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            AsyncImage(p.image, p.name, Modifier.fillMaxWidth().height(130.dp), contentScale = ContentScale.Fit)
                            Text(p.name, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                            Text(p.franchise, style = MaterialTheme.typography.bodySmall)
                            Text("\$${p.price} MXN", style = MaterialTheme.typography.titleMedium)
                            Button(onClick = { vm.cart.add(p) }) { Text("Agregar") }
                        }
                    }
                }
            }
        }
    }
}
