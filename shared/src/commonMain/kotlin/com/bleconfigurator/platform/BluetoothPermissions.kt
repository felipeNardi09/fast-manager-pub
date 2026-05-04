package com.bleconfigurator.platform

import androidx.compose.runtime.Composable

@Composable
expect fun rememberBluetoothPermissionsLauncher(
    onResult: (allGranted: Boolean) -> Unit
): () -> Unit
