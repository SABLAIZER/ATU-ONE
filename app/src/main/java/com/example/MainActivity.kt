package com.example

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.notifications.AtuNotificationService
import com.example.ui.AtuViewModel
import com.example.ui.screens.AtuOneApp
import com.example.ui.theme.AtuOneTheme

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        val initialTargetRoute = extractNotificationRoute(intent)
        val initialOpenStaffPortal = isStaffPortalDeepLink(intent)
        setContent {
            val atuViewModel: AtuViewModel = viewModel()
            val uiState by atuViewModel.uiState.collectAsStateWithLifecycle()
            val isDarkTheme = uiState.session.isDarkTheme

            LaunchedEffect(initialOpenStaffPortal) {
                if (initialOpenStaffPortal) {
                    atuViewModel.openLecturerSignIn()
                }
            }

            LaunchedEffect(initialTargetRoute) {
                if (!initialTargetRoute.isNullOrBlank()) {
                    atuViewModel.handleNotificationRoute(initialTargetRoute)
                }
            }

            LaunchedEffect(isDarkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDarkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (isDarkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                )
            }

            AtuOneTheme(darkTheme = isDarkTheme) {
                AtuOneApp(viewModel = atuViewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val vm = ViewModelProvider(this)[AtuViewModel::class.java]
        if (isStaffPortalDeepLink(intent)) {
            vm.openLecturerSignIn()
            return
        }
        val route = extractNotificationRoute(intent)
        if (!route.isNullOrBlank()) {
            vm.handleNotificationRoute(route)
        }
    }

    private fun isStaffPortalDeepLink(intent: Intent?): Boolean {
        val data = intent?.data ?: return false
        return AtuViewModel.isStaffPortalDeepLink(data.scheme, data.host)
    }

    private fun extractNotificationRoute(intent: Intent?): String? {
        if (intent == null) return null
        val raw = intent.getStringExtra(AtuNotificationService.EXTRA_TARGET_ROUTE)
            ?.takeIf { it.isNotBlank() }
            ?: intent.getStringExtra(AtuNotificationService.EXTRA_FCM_ROUTE)
                ?.takeIf { it.isNotBlank() }
            ?: return null
        return AtuNotificationService.resolveAllowedRoute(raw)
    }
}
