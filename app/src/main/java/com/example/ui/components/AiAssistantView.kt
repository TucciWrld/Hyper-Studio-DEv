package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
fun AiAssistantView(
    viewModel: IdeViewModel,
    modifier: Modifier = Modifier
) {
    val chatMessages by viewModel.chatMessages.collectAsState()
    val isAiLoading by viewModel.isAiLoading.collectAsState()
    val activeFile by viewModel.activeFile.collectAsState()

    var userPrompt by remember { mutableStateOf("") }
    val chatScroll = rememberScrollState()

    LaunchedEffect(chatMessages.size) {
        if (chatMessages.isNotEmpty()) {
            chatScroll.animateScrollTo(chatScroll.maxValue)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(VsCodeBg)
            .padding(12.dp)
    ) {
        // AI Title Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Star,
                contentDescription = "Studio AI icon",
                tint = VsCodeYellow,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = "Studio Gemini AI Wizard",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "AI-powered compilation error analysis & custom codebase optimization models.",
                    color = Color.Gray,
                    fontSize = 11.sp
                )
            }
        }

        // Active File context notice chip
        AnimatedVisibility(visible = activeFile != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(VsCodeSidebar)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Info, contentDescription = "Active context", tint = Color(0xFF10B981), modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Active file context: ${activeFile?.fileName}",
                    color = Color.LightGray,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }

        // Quick helper actions
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AssistChip(
                onClick = { viewModel.optimizeActiveFileCode() },
                enabled = activeFile != null && !isAiLoading,
                label = { Text("Optimize Code", fontSize = 11.sp) },
                leadingIcon = { Icon(Icons.Default.Star, contentDescription = "Optimize", modifier = Modifier.size(14.dp)) }
            )
            AssistChip(
                onClick = { viewModel.explainActiveFileErrors() },
                enabled = activeFile != null && !isAiLoading,
                label = { Text("Explain Errors", fontSize = 11.sp) },
                leadingIcon = { Icon(Icons.Default.Warning, contentDescription = "Errors", modifier = Modifier.size(14.dp)) }
            )
        }

        // Chat Bubble Scroll Area
        Card(
            colors = CardDefaults.cardColors(containerColor = VsCodeTerminal),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(bottom = 10.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(chatScroll)
                ) {
                    chatMessages.forEach { (sender, text) ->
                        val isUser = sender == "user"
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
                        ) {
                            Text(
                                text = if (isUser) "YOU" else "STUDIO AI WIZARD",
                                color = if (isUser) VsCodeCyan else VsCodeYellow,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(bottom = 2.dp)
                            )
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isUser) VsCodeSelected else VsCodeSidebar
                                ),
                                shape = RoundedCornerShape(
                                    topStart = 10.dp,
                                    topEnd = 10.dp,
                                    bottomStart = if (isUser) 10.dp else 0.dp,
                                    bottomEnd = if (isUser) 0.dp else 10.dp
                                ),
                                modifier = Modifier.widthIn(max = 280.dp)
                            ) {
                                Text(
                                    text = text,
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontFamily = if (isUser) FontFamily.Default else FontFamily.Monospace,
                                    lineHeight = 18.sp,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }

                    if (isAiLoading) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 1.5.dp, color = VsCodeYellow)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Studio AI is compiling suggestions...", color = Color.Gray, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }
        }

        // User Input row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = userPrompt,
                onValueChange = { userPrompt = it },
                placeholder = { Text("Ask Gemini Assistant anything...") },
                modifier = Modifier.weight(1f).padding(end = 8.dp),
                textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
                singleLine = true,
                trailingIcon = {
                    if (userPrompt.isNotEmpty() && !isAiLoading) {
                        IconButton(onClick = {
                            viewModel.sendMessageToAssistant(userPrompt)
                            userPrompt = ""
                        }) {
                            Icon(Icons.Default.Send, contentDescription = "Send", tint = VsCodeCyan)
                        }
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedBorderColor = Color.DarkGray,
                    focusedContainerColor = VsCodeSidebar,
                    unfocusedContainerColor = VsCodeSidebar
                )
            )
        }
    }
}
