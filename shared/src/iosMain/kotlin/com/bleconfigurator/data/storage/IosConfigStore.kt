package com.bleconfigurator.data.storage

import platform.Foundation.NSUserDefaults

class IosConfigStore : ConfigStore {

    private val defaults = NSUserDefaults.standardUserDefaults

    override fun loadString(key: String): String? = defaults.stringForKey(key)

    override fun saveString(key: String, value: String) {
        defaults.setObject(value, forKey = key)
    }
}
