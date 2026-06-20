package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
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
import com.example.data.database.FileEntity
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.IdeViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: IdeViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Scaffold(
                    modifier = Modifier.fillMaxSize()
                ) { innerPadding ->
                    MainIdeApp(
                        viewModel = viewModel,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainIdeApp(
    viewModel: IdeViewModel,
    modifier: Modifier = Modifier
) {
    val currentProject by viewModel.currentProject.collectAsState()
    val projects by viewModel.projects.collectAsState()
    val activePanel by viewModel.activePanel.collectAsState()

    var showProjectMenu by remember { mutableStateOf(false) }
    var showCreateProjDialog by remember { mutableStateOf(false) }
    var newProjName by remember { mutableStateOf("") }
    var newProjType by remember { mutableStateOf("python") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(VsCodeBg)
    ) {
        // 1. Top IDE Master App Bar
        TopAppBar(
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { showProjectMenu = !showProjectMenu }
                ) {
                    Icon(
                        imageVector = Icons.Default.Build,
                        contentDescription = "Project folder",
                        tint = VsCodeCyan,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        Text(
                            text = currentProject?.name ?: "Loading Project...",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "VARIANT: ${currentProject?.type?.uppercase() ?: ""} ▾",
                                color = Color.Gray,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            },
            actions = {
                // Add project button
                IconButton(onClick = { showCreateProjDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = "New Project", tint = Color.White)
                }
                // Option menu dropdown
                IconButton(onClick = { showProjectMenu = !showProjectMenu }) {
                    Icon(Icons.Default.MoreVert, contentDescription = "Settings", tint = Color.White)
                }

                // Dropdown layout
                DropdownMenu(
                    expanded = showProjectMenu,
                    onDismissRequest = { showProjectMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Select Project:", fontWeight = FontWeight.Bold) },
                        onClick = {},
                        enabled = false
                    )
                    projects.forEach { proj ->
                        DropdownMenuItem(
                            text = { Text("${if (proj.id == currentProject?.id) "➡️ " else ""}${proj.name} (${proj.type})") },
                            onClick = {
                                viewModel.selectProject(proj.id)
                                showProjectMenu = false
                            }
                        )
                    }
                    Divider()
                    DropdownMenuItem(
                        text = { Text("❌ Delete This Project", color = Color.Red) },
                        onClick = {
                            viewModel.deleteCurrentProject()
                            showProjectMenu = false
                        }
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = VsCodeSidebar,
                titleContentColor = Color.White
            )
        )

        // 2. Center workspace divider
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            when (activePanel) {
                "explorer" -> ExplorerPanel(viewModel = viewModel)
                "editor" -> CodeEditor(viewModel = viewModel)
                "web_preview" -> WebPreview(viewModel = viewModel)
                "python_terminal" -> TerminalView(viewModel = viewModel)
                "sqlite_browser" -> SqlResultTab(viewModel = viewModel)
                "ai_chat" -> AiAssistantView(viewModel = viewModel)
                "apk_builder" -> BuildManagerView(viewModel = viewModel)
            }
        }

        // 3. M3 Bottom Navigation items
        NavigationBar(
            containerColor = VsCodeSidebar,
            modifier = Modifier.height(72.dp)
        ) {
            NavigationBarItem(
                selected = activePanel == "explorer",
                onClick = { viewModel.selectActivePanel("explorer") },
                icon = { Icon(Icons.Default.List, contentDescription = "Explorer") },
                label = { Text("Explorer", fontSize = 10.sp) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = VsCodeCyan,
                    selectedTextColor = Color.White,
                    unselectedIconColor = Color.Gray,
                    unselectedTextColor = Color.Gray,
                    indicatorColor = VsCodeTabActive
                )
            )
            NavigationBarItem(
                selected = activePanel == "editor",
                onClick = { viewModel.selectActivePanel("editor") },
                icon = { Icon(Icons.Default.Edit, contentDescription = "Editor") },
                label = { Text("Editor", fontSize = 10.sp) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = VsCodeCyan,
                    selectedTextColor = Color.White,
                    unselectedIconColor = Color.Gray,
                    unselectedTextColor = Color.Gray,
                    indicatorColor = VsCodeTabActive
                )
            )
            NavigationBarItem(
                selected = activePanel == "web_preview" || activePanel == "python_terminal",
                onClick = {
                    val target = if (currentProject?.type == "python") "python_terminal" else "web_preview"
                    viewModel.selectActivePanel(target)
                },
                icon = { Icon(Icons.Default.PlayArrow, contentDescription = "Run Preview") },
                label = { Text("Compile", fontSize = 10.sp) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = VsCodeCyan,
                    selectedTextColor = Color.White,
                    unselectedIconColor = Color.Gray,
                    unselectedTextColor = Color.Gray,
                    indicatorColor = VsCodeTabActive
                )
            )
            NavigationBarItem(
                selected = activePanel == "sqlite_browser",
                onClick = { viewModel.selectActivePanel("sqlite_browser") },
                icon = { Icon(Icons.Default.Settings, contentDescription = "SQLite Console") },
                label = { Text("SQLite", fontSize = 10.sp) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = VsCodeCyan,
                    selectedTextColor = Color.White,
                    unselectedIconColor = Color.Gray,
                    unselectedTextColor = Color.Gray,
                    indicatorColor = VsCodeTabActive
                )
            )
            NavigationBarItem(
                selected = activePanel == "ai_chat",
                onClick = { viewModel.selectActivePanel("ai_chat") },
                icon = { Icon(Icons.Default.Star, contentDescription = "Studio Gemini AI") },
                label = { Text("Studio AI", fontSize = 10.sp) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = VsCodeYellow,
                    selectedTextColor = Color.White,
                    unselectedIconColor = Color.Gray,
                    unselectedTextColor = Color.Gray,
                    indicatorColor = VsCodeTabActive
                )
            )
            NavigationBarItem(
                selected = activePanel == "apk_builder",
                onClick = { viewModel.selectActivePanel("apk_builder") },
                icon = { Icon(Icons.Default.Build, contentDescription = "APK Builder") },
                label = { Text("APK", fontSize = 10.sp) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = VsCodeCyan,
                    selectedTextColor = Color.White,
                    unselectedIconColor = Color.Gray,
                    unselectedTextColor = Color.Gray,
                    indicatorColor = VsCodeTabActive
                )
            )
        }
    }

    // New Project Dialog
    if (showCreateProjDialog) {
        AlertDialog(
            onDismissRequest = { showCreateProjDialog = false },
            title = { Text("New Workspace Project Template") },
            text = {
                Column {
                    OutlinedTextField(
                        value = newProjName,
                        onValueChange = { newProjName = it },
                        label = { Text("Project Name") },
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                    )

                    Text("Select Language Engine:", fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 6.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = newProjType == "python",
                            onClick = { newProjType = "python" },
                            label = { Text("Python") }
                        )
                        FilterChip(
                            selected = newProjType == "web",
                            onClick = { newProjType = "web" },
                            label = { Text("HTML/CSS/JS") }
                        )
                        FilterChip(
                            selected = newProjType == "react_ts",
                            onClick = { newProjType = "react_ts" },
                            label = { Text("React TS") }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = newProjType == "typescript",
                            onClick = { newProjType = "typescript" },
                            label = { Text("TypeScript") }
                        )
                        FilterChip(
                            selected = newProjType == "react",
                            onClick = { newProjType = "react" },
                            label = { Text("React JSX") }
                        )
                        FilterChip(
                            selected = newProjType == "react_native",
                            onClick = { newProjType = "react_native" },
                            label = { Text("Native App") }
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newProjName.isNotEmpty()) {
                            viewModel.createProjectFromInput(newProjName, newProjType)
                            newProjName = ""
                            showCreateProjDialog = false
                        }
                    }
                ) {
                    Text("Assemble Project")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateProjDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun ExplorerPanel(
    viewModel: IdeViewModel,
    modifier: Modifier = Modifier
) {
    val projectFiles by viewModel.projectFiles.collectAsState()
    val activeFile by viewModel.activeFile.collectAsState()

    var showCreateFile by remember { mutableStateOf(false) }
    var fileNameInput by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(VsCodeBg)
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("WORKSPACE EXPLORER", color = Color.Gray, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text("Project Root Directory Files", color = Color.LightGray, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            IconButton(onClick = { showCreateFile = true }) {
                Icon(Icons.Default.Add, contentDescription = "Create file", tint = VsCodeCyan)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Card(
            colors = CardDefaults.cardColors(containerColor = VsCodeSidebar),
            modifier = Modifier.fillMaxWidth().weight(1f)
        ) {
            Box(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                val scroll = rememberScrollState()
                Column(modifier = Modifier.fillMaxSize().verticalScroll(scroll)) {
                    if (projectFiles.isEmpty()) {
                        Text("No files inside this project.", color = Color.Gray, fontSize = 13.sp)
                    } else {
                        projectFiles.forEach { file ->
                            val isActive = file.id == activeFile?.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.small)
                                    .background(if (isActive) VsCodeSelected else Color.Transparent)
                                    .clickable {
                                        viewModel.switchActiveFile(file.id)
                                        viewModel.selectActivePanel("editor")
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    val icon = when {
                                        file.fileName.endsWith(".py") -> "🐍"
                                        file.fileName.endsWith(".html") -> "🌐"
                                        file.fileName.endsWith(".css") -> "🎨"
                                        file.fileName.endsWith(".js") || file.fileName.endsWith(".ts") || file.fileName.endsWith(".tsx") -> "⚙️"
                                        else -> "📄"
                                    }
                                    Text(
                                        text = "$icon   ${file.filePath}",
                                        color = if (isActive) Color.White else Color.LightGray,
                                        fontSize = 13.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }

                                Row {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete File",
                                        tint = Color.Gray,
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clickable { viewModel.deleteFileFromProject(file) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Create File input dialog
    if (showCreateFile) {
        AlertDialog(
            onDismissRequest = { showCreateFile = false },
            title = { Text("Assemble New Script Node") },
            text = {
                Column {
                    Text("Specify absolute file name path inside workspace directory:", fontSize = 12.sp, color = Color.Gray)
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = fileNameInput,
                        onValueChange = { fileNameInput = it },
                        placeholder = { Text("e.g. src/auth_system.py") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (fileNameInput.isNotEmpty()) {
                            viewModel.createNewFile(fileNameInput)
                            fileNameInput = ""
                            showCreateFile = false
                        }
                    }
                ) {
                    Text("Build File")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateFile = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun SqlResultTab(
    viewModel: IdeViewModel,
    modifier: Modifier = Modifier
) {
    SqlBrowserView(viewModel = viewModel, modifier = modifier)
}
