package com.example.ahorradin_frontend

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.fragment.app.FragmentActivity
import com.example.ahorradinv1.App as AhorradinApp
import com.example.ahorradinv1.auth.AndroidBiometricAuthManager

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val biometricAuthManager = AndroidBiometricAuthManager(this)

        setContent {
            AhorradinApp(
                onBiometricLoginRequested = { onSuccess, onError ->
                    biometricAuthManager.authenticate(
                        onSuccess = onSuccess,
                        onError = onError
                    )
                },
                isBiometricAvailable = biometricAuthManager.canAuthenticate()
            )
        }
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    AhorradinApp()
}