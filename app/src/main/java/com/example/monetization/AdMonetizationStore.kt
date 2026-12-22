package com.example.monetization

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class MonetizationState(
    val adsRemoved: Boolean = false,
    val purchasedAtIso: String? = null,
    val productId: String = AdMonetizationStore.PRODUCT_ID_REMOVE_ADS,
    val priceLabel: String = AdMonetizationStore.PRICE_LABEL_EUR
)

data class HouseAdCreative(
    val id: String,
    val badge: String,
    val headline: String,
    val subtitle: String
)

object AdMonetizationStore {
    const val PRODUCT_ID_REMOVE_ADS = "mostazafake_remove_ads_002"
    const val PRICE_LABEL_EUR = "0,02 €"

    private const val PREFS_NAME = "mostazafake_monetization_prefs"
    private const val KEY_ADS_REMOVED = "ads_removed_forever"
    private const val KEY_PURCHASED_AT = "ads_removed_purchased_at"

    val defaultHouseAds: List<HouseAdCreative> = listOf(
        HouseAdCreative(
            id = "remove_ads_promo",
            badge = "ANUNCIO",
            headline = "MostazaFake Sin Anuncios",
            subtitle = "Pago único de 0,02 € para siempre"
        ),
        HouseAdCreative(
            id = "mostazalabs_space",
            badge = "ANUNCIO",
            headline = "Espacio publicitario • MostazaLabs",
            subtitle = "Banner listo para conectar red de anuncios"
        ),
        HouseAdCreative(
            id = "clean_studio_promo",
            badge = "ANUNCIO",
            headline = "¿Prefieres tu estudio limpio?",
            subtitle = "Desactiva esta franja en Ajustes por 0,02 €"
        )
    )

    private val _state = MutableStateFlow(MonetizationState())
    val state: StateFlow<MonetizationState> = _state.asStateFlow()

    @Volatile
    private var initialized = false

    fun ensureInitialized(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            _state.value = MonetizationState(
                adsRemoved = prefs.getBoolean(KEY_ADS_REMOVED, false),
                purchasedAtIso = prefs.getString(KEY_PURCHASED_AT, null)?.takeIf { it.isNotBlank() }
            )
            initialized = true
        }
    }

    /**
     * Unlocks the permanent ad-free state once the one-time 0,02 € purchase is completed.
     * Persists across restarts using SharedPreferences.
     */
    fun unlockAdFreePermanently(context: Context, nowDate: Date = Date()): MonetizationState {
        ensureInitialized(context)
        val current = _state.value
        if (current.adsRemoved) return current
        val timestamp = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(nowDate)
        val updated = current.copy(
            adsRemoved = true,
            purchasedAtIso = timestamp
        )
        _state.value = updated
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_ADS_REMOVED, true)
            .putString(KEY_PURCHASED_AT, timestamp)
            .apply()
        return updated
    }

    fun shouldShowBanner(state: MonetizationState): Boolean = !state.adsRemoved

    /**
     * Test-only helper to reset the in-memory initialization flag cleanly between Robolectric tests.
     */
    internal fun resetForTesting() {
        synchronized(this) {
            initialized = false
            _state.value = MonetizationState()
        }
    }
}
