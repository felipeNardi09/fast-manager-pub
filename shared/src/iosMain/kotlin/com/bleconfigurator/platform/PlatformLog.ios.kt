package com.bleconfigurator.platform

import platform.Foundation.NSLog

actual fun platformLogInfo(tag: String, message: String) {
    NSLog("[%@] %@", tag, message)
}
