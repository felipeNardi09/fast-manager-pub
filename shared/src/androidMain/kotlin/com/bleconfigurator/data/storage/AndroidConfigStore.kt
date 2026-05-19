package com.bleconfigurator.data.storage

import android.content.Context

class AndroidConfigStore(context: Context) : ConfigStore {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun loadString(key: String): String? = prefs.getString(key, null)

    override fun saveString(key: String, value: String) {
        prefs.edit().putString(key, value).apply()
    }

    private companion object {
        const val PREFS_NAME = "fast_manager_config_store"
    }
}
