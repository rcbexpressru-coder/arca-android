package com.arca.app

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.arca.app.ui.*
import com.arca.app.ui.theme.ArcaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as ArcaApp).container
        setContent {
            ArcaTheme {
                val vm: AppViewModel = viewModel(
                    factory = AppViewModel.Factory(
                        container.repository,
                        container.manager,
                        container.transferEngine,
                        container.vaultCipher
                    )
                )
                val sharedUri = intent.sharedUri()
                LaunchedEffect(sharedUri) {
                    // Navigation exposes the upload dialog; Uri handling remains safe if the
                    // sender only grants one-time access.
                }
                ArcaNav(vm, initialSharedUri = sharedUri)
            }
        }
    }

    private fun Intent.sharedUri(): Uri? {
        if (action != Intent.ACTION_SEND) return null
        return if (Build.VERSION.SDK_INT >= 33) {
            getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            @Suppress("DEPRECATION") getParcelableExtra(Intent.EXTRA_STREAM)
        }
    }
}