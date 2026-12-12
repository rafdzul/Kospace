package com.example.kospace.data.remote

import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.storage.Storage
import io.ktor.client.engine.okhttp.OkHttp
import java.util.concurrent.TimeUnit
import kotlin.time.Duration.Companion.seconds

object SupabaseClient {
    val client = createSupabaseClient(
        supabaseUrl = "https://mqibruwzjfwrwmjbhdsf.supabase.co",
        supabaseKey = "sb_publishable_Rqb-Gl6qJHMPm24msbOHXQ_JklnZbrl"
    ) {
        requestTimeout = 60.seconds
        httpEngine = OkHttp.create {
            config {
                connectTimeout(30, TimeUnit.SECONDS)
                readTimeout(60, TimeUnit.SECONDS)
                writeTimeout(60, TimeUnit.SECONDS)
            }
        }
        install(Postgrest)
        install(Auth)
        install(Storage)
    }
}
