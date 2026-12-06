package com.peluchitos.shop

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*

// ⚠️ Claves de PRUEBA de Stripe (dashboard.stripe.com/test/apikeys). Nunca uses claves reales aquí.
object Keys {
    const val STRIPE_PUBLISHABLE = "pk_test_REEMPLAZA_AQUI"
    const val STRIPE_SECRET = "sk_test_REEMPLAZA_AQUI"
}

// --- Modelos ---
data class NamedRes(val name: String, val url: String)
data class PokeList(val results: List<NamedRes>)
data class RmChar(val id: Int, val name: String, val image: String)
data class RmList(val results: List<RmChar>)
data class PaymentIntentRes(val client_secret: String)

// --- Catálogo: PokéAPI y Rick and Morty API (sin llave) ---
interface PokeApi { @GET("pokemon") suspend fun list(@Query("limit") limit: Int = 12): PokeList }
interface RickApi { @GET("character") suspend fun list(@Query("page") page: Int = 1): RmList }

// --- Pagos: Stripe crea el PaymentIntent y devuelve el client_secret ---
interface StripeApi {
    @FormUrlEncoded
    @POST("v1/payment_intents")
    suspend fun createIntent(
        @Header("Authorization") auth: String,
        @Field("amount") amount: Long,
        @Field("currency") currency: String,
        @Field("automatic_payment_methods[enabled]") auto: Boolean = true
    ): PaymentIntentRes
}

object Api {
    private fun <T> build(base: String, c: Class<T>): T = Retrofit.Builder()
        .baseUrl(base).addConverterFactory(GsonConverterFactory.create()).build().create(c)

    val poke: PokeApi by lazy { build("https://pokeapi.co/api/v2/", PokeApi::class.java) }
    val rick: RickApi by lazy { build("https://rickandmortyapi.com/api/", RickApi::class.java) }
    val stripe: StripeApi by lazy { build("https://api.stripe.com/", StripeApi::class.java) }
}
