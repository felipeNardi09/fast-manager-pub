package com.bleconfigurator.platform

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState

@Composable
actual fun rememberBluetoothPermissionsLauncher(
    onResult: (allGranted: Boolean) -> Unit
): () -> Unit {
    val callback = rememberUpdatedState(onResult)
    val permissions = remember {
        val base = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            listOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_CONNECT
            )
        } else {
            listOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }
        val withNotifications = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            base + Manifest.permission.POST_NOTIFICATIONS
        } else {
            base
        }
        withNotifications.toTypedArray()
    }
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val bluetoothGranted = results
            .filterKeys { it != Manifest.permission.POST_NOTIFICATIONS }
            .values
            .all { it }
        callback.value(bluetoothGranted)
    }
    return remember(launcher, permissions) {
        { launcher.launch(permissions) }
    }
}
