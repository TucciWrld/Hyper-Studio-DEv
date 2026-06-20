package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import com.example.ui.viewmodel.IdeViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BuildManagerView(
    viewModel: IdeViewModel,
    modifier: Modifier = Modifier
) {
    val currentProject by viewModel.currentProject.collectAsState()
    val isBuilding by viewModel.isBuildingApk.collectAsState()
    val buildLogs by viewModel.apkBuildLogs.collectAsState()

    var buildType by remember { mutableStateOf("Debug") } // "Debug" or "Release"
    var showSuccessActions by remember { mutableStateOf(false) }

    // local project state edits (to preview in compile action)
    var appId by remember { mutableStateOf("") }
    var verName by remember { mutableStateOf("") }
    var keyAlias by remember { mutableStateOf("") }

    LaunchedEffect(currentProject) {
        currentProject?.let {
            appId = it.applicationId
            verName = it.versionName
            keyAlias = it.keystoreAlias
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(VsCodeBg)
            .padding(12.dp)
            .verticalScroll(rememberScrollState())
    ) {
        // Build Title Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Build,
                contentDescription = "Build compiler icon",
                tint = VsCodeCyan,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = "Android APK Builder Terminal",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Configure package namespaces, sign keystores, and compile direct SDK binaries offline.",
                    color = Color.Gray,
                    fontSize = 11.sp
                )
            }
        }

        if (currentProject != null) {
            // Build Settings Box
            Card(
                colors = CardDefaults.cardColors(containerColor = VsCodeSidebar),
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "SDK Gradle Configuration",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    // Application ID
                    OutlinedTextField(
                        value = appId,
                        onValueChange = { appId = it },
                        label = { Text("applicationId Namespace") },
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        textStyle = TextStyle(color = Color.White, fontFamily = FontFamily.Monospace, fontSize = 12.sp),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedBorderColor = Color.DarkGray
                        )
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Version Name
                        OutlinedTextField(
                            value = verName,
                            onValueChange = { verName = it },
                            label = { Text("versionName") },
                            modifier = Modifier.weight(1f).padding(bottom = 8.dp),
                            textStyle = TextStyle(color = Color.White, fontFamily = FontFamily.Monospace, fontSize = 12.sp),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedBorderColor = Color.DarkGray
                            )
                        )

                        // Keystore alias
                        OutlinedTextField(
                            value = keyAlias,
                            onValueChange = { keyAlias = it },
                            label = { Text("Keystore Key Alias") },
                            modifier = Modifier.weight(1.5f).padding(bottom = 8.dp),
                            textStyle = TextStyle(color = Color.White, fontFamily = FontFamily.Monospace, fontSize = 12.sp),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedBorderColor = Color.DarkGray
                            )
                        )
                    }

                    // Build types toggle Debug / Release
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Android Build Variant:", color = Color.LightGray, fontSize = 12.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = buildType == "Debug",
                                onClick = { buildType = "Debug" },
                                label = { Text("debugConfig") }
                            )
                            FilterChip(
                                selected = buildType == "Release",
                                onClick = { buildType = "Release" },
                                label = { Text("releaseApk") }
                            )
                        }
                    }
                }
            }

            // COMPILE BUTTON
            Button(
                onClick = {
                    showSuccessActions = false
                    viewModel.compileAndGenerateApk()
                },
                enabled = !isBuilding,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
            ) {
                if (isBuilding) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Compiling SDK source resources...", fontSize = 13.sp)
                } else {
                    Text("COMPILE & GENERATE ${buildType.uppercase()} APK", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Gradle logger terminal
            Card(
                colors = CardDefaults.cardColors(containerColor = VsCodeTerminal),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 180.dp, max = 320.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                    val logScrollState = rememberScrollState()
                    
                    // Auto scroll to bottom
                    LaunchedEffect(buildLogs.size) {
                        if (buildLogs.isNotEmpty()) {
                            logScrollState.animateScrollTo(logScrollState.maxValue)
                            if (buildLogs.last().contains("successfully")) {
                                showSuccessActions = true
                            }
                        }
                    }

                    Column(modifier = Modifier.fillMaxSize().verticalScroll(logScrollState)) {
                        buildLogs.forEach { log ->
                            Text(
                                text = log,
                                color = when {
                                    log.contains("VERIFIED") || log.contains("successfully") -> Color(0xFF10B981)
                                    log.contains("🔨") || log.contains("📦") -> VsCodeCyan
                                    log.contains("🚀") -> Color.White
                                    else -> Color.LightGray
                                },
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            }

            // Success Action sheets
            AnimatedVisibility(visible = showSuccessActions) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = VsCodeSidebar),
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CheckCircle, contentDescription = "Verified", tint = Color(0xFF10B981))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "Binary package successfully sealed!",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Output generated and signed securely on internal sandbox device nodes:\n• bin/outputs/apk/${buildType.lowercase()}/${currentProject!!.name.lowercase().replace(" ", "")}-aligned.apk",
                            color = Color.LightGray,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { /* simulating direct install block */ },
                                colors = ButtonDefaults.buttonColors(containerColor = VsCodeAccent),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = "Install")
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Install APK", fontSize = 11.sp)
                            }
                            OutlinedButton(
                                onClick = { /* simulated extraction */ },
                                modifier = Modifier.weight(1.2f),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = "ZIP")
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Download ZIP", fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        } else {
            Text("Create or select a workspace project first.", color = Color.Gray)
        }
    }
}
