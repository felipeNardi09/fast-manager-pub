package com.bleconfigurator.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState

@Composable
actual fun rememberBluetoothPermissionsLauncher(
    onResult: (allGranted: Boolean) -> Unit
): () -> Unit {
    val callback = rememberUpdatedState(onResult)
    return remember { { callback.value(true) } }
}
