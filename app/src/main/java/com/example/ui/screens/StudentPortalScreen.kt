package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.AtuCatalog
import com.example.data.PortalShortcut
import com.example.ui.AtuUiState
import com.example.ui.components.AtuFilterPill
import com.example.ui.components.AtuTopBar
import com.example.ui.theme.AtuTheme

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun StudentPortalScreen(
    uiState: AtuUiState,
    onSelectPortal: (PortalShortcut) -> Unit,
    onCopyFeedback: (String) -> Unit,
    onBack: () -> Unit
) {
    val colors = AtuTheme.colors
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var progress by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var hasError by remember { mutableStateOf(false) }
    var currentLoadedUrl by remember { mutableStateOf(uiState.activePortalUrl) }

    val openInExternalBrowser: (String) -> Unit = { urlToOpen ->
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(urlToOpen))
        val ok = runCatching { context.startActivity(intent) }.isSuccess
        if (ok) {
            onCopyFeedback("Opening in browser…")
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.backgroundBrush)
    ) {
        AtuTopBar(
            title = "ATU Student Portal",
            onBack = onBack,
            trailingAction = {
                IconButton(
                    onClick = { openInExternalBrowser(currentLoadedUrl) },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = "Open in external browser",
                        tint = colors.goldAccent
                    )
                }
            }
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(AtuCatalog.portalShortcuts, key = { it.id }) { shortcut ->
                AtuFilterPill(
                    label = shortcut.title,
                    selected = uiState.activePortalUrl == shortcut.url,
                    onClick = {
                        hasError = false
                        onSelectPortal(shortcut)
                        webViewRef?.loadUrl(shortcut.url)
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CredentialCopyChip(
                label = "ID: ${uiState.session.studentId.ifBlank { "—" }}",
                modifier = Modifier.weight(1f),
                onClick = {
                    if (uiState.session.studentId.isNotBlank()) {
                        clipboard.setText(AnnotatedString(uiState.session.studentId))
                        onCopyFeedback("Copied Student ID")
                    }
                }
            )
            CredentialCopyChip(
                label = uiState.session.email.ifBlank { "Email" },
                modifier = Modifier.weight(1.3f),
                onClick = {
                    if (uiState.session.email.isNotBlank()) {
                        clipboard.setText(AnnotatedString(uiState.session.email))
                        onCopyFeedback("Copied ATU Email")
                    }
                }
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Surface(
            color = colors.input,
            border = BorderStroke(1.dp, colors.border),
            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { webViewRef?.takeIf { it.canGoBack() }?.goBack() },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Portal back",
                            tint = colors.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = { webViewRef?.takeIf { it.canGoForward() }?.goForward() },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Portal forward",
                            tint = colors.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = colors.success,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = currentLoadedUrl.removePrefix("https://"),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            hasError = false
                            webViewRef?.reload()
                        },
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("portal_reload_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Reload portal",
                            tint = colors.gold,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                if (isLoading && progress in 1..99) {
                    LinearProgressIndicator(
                        progress = { progress / 100f },
                        color = colors.gold,
                        trackColor = colors.card,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp)
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Color.White)
        ) {
            AndroidView(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("student_portal_webview"),
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.useWideViewPort = true
                        settings.loadWithOverviewMode = true
                        settings.builtInZoomControls = true
                        settings.displayZoomControls = false

                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): Boolean {
                                val targetUrl = request?.url?.toString().orEmpty()
                                val host = request?.url?.host.orEmpty().lowercase()
                                val isAtuInternal = host.endsWith("atu.edu.gh")
                                return if (targetUrl.isNotBlank() && !isAtuInternal) {
                                    openInExternalBrowser(targetUrl)
                                    true
                                } else {
                                    false
                                }
                            }

                            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                isLoading = true
                                hasError = false
                                if (url != null) currentLoadedUrl = url
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                isLoading = false
                                if (url != null) currentLoadedUrl = url
                            }

                            override fun onReceivedError(
                                view: WebView?,
                                request: WebResourceRequest?,
                                error: WebResourceError?
                            ) {
                                if (request?.isForMainFrame == true) {
                                    isLoading = false
                                    hasError = true
                                    openInExternalBrowser(currentLoadedUrl)
                                }
                            }
                        }

                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                progress = newProgress
                            }
                        }

                        loadUrl(uiState.activePortalUrl)
                        webViewRef = this
                    }
                },
                update = { view ->
                    webViewRef = view
                }
            )

            if (hasError) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.backgroundBrush)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Language,
                            contentDescription = null,
                            tint = colors.gold,
                            modifier = Modifier.size(56.dp)
                        )
                        Text(
                            text = "Continue ${uiState.activePortalTitle} in Browser",
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "This portal page opens best in your device browser. Tap Open Browser below or reload inside the app.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { openInExternalBrowser(uiState.activePortalUrl) },
                                colors = ButtonDefaults.buttonColors(containerColor = colors.blue, contentColor = Color.White)
                            ) {
                                Text("Open Browser")
                            }
                            Button(
                                onClick = {
                                    hasError = false
                                    webViewRef?.loadUrl(uiState.activePortalUrl)
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.goldContainer,
                                    contentColor = colors.goldAccent
                                )
                            ) {
                                Text("Reload Page")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CredentialCopyChip(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = AtuTheme.colors
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = colors.card,
        border = BorderStroke(1.dp, colors.border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = Icons.Filled.ContentCopy,
                contentDescription = "Copy $label",
                tint = colors.gold,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}
