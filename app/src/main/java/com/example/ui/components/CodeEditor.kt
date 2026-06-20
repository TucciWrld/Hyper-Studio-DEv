package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.database.FileEntity
import com.example.ui.theme.*
import com.example.ui.viewmodel.IdeViewModel
import com.example.util.Highlighter

class SyntaxHighlightingTransformation(private val fileName: String) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val highlighted = Highlighter.getHighlightedCode(text.text, fileName)
        return TransformedText(highlighted, OffsetMapping.Identity)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CodeEditor(
    viewModel: IdeViewModel,
    modifier: Modifier = Modifier
) {
    val activeFile by viewModel.activeFile.collectAsState()
    val openTabs by viewModel.openTabs.collectAsState()
    val fontSize by viewModel.fontSize.collectAsState()

    var showFindReplace by remember { mutableStateOf(false) }
    var findText by remember { mutableStateOf("") }
    var replaceText by remember { mutableStateOf("") }
    var showSnippets by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize().background(VsCodeBg)) {
        // 1. Editor Tabs Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(VsCodeSidebar)
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically
        ) {
            openTabs.forEach { tab ->
                val isActive = tab.id == activeFile?.id
                Row(
                    modifier = Modifier
                        .background(if (isActive) VsCodeTabActive else VsCodeTabInactive)
                        .clickable { viewModel.switchActiveFile(tab.id) }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val fileIcon = when {
                        tab.fileName.endsWith(".py") -> "🐍"
                        tab.fileName.endsWith(".html") -> "🌐"
                        tab.fileName.endsWith(".css") -> "🎨"
                        tab.fileName.endsWith(".ts") || tab.fileName.endsWith(".tsx") -> " TS"
                        else -> "📄"
                    }
                    Text(
                        text = "$fileIcon ${tab.fileName}",
                        color = if (isActive) Color.White else Color.Gray,
                        fontSize = 13.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close tab",
                        tint = if (isActive) Color.LightGray else Color.Gray,
                        modifier = Modifier
                            .size(14.dp)
                            .clickable { viewModel.closeActiveTab(tab.id) }
                    )
                }
                Box(modifier = Modifier.fillMaxHeight().width(1.dp).background(Color(0xFF1E1E1E)))
            }
        }

        // 2. Toolbar controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(VsCodeTabActive)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { viewModel.undoChange() }) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Undo", tint = Color.White)
                }
                IconButton(onClick = { viewModel.redoChange() }) {
                    Icon(Icons.Default.ArrowForward, contentDescription = "Redo", tint = Color.White)
                }
                IconButton(onClick = { showFindReplace = !showFindReplace }) {
                    Icon(Icons.Default.Search, contentDescription = "Find and Replace", tint = Color.White)
                }
                IconButton(onClick = { showSnippets = !showSnippets }) {
                    Icon(Icons.Default.Edit, contentDescription = "Snippets", tint = Color.White)
                }
            }

            // Font controllers
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("SIZE:", color = Color.Gray, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "${fontSize.toInt()}px",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier
                        .clickable {
                            val nextSize = if (fontSize < 22f) fontSize + 2f else 12f
                            viewModel.fontSize.value = nextSize
                        }
                        .background(Color(0xFF333333), MaterialTheme.shapes.small)
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                )
            }
        }

        // 3. Find/Replace expander
        if (showFindReplace) {
            Card(
                colors = CardDefaults.cardColors(containerColor = VsCodeSidebar),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = findText,
                            onValueChange = { findText = it },
                            placeholder = { Text("Find string...") },
                            modifier = Modifier.weight(1f),
                            textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedBorderColor = Color.DarkGray
                            )
                        )
                        OutlinedTextField(
                            value = replaceText,
                            onValueChange = { replaceText = it },
                            placeholder = { Text("Replace with...") },
                            modifier = Modifier.weight(1f),
                            textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedBorderColor = Color.DarkGray
                            )
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Button(
                            onClick = {
                                if (findText.isNotEmpty() && activeFile != null) {
                                    val newContent = activeFile!!.content.replace(findText, replaceText)
                                    viewModel.updateActiveFileContent(newContent)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = VsCodeAccent)
                        ) {
                            Text("Replace All", fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // Snippets List drawer
        if (showSnippets) {
            Card(
                colors = CardDefaults.cardColors(containerColor = VsCodeSidebar),
                modifier = Modifier.fillMaxWidth().padding(8.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Select Quick Code Snippet To Inject:", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val snippetList = listOf(
                            "Python Mandelbrot" to """# Advanced Mandelbrot algorithm demo
def mandelbrot(c, max_iter):
    z = 0
    for i in range(max_iter):
        if abs(z) > 2:
            return i
        z = z*z + c
    return max_iter

print("Generating complex mandelbrot offline graph grid:")
for y in range(-10, 10):
    line = ""
    for x in range(-20, 20):
        c = complex(x / 10.0, y / 10.0)
        m = mandelbrot(c, 10)
        line += "*" if m < 10 else " "
    print(line)
""",
                            "HTML Canvas Drawing" to """<!-- HTML5 Canvas graphics playground -->
<canvas id="canvas" width="300" height="150" style="background:#000;"></canvas>
<script>
  const ctx = document.getElementById('canvas').getContext('2d');
  ctx.fillStyle = '#38bdf8';
  ctx.beginPath();
  ctx.arc(150, 75, 40, 0, Math.PI * 2);
  ctx.fill();
</script>
""",
                            "React Event Handler" to """// React Hooks event mapping template
import React, { useState } from 'react';

export default function Example() {
  const [val, setVal] = useState('Type script...');
  return (
    <div style={{color: '#fff', padding: '10px'}}>
      <input value={val} onChange={e => setVal(e.target.value)} />
      <p>Typed: {val}</p>
    </div>
  );
}
"""
                        )
                        snippetList.forEach { (name, code) ->
                            SuggestionChip(
                                onClick = {
                                    if (activeFile != null) {
                                        viewModel.updateActiveFileContent(activeFile!!.content + "\n" + code)
                                        showSnippets = false
                                    }
                                },
                                label = { Text(name, color = Color.White, fontSize = 11.sp) }
                            )
                        }
                    }
                }
            }
        }

        // 4. Actual Code Editor Screen Body
        if (activeFile != null) {
            val code = activeFile!!.content
            val lines = code.lines()

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                // Line Number Column
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .background(Color(0xFF1A1A1A))
                        .padding(horizontal = 6.dp, vertical = 12.dp)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.End
                ) {
                    lines.forEachIndexed { index, _ ->
                        Text(
                            text = "${index + 1}",
                            color = Color.DarkGray,
                            fontFamily = FontFamily.Monospace,
                            fontSize = fontSize.sp,
                            style = TextStyle(lineHeight = (fontSize * 1.3).sp)
                        )
                    }
                }

                Box(
                    modifier = Modifier.fillMaxHeight().width(1.dp).background(Color.DarkGray)
                )

                // Editable text box
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp)
                        .verticalScroll(rememberScrollState())
                        .horizontalScroll(rememberScrollState())
                ) {
                    BasicTextField(
                        value = code,
                        onValueChange = { viewModel.updateActiveFileContent(it) },
                        textStyle = TextStyle(
                            color = Color.Transparent, // hidden so we see highlighted layer
                            fontFamily = FontFamily.Monospace,
                            fontSize = fontSize.sp,
                            lineHeight = (fontSize * 1.3).sp
                        ),
                        cursorBrush = SolidColor(Color.White),
                        visualTransformation = SyntaxHighlightingTransformation(activeFile!!.fileName),
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        } else {
            // Empty State
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Build,
                        contentDescription = "Empty file icon",
                        tint = Color.DarkGray,
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("No Tabs Open", color = Color.Gray, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Click on a file in the project explorer sidebar to start coding.",
                        color = Color.Gray,
                        fontSize = 13.sp,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        }
    }
}
