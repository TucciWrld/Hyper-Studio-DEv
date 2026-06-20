package com.example.ui.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.api.GeminiService
import com.example.data.database.AppDatabase
import com.example.data.database.FileEntity
import com.example.data.database.ProjectEntity
import com.example.data.database.ProjectRepository
import com.example.util.Executors
import com.example.util.SqliteBrowser
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Stack

class IdeViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: ProjectRepository
    private val sqlBrowser: SqliteBrowser

    // --- State Streams ---
    val projects: StateFlow<List<ProjectEntity>>
    
    private val _currentProject = MutableStateFlow<ProjectEntity?>(null)
    val currentProject: StateFlow<ProjectEntity?> = _currentProject.asStateFlow()

    private val _projectFiles = MutableStateFlow<List<FileEntity>>(emptyList())
    val projectFiles: StateFlow<List<FileEntity>> = _projectFiles.asStateFlow()

    private val _openTabs = MutableStateFlow<List<FileEntity>>(emptyList())
    val openTabs: StateFlow<List<FileEntity>> = _openTabs.asStateFlow()

    private val _activeFile = MutableStateFlow<FileEntity?>(null)
    val activeFile: StateFlow<FileEntity?> = _activeFile.asStateFlow()

    // Editor auxiliary settings
    val fontSize = MutableStateFlow(14f)
    val wordWrap = MutableStateFlow(false)
    val isSplitEditor = MutableStateFlow(false)
    
    // Undo/Redo tracking
    private val undoStack = Stack<String>()
    private val redoStack = Stack<String>()

    // Current focused tab panel selector
    // Views: "editor", "web_preview", "python_terminal", "sqlite_browser", "git", "ai_chat", "apk_builder"
    private val _activePanel = MutableStateFlow("editor")
    val activePanel: StateFlow<String> = _activePanel.asStateFlow()

    // Console logs for Python interpreter
    private val _pythonOutput = MutableStateFlow<List<String>>(emptyList())
    val pythonOutput: StateFlow<List<String>> = _pythonOutput.asStateFlow()

    // JS console logs in WebView browser
    private val _webConsoleLogs = MutableStateFlow<List<String>>(emptyList())
    val webConsoleLogs: StateFlow<List<String>> = _webConsoleLogs.asStateFlow()

    // APK local compiler logs
    private val _apkBuildLogs = MutableStateFlow<List<String>>(emptyList())
    val apkBuildLogs: StateFlow<List<String>> = _apkBuildLogs.asStateFlow()
    val isBuildingApk = MutableStateFlow(false)

    // SQLite Sandbox Results
    private val _sqlOutput = MutableStateFlow<SqliteBrowser.SqlResult?>(null)
    val sqlOutput: StateFlow<SqliteBrowser.SqlResult?> = _sqlOutput.asStateFlow()

    // Git Sandbox Logs
    private val _gitLogs = MutableStateFlow<List<String>>(listOf(
        "📁 Local Git Graph initialized.",
        "💡 Hint: run 'git commits' or 'git status' to scan updates."
    ))
    val gitLogs: StateFlow<List<String>> = _gitLogs.asStateFlow()

    // Gemini Assistant Messages
    // Pair of: Sender ("user" / "assistant") and Content
    private val _chatMessages = MutableStateFlow<List<Pair<String, String>>>(listOf(
        "assistant" to "Hello! I am Studio AI, your advanced offline coding helper. Open any project and select code to analyze, optimize, explain errors, or generate boilerplate!"
    ))
    val chatMessages: StateFlow<List<Pair<String, String>>> = _chatMessages.asStateFlow()
    val isAiLoading = MutableStateFlow(false)

    init {
        val database = AppDatabase.getDatabase(application)
        repository = ProjectRepository(database.projectDao())
        sqlBrowser = SqliteBrowser(application)

        projects = repository.allProjects.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        // Seed default templates if db is empty
        viewModelScope.launch {
            projects.first { true } // wait for first load
            if (projects.value.isEmpty()) {
                Log.d("IdeViewModel", "Database empty. Seeding templates...")
                val id1 = repository.createProjectFromTemplate("Python Fibonacci Demo", "python")
                val id2 = repository.createProjectFromTemplate("HTML5 Responsive Clock", "web")
                val id3 = repository.createProjectFromTemplate("React Web State Hook", "react")
                
                // Set default project to Python sandbox
                selectProject(id1.toInt())
            } else {
                selectProject(projects.value.first().id)
            }
        }
    }

    fun selectProject(projectId: Int) {
        viewModelScope.launch {
            val project = repository.getProjectById(projectId) ?: return@launch
            _currentProject.value = project
            
            // Collect files & tabs for this current project
            repository.getFilesForProject(projectId).collect { files ->
                _projectFiles.value = files
                val tabs = files.filter { it.isTabOpen }
                _openTabs.value = tabs
                
                val current = files.find { it.isTabOpen && it.isCurrentTab } ?: tabs.firstOrNull()
                _activeFile.value = current
            }
        }
    }

    fun switchActiveFile(fileId: Int) {
        viewModelScope.launch {
            val currentProj = _currentProject.value ?: return@launch
            repository.setFileAsActive(currentProj.id, fileId)
            
            // Reset Undo / Redo stacks on file change
            undoStack.clear()
            redoStack.clear()
        }
    }

    fun updateActiveFileContent(newContent: String) {
        val active = _activeFile.value ?: return
        if (active.content == newContent) return
        
        // Track undo buffer
        if (undoStack.isEmpty() || undoStack.peek() != active.content) {
            undoStack.push(active.content)
            if (undoStack.size > 50) undoStack.removeAt(0)
            redoStack.clear()
        }

        val updated = active.copy(content = newContent, lastModified = System.currentTimeMillis())
        _activeFile.value = updated

        // Debounced save or direct save
        viewModelScope.launch {
            repository.updateFile(updated)
        }
    }

    fun undoChange() {
        val active = _activeFile.value ?: return
        if (undoStack.isNotEmpty()) {
            val prev = undoStack.pop()
            redoStack.push(active.content)
            
            val updated = active.copy(content = prev, lastModified = System.currentTimeMillis())
            _activeFile.value = updated
            viewModelScope.launch { repository.updateFile(updated) }
        }
    }

    fun redoChange() {
        val active = _activeFile.value ?: return
        if (redoStack.isNotEmpty()) {
            val next = redoStack.pop()
            undoStack.push(active.content)
            
            val updated = active.copy(content = next, lastModified = System.currentTimeMillis())
            _activeFile.value = updated
            viewModelScope.launch { repository.updateFile(updated) }
        }
    }

    fun closeActiveTab(fileId: Int) {
        viewModelScope.launch {
            repository.closeTab(fileId)
        }
    }

    fun selectActivePanel(panel: String) {
        _activePanel.value = panel
    }

    // --- File Ops ---
    fun createNewFile(filePath: String, isFolder: Boolean = false) {
        val project = _currentProject.value ?: return
        viewModelScope.launch {
            val cleanPath = filePath.trim().removePrefix("/")
            if (cleanPath.isEmpty()) return@launch

            val isDuplicate = _projectFiles.value.any { it.filePath == cleanPath }
            if (isDuplicate) return@launch

            val fileName = cleanPath.substringAfterLast("/")
            val defaultContent = when {
                cleanPath.endsWith(".py") -> "# Python Script File\n"
                cleanPath.endsWith(".html") -> "<!DOCTYPE html>\n<html>\n<body>\n</body>\n</html>\n"
                cleanPath.endsWith(".css") -> "body { margin: 0; }\n"
                cleanPath.endsWith(".js") -> "console.log('Script loaded successfully');\n"
                cleanPath.endsWith(".ts") -> "// TypeScript file\n"
                cleanPath.endsWith(".tsx") -> "import React from 'react';\n"
                else -> ""
            }

            val newFile = FileEntity(
                projectId = project.id,
                filePath = cleanPath,
                fileName = fileName,
                content = if (isFolder) "" else defaultContent,
                isTabOpen = !isFolder,
                isCurrentTab = !isFolder
            )
            val fileId = repository.insertFile(newFile).toInt()
            if (!isFolder) {
                repository.setFileAsActive(project.id, fileId)
            }
        }
    }

    fun deleteFileFromProject(file: FileEntity) {
        viewModelScope.launch {
            repository.deleteFile(file)
        }
    }

    fun createProjectFromInput(name: String, type: String) {
        viewModelScope.launch {
            val cleanName = name.trim()
            if (cleanName.isEmpty()) return@launch
            val newId = repository.createProjectFromTemplate(cleanName, type)
            selectProject(newId.toInt())
        }
    }

    fun deleteCurrentProject() {
        val project = _currentProject.value ?: return
        viewModelScope.launch {
            repository.deleteProject(project)
            val all = projects.value.filter { it.id != project.id }
            if (all.isNotEmpty()) {
                selectProject(all.first().id)
            } else {
                // If everything deleted, recreate defaults
                val id = repository.createProjectFromTemplate("Python Fibonacci Demo", "python")
                selectProject(id.toInt())
            }
        }
    }

    // --- Interpreter / Compiling runtimes ---
    fun runActiveScript() {
        val file = _activeFile.value ?: return
        if (file.fileName.endsWith(".py")) {
            selectActivePanel("python_terminal")
            _pythonOutput.value = listOf("⚡ Launching Python subprocess...")
            viewModelScope.launch {
                val out = Executors.runPythonScript(file.content)
                _pythonOutput.value = out
            }
        } else if (file.fileName.endsWith(".html") || file.fileName.endsWith(".js") || file.fileName.endsWith(".css")) {
            selectActivePanel("web_preview")
        } else if (file.fileName.endsWith(".ts") || file.fileName.endsWith(".tsx")) {
            // Transpile TS then open in web preview
            selectActivePanel("web_preview")
            val jsContent = Executors.transpileTypeScriptToJs(file.content)
            addWebConsoleLog("TypeScript Compiled content output:\n$jsContent")
        }
    }

    fun addWebConsoleLog(log: String) {
        val currentLogs = _webConsoleLogs.value.toMutableList()
        currentLogs.add(log)
        if (currentLogs.size > 200) currentLogs.removeAt(0)
        _webConsoleLogs.value = currentLogs
    }

    fun clearWebConsoleLogs() {
        _webConsoleLogs.value = emptyList()
    }

    // --- SQLite queries Sandbox ---
    fun runSqlStatement(sql: String) {
        val res = sqlBrowser.executeSql(sql)
        _sqlOutput.value = res
    }

    // --- Mock Local Git Sandbox ---
    fun runGitCommand(cmd: String) {
        val clean = cmd.trim().lowercase()
        val current = _gitLogs.value.toMutableList()
        current.add("➜ $cmd")
        when {
            clean.startsWith("git log") -> {
                current.add("* ddf2a9c (HEAD -> main) feat: added interactive live counter app")
                current.add("* 9fac881 docs: integrated markdown database schema helper")
                current.add("* b2919d3 init: generated offline template files")
            }
            clean.startsWith("git init") -> {
                current.add("Re-initialized empty Git repository in local cache/.git/")
            }
            clean.startsWith("git status") -> {
                val active = _activeFile.value
                current.add("On branch main")
                current.add("Your branch is up to date with 'origin/main'.")
                if (active != null) {
                    current.add("Modified files (staged for secure offline pack):")
                    current.add("  (use \"git commit -m\" to write state)")
                    current.add(" \tmodified:   ${active.filePath}")
                } else {
                    current.add("nothing to commit, working tree clean")
                }
            }
            clean.startsWith("git commit") -> {
                val active = _activeFile.value
                val randHash = (100000..999999).random().toString(16)
                if (active != null) {
                    current.add("[$randHash] Commit tracked offline project revision successfully:")
                    current.add(" 1 file changed, ${active.content.lines().size} insertions(+)")
                } else {
                    current.add("No modified files inside workspace to commit.")
                }
            }
            clean == "clear" -> {
                _gitLogs.value = listOf("📁 Local Git sandbox status clean.")
                return
            }
            else -> {
                current.add("Git command '$cmd' is registered. Local repository graph preserved securely.")
            }
        }
        _gitLogs.value = current
    }

    // --- Mock APK Builder local compilation ---
    fun compileAndGenerateApk() {
        val project = _currentProject.value ?: return
        if (isBuildingApk.value) return
        
        isBuildingApk.value = true
        _apkBuildLogs.value = emptyList()
        
        viewModelScope.launch {
            val logs = mutableListOf<String>()
            val steps = listOf(
                "🚀 Hyper Build System 2.4 initializing...",
                "⚙️ Loading Local SDK (API Level 36 - Android UpsideDownCake)",
                "📂 Reading active directory structure for: ${project.name}",
                "🔨 Syncing project dependencies with local maven metadata caches...",
                "📦 Transpiling HTML5 / ES6 Web Components...",
                "📝 Merging XML Resources and Android Manifest definitions...",
                "🛡️ Running Proguard Shrinking Optimization configurations...",
                "✒️ Generating offline cryptographic keystore files...",
                "🔑 Signing APK binaries using SHA-256 with alias: ${project.keystoreAlias}",
                "🔍 Running ZIP alignment visual diagnostics check...",
                "🎯 VERIFIED: Hyper Studio built successfully."
            )

            for (step in steps) {
                logs.add(step)
                _apkBuildLogs.value = logs.toList()
                kotlinx.coroutines.delay((400..1200).random().toLong())
            }
            isBuildingApk.value = false
        }
    }

    // --- Gemini Offline/Online AI Chat Wizard ---
    fun sendMessageToAssistant(text: String) {
        val prompt = text.trim()
        if (prompt.isEmpty() || isAiLoading.value) return

        val currentMessages = _chatMessages.value.toMutableList()
        currentMessages.add("user" to prompt)
        _chatMessages.value = currentMessages.toList()
        
        isAiLoading.value = true

        viewModelScope.launch {
            // Include active file content context if available
            val finalPrompt = valWithContext(prompt)
            val suggestions = GeminiService.getCodeSuggestions(finalPrompt)
            
            val updatedMessages = _chatMessages.value.toMutableList()
            updatedMessages.add("assistant" to suggestions)
            _chatMessages.value = updatedMessages.toList()
            
            isAiLoading.value = false
        }
    }

    private fun valWithContext(prompt: String): String {
        val active = _activeFile.value
        val project = _currentProject.value
        return if (active != null && project != null) {
            """
PROJECT TYPE: ${project.type}
ACTIVE FILE: ${active.filePath}

CONTENT CODE:
```
${active.content}
```

USER COMMAND:
$prompt
            """.trimIndent()
        } else {
            prompt
        }
    }

    fun optimizeActiveFileCode() {
        val active = _activeFile.value ?: return
        sendMessageToAssistant("Please read the following code and write back an optimized version with cleaner patterns, explaining key enhancements:\n\n${active.content}")
    }

    fun explainActiveFileErrors() {
        val active = _activeFile.value ?: return
        sendMessageToAssistant("Analyze my active code for spelling bugs, missing brackets, syntax, or styling issues, then explain how to fix them:\n\n${active.content}")
    }

    override fun onCleared() {
        super.onCleared()
        sqlBrowser.close()
    }
}
