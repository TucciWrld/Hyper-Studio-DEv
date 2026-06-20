package com.example.ui.components

import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.theme.*
import com.example.ui.viewmodel.IdeViewModel

class ConsoleLogBridge(private val onLogReceived: (String) -> Unit) {
    @JavascriptInterface
    fun log(msg: String) {
        onLogReceived(msg)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WebPreview(
    viewModel: IdeViewModel,
    modifier: Modifier = Modifier
) {
    val projectFiles by viewModel.projectFiles.collectAsState()
    val consoleLogs by viewModel.webConsoleLogs.collectAsState()

    var htmlContent by remember { mutableStateOf("") }
    var cssContent by remember { mutableStateOf("") }
    var jsContent by remember { mutableStateOf("") }

    var webViewInstance by remember { mutableStateOf<WebView?>(null) }

    // Aggregate file contents
    LaunchedEffect(projectFiles) {
        val htmlFile = projectFiles.find { it.fileName.endsWith(".html") }
        val cssFile = projectFiles.find { it.fileName.endsWith(".css") }
        val jsFile = projectFiles.find { it.fileName.endsWith(".js") || it.fileName.endsWith(".ts") || it.fileName.endsWith(".tsx") }
        
        htmlContent = htmlFile?.content ?: "<h3>Open or create an index.html file inside the workspace explorer to start!</h3>"
        cssContent = cssFile?.content ?: ""
        jsContent = jsFile?.content ?: ""
    }

    // Assemble unified web document
    val unifiedHtml = remember(htmlContent, cssContent, jsContent) {
        var base = htmlContent
        
        // Inline CSS
        if (base.contains("style.css")) {
            base = base.replace(Regex("<link[^>]*href=[\\\"']style.css[\\\"'][^>]*>"), "<style>$cssContent</style>")
        } else {
            base = base.replace("</head>", "<style>$cssContent</style></head>")
        }

        // Setup Bridge capturing console logs
        val jsBridgeScript = """
            <script>
                (function() {
                    const originalLog = console.log;
                    console.log = function(...args) {
                        originalLog.apply(console, args);
                        if (window.ConsoleBridge) {
                            window.ConsoleBridge.log(args.join(' '));
                        }
                    };
                })();
            </script>
        """

        // Inline Javascript
        val injectJs = """
            <script>
                $jsContent
            </script>
        """

        if (base.contains("app.js")) {
            base = base.replace(Regex("<script[^>]*src=[\\\"']app.js[\\\"'][^>]*>\\s*</script>"), injectJs)
            base = base.replace(Regex("<script[^>]*src=[\\\"']app.js[\\\"'][^>]*></script>"), injectJs)
        } else {
            base = base.replace("</body>", "$injectJs</body>")
        }

        // Insert JS bridge script at head
        base = base.replace("<head>", "<head>$jsBridgeScript")
        base
    }

    // WebView and Consol Logging Shell layout
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(VsCodeBg)
            .padding(12.dp)
    ) {
        // Browser controls Header
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = "Web Browser icon",
                    tint = VsCodeCyan,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text("HTML5 Live Preview", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text("Auto renders HTML codes with CSS/JS sandbox scripts offline.", color = Color.Gray, fontSize = 10.sp)
                }
            }

            IconButton(onClick = {
                webViewInstance?.reload()
            }) {
                Icon(Icons.Default.Refresh, contentDescription = "Refresh page", tint = VsCodeCyan)
            }
        }

        // Real Interactive Browser Container Card
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1.3f)
        ) {
            AndroidView(
                factory = { context ->
                    WebView(context).apply {
                        settings.javaScriptEnabled = true
                        webViewClient = WebViewClient()
                        webChromeClient = WebChromeClient()
                        
                        addJavascriptInterface(ConsoleLogBridge { log ->
                            viewModel.addWebConsoleLog(log)
                        }, "ConsoleBridge")

                        webViewInstance = this
                        loadDataWithBaseURL("https://local.hyperstudio.engine", unifiedHtml, "text/html", "UTF-8", null)
                    }
                },
                update = { webView ->
                    webView.loadDataWithBaseURL("https://local.hyperstudio.engine", unifiedHtml, "text/html", "UTF-8", null)
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Live Capturing JS Terminal
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("BROWSER DEV CONSOLE LOGS:", color = Color.Gray, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text(
                "Clear Logs",
                color = VsCodeCyan,
                fontSize = 11.sp,
                modifier = Modifier.clickable { viewModel.clearWebConsoleLogs() }
            )
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = VsCodeTerminal),
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.7f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp)
            ) {
                val scrollState = rememberScrollState()
                
                // AutoScroll JS Console to newest
                LaunchedEffect(consoleLogs.size) {
                    if (consoleLogs.isNotEmpty()) {
                        scrollState.animateScrollTo(scrollState.maxValue)
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                ) {
                    if (consoleLogs.isEmpty()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Info, contentDescription = "Console", tint = Color.DarkGray, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Developer console logs empty. Trigger JS actions to capture streams.",
                                color = Color.Gray,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    } else {
                        consoleLogs.forEach { log ->
                            Text(
                                text = "🌐 $log",
                                color = Color(0xFF6A9955),
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
