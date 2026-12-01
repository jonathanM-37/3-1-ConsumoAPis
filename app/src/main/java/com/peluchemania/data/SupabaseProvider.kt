package com.peluchemania.data

import com.peluchemania.BuildConfig
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest

/** Cliente único de Supabase para toda la app. La URL y la llave salen de local.properties. */
object SupabaseProvider {
    val client by lazy {
        createSupabaseClient(
            supabaseUrl = BuildConfig.SUPABASE_URL,
            supabaseKey = BuildConfig.SUPABASE_KEY
        ) {
            install(Auth)      // registro, inicio de sesión y token JWT
            install(Postgrest) // acceso a las tablas por la API REST
        }
    }
}
