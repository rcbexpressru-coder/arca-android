package com.arca.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.viewmodel.compose.viewModel
import com.arca.app.ui.AppViewModel
import com.arca.app.ui.ArcaNav
import com.arca.app.ui.theme.ArcaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as ArcaApp).container
        setContent {
            ArcaTheme {
                val vm: AppViewModel = viewModel(
                    factory = AppViewModel.Factory(container.repository, container.manager)
                )
                ArcaNav(vm)
            }
        }
    }
}
