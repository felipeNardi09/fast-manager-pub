package com.bleconfigurator.data.storage

interface ConfigStore {
    fun loadString(key: String): String?
    fun saveString(key: String, value: String)
}
