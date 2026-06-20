package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import com.example.ui.viewmodel.IdeViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TerminalView(
    viewModel: IdeViewModel,
    modifier: Modifier = Modifier
) {
    val pythonOutput by viewModel.pythonOutput.collectAsState()
    val gitLogs by viewModel.gitLogs.collectAsState()
    val activeFile by viewModel.activeFile.collectAsState()

    var activeTab by remember { mutableStateOf("python") } // "python" or "git"
    var gitCmdText by remember { mutableStateOf("git status") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(VsCodeBg)
            .padding(12.dp)
    ) {
        // Mode Selector: Python Subprocess vs Git Sandboxing
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = { activeTab = "python" },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (activeTab == "python") VsCodeAccent else VsCodeSidebar
                ),
                modifier = Modifier.weight(1f)
            ) {
                Text("Python Interpreter", fontSize = 12.sp)
            }
            Button(
                onClick = { activeTab = "git" },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (activeTab == "git") VsCodeAccent else VsCodeSidebar
                ),
                modifier = Modifier.weight(1f)
            ) {
                Text("Git Repository", fontSize = 12.sp)
            }
        }

        if (activeTab == "python") {
            // Python Logs Console
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Python Offline Console",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Active target: ${activeFile?.fileName ?: "None"}",
                        color = Color.Gray,
                        fontSize = 11.sp
                    )
                }
                
                Row {
                    IconButton(onClick = { viewModel.runActiveScript() }) {
                        Icon(Icons.Default.PlayArrow, contentDescription = "Run", tint = Color.Green)
                    }
                    IconButton(onClick = { viewModel.runActiveScript() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Reload", tint = VsCodeCyan)
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Black Retro Console Shell
            Card(
                colors = CardDefaults.cardColors(containerColor = VsCodeTerminal),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Box(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                    val terminalState = rememberScrollState()
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(terminalState)
                    ) {
                        if (pythonOutput.isEmpty()) {
                            Text(
                                text = "🐍 Python Interpreter shell idle.\n\n💡 Select a '.py' script in the file list and tap the green RUN command, or write script executions logic to observe results.",
                                color = Color.Gray,
                                fontSize = 13.sp,
                                fontFamily = FontFamily.Monospace,
                                lineHeight = 18.sp
                            )
                        } else {
                            pythonOutput.forEach { log ->
                                Text(
                                    text = log,
                                    color = when {
                                        log.startsWith("❌") || log.contains("SyntaxError") || log.contains("Traceback") -> Color(0xFFEF4444)
                                        log.startsWith("⚡") || log.startsWith("⚙️") -> VsCodeCyan
                                        log.startsWith("➡️") -> VsCodeYellow
                                        else -> Color.White
                                    },
                                    fontSize = 13.sp,
                                    fontFamily = FontFamily.Monospace,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // Git Sandboxing Command Interface
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Git Local Graph Sandbox",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Write and test offline git revisions commands securely on device.",
                    color = Color.Gray,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                // Shell input
                OutlinedTextField(
                    value = gitCmdText,
                    onValueChange = { gitCmdText = it },
                    placeholder = { Text("Enter git command...") },
                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                    textStyle = TextStyle(color = Color.White, fontFamily = FontFamily.Monospace, fontSize = 13.sp),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = {
                        if (gitCmdText.isNotEmpty()) {
                            viewModel.runGitCommand(gitCmdText)
                            gitCmdText = ""
                        }
                    }),
                    leadingIcon = { Icon(Icons.Default.PlayArrow, contentDescription = "Cmd", tint = Color.Gray) },
                    trailingIcon = {
                        IconButton(onClick = {
                            if (gitCmdText.isNotEmpty()) {
                                viewModel.runGitCommand(gitCmdText)
                                gitCmdText = ""
                            }
                        }) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "Submit", tint = VsCodeCyan)
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = VsCodeSidebar,
                        unfocusedContainerColor = VsCodeSidebar,
                        focusedBorderColor = VsCodeAccentBorder,
                        unfocusedBorderColor = Color.DarkGray
                    )
                )

                // Git shell print log card
                Card(
                    colors = CardDefaults.cardColors(containerColor = VsCodeTerminal),
                    modifier = Modifier.fillMaxWidth().weight(1f)
                ) {
                    Box(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                        val gitScrollState = rememberScrollState()
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(gitScrollState)
                        ) {
                            gitLogs.forEach { log ->
                                Text(
                                    text = log,
                                    color = when {
                                        log.startsWith("➜") -> VsCodeCyan
                                        log.startsWith("*") -> VsCodeYellow
                                        log.contains("commit") || log.contains("branch") -> Color(0xFF10B981)
                                        else -> Color.LightGray
                                    },
                                    fontSize = 13.sp,
                                    fontFamily = FontFamily.Monospace,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
