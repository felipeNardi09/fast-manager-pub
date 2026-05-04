package com.bleconfigurator.platform

import android.util.Log

actual fun platformLogInfo(tag: String, message: String) {
    Log.i(tag, message)
}
