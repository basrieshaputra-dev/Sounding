package com.example.data.local

import android.content.Context
import android.util.Log
import com.example.data.model.OilMovementReportState
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

/**
 * Persists daily Preblend Terima Oil & Return Oil entries offline via SharedPreferences + Moshi.
 */
class OilMovementPreferences(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()
    private val adapter = moshi.adapter(OilMovementReportState::class.java)

    fun loadState(): OilMovementReportState {
        val raw = prefs.getString(KEY_OIL_MOVEMENT_JSON, null) ?: return OilMovementReportState()
        return try {
            adapter.fromJson(raw) ?: OilMovementReportState()
        } catch (e: Exception) {
            Log.w(TAG, "Failed parsing oil movement state; returning default", e)
            OilMovementReportState()
        }
    }

    fun saveState(state: OilMovementReportState) {
        try {
            val json = adapter.toJson(state)
            prefs.edit().putString(KEY_OIL_MOVEMENT_JSON, json).apply()
        } catch (e: Exception) {
            Log.w(TAG, "Failed saving oil movement state", e)
        }
    }

    fun clearState() {
        prefs.edit().remove(KEY_OIL_MOVEMENT_JSON).apply()
    }

    companion object {
        private const val TAG = "OilMovementPreferences"
        private const val PREFS_NAME = "preblend_oil_movement_prefs"
        private const val KEY_OIL_MOVEMENT_JSON = "oil_movement_report_state_json"
    }
}
