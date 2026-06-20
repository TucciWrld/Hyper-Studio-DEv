package com.example.data.database

import kotlinx.coroutines.flow.Flow

class ProjectRepository(private val projectDao: ProjectDao) {
    val allProjects: Flow<List<ProjectEntity>> = projectDao.getAllProjectsFlow()

    fun getFilesForProject(projectId: Int): Flow<List<FileEntity>> = projectDao.getFilesByProjectFlow(projectId)

    fun getOpenTabs(projectId: Int): Flow<List<FileEntity>> = projectDao.getOpenTabsFlow(projectId)

    suspend fun getProjectById(id: Int): ProjectEntity? = projectDao.getProjectById(id)

    suspend fun getFilesByProjectId(projectId: Int): List<FileEntity> = projectDao.getFilesByProject(projectId)

    suspend fun getFileByPath(projectId: Int, filePath: String): FileEntity? = projectDao.getFileByPath(projectId, filePath)

    suspend fun insertProject(project: ProjectEntity): Long = projectDao.insertProject(project)

    suspend fun updateProject(project: ProjectEntity) = projectDao.updateProject(project)

    suspend fun deleteProject(project: ProjectEntity) {
        projectDao.deleteFilesByProject(project.id)
        projectDao.deleteProject(project)
    }

    suspend fun insertFile(file: FileEntity): Long = projectDao.insertFile(file)

    suspend fun updateFile(file: FileEntity) = projectDao.updateFile(file)

    suspend fun deleteFile(file: FileEntity) = projectDao.deleteFile(file)

    suspend fun setFileAsActive(projectId: Int, fileId: Int) {
        projectDao.clearCurrentTab(projectId)
        val file = projectDao.getFileById(fileId)
        if (file != null) {
            projectDao.updateFile(file.copy(isTabOpen = true, isCurrentTab = true))
        }
    }

    suspend fun closeTab(fileId: Int) {
        val file = projectDao.getFileById(fileId) ?: return
        var nextToFocus: FileEntity? = null
        if (file.isCurrentTab) {
            val openTabs = projectDao.getFilesByProject(file.projectId).filter { it.isTabOpen && it.id != fileId }
            nextToFocus = openTabs.firstOrNull()
        }
        projectDao.updateFile(file.copy(isTabOpen = false, isCurrentTab = false))
        if (nextToFocus != null) {
            projectDao.updateFile(nextToFocus.copy(isCurrentTab = true))
        }
    }

    suspend fun createProjectFromTemplate(name: String, type: String): Long {
        val appId = "com.hyper.${name.lowercase().replace(" ", "")}.${(1000..9999).random()}"
        val project = ProjectEntity(
            name = name,
            type = type,
            applicationId = appId
        )
        val pId = projectDao.insertProject(project).toInt()
        val files = when (type) {
            "python" -> listOf(
                FileEntity(
                    projectId = pId,
                    filePath = "main.py",
                    fileName = "main.py",
                    content = """# Hyper Studio - Python Script Example
# This python script runs offline inside the integrated interpreter.

def fibonacci(n):
    print(f"Calculating Fibonacci sequence up to {n} terms...")
    seq = [0, 1]
    while len(seq) < n:
        seq.append(seq[-1] + seq[-2])
    return seq[:n]

def is_prime(num):
    if num <= 1:
        return False
    for i in range(2, int(num**0.5) + 1):
        if num % i == 0:
            return False
    return True

# Running script logic offline
limit = 10
fib = fibonacci(limit)
print("Fibonacci series:")
print(" ➡️", fib)

primes = [x for x in range(1, 40) if is_prime(x)]
print("\nPrime numbers up to 40:")
print(" ➡️", primes)

print("\n🎉 Done executing script!")
""",
                    isTabOpen = true,
                    isCurrentTab = true
                ),
                FileEntity(
                    projectId = pId,
                    filePath = "utils.py",
                    fileName = "utils.py",
                    content = """# Utility helpers for python project
def greet(name):
    return f"Hello, {name}! Welcome to Hyper Studio Mobile IDE."
"""
                )
            )
            "web" -> listOf(
                FileEntity(
                    projectId = pId,
                    filePath = "index.html",
                    fileName = "index.html",
                    content = """<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Hyper Studio Live Website Preview</title>
    <link rel="stylesheet" href="style.css">
</head>
<body>
    <div class="card">
        <h1>🚀 Hyper Studio Live</h1>
        <p>This is a complete HTML5, CSS3, and JavaScript offline sandbox with real-time browser preview.</p>
        
        <div class="counter-box">
            <h2>Local State Counter</h2>
            <div class="counter-val" id="counter">0</div>
            <div class="btn-group">
                <button onclick="decrement()">-</button>
                <button onclick="increment()">+</button>
            </div>
        </div>

        <div class="info">
            <p>Editing these files will instantly update your Preview tab.</p>
        </div>
    </div>

    <!-- Script connection -->
    <script src="app.js"></script>
</body>
</html>
""",
                    isTabOpen = true,
                    isCurrentTab = true
                ),
                FileEntity(
                    projectId = pId,
                    filePath = "style.css",
                    fileName = "style.css",
                    content = """body {
    background: linear-gradient(135deg, #0f172a, #1e293b);
    color: #f8fafc;
    font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif;
    display: flex;
    justify-content: center;
    align-items: center;
    min-height: 90vh;
    margin: 0;
    padding: 20px;
}

.card {
    background: rgba(30, 41, 59, 0.7);
    backdrop-filter: blur(10px);
    border: 1px solid rgba(255, 255, 255, 0.1);
    border-radius: 16px;
    padding: 30px;
    max-width: 400px;
    width: 100%;
    box-shadow: 0 10px 25px rgba(0, 0, 0, 0.3);
    text-align: center;
}

h1 {
    font-size: 24px;
    margin-bottom: 10px;
    color: #38bdf8;
}

p {
    color: #94a3b8;
    line-height: 1.6;
}

.counter-box {
    background: #0f172a;
    padding: 20px;
    border-radius: 12px;
    margin: 20px 0;
}

.counter-val {
    font-size: 48px;
    font-weight: bold;
    color: #38bdf8;
    margin: 10px 0;
}

button {
    background: #38bdf8;
    color: #0f172a;
    border: none;
    padding: 10px 20px;
    font-size: 20px;
    font-weight: bold;
    border-radius: 8px;
    margin: 0 5px;
    cursor: pointer;
    transition: transform 0.1s;
}

button:active {
    transform: scale(0.95);
}

.btn-group {
    display: flex;
    justify-content: center;
}

.info {
    font-size: 12px;
    color: #64748b;
    margin-top: 15px;
}
""",
                    isTabOpen = true
                ),
                FileEntity(
                    projectId = pId,
                    filePath = "app.js",
                    fileName = "app.js",
                    content = """// Local live javascript sandbox
console.log("Hyper Studio Console initialized!");

let count = 0;
const counterEl = document.getElementById('counter');

function increment() {
    count++;
    counterEl.innerText = count;
    console.log("Counter successfully incremented to: " + count);
}

function decrement() {
    count--;
    counterEl.innerText = count;
    console.log("Counter successfully decremented to: " + count);
}
""",
                    isTabOpen = true
                )
            )
            "typescript" -> listOf(
                FileEntity(
                    projectId = pId,
                    filePath = "index.ts",
                    fileName = "index.ts",
                    content = """// TypeScript Compiler Sample
// Transpilation changes this typed file into clean JavaScript.

interface User {
    id: number;
    username: string;
    role: "Admin" | "Developer" | "Guest";
    lastActive: Date;
}

const developers: User[] = [
    { id: 1, username: "EmmaDev", role: "Admin", lastActive: new Date() },
    { id: 2, username: "AliceCode", role: "Developer", lastActive: new Date() },
    { id: 3, username: "BobBuilds", role: "Developer", lastActive: new Date() }
];

function logAdmins(users: User[]): void {
    console.log("Scanning database for administrators...");
    const admins = users.filter(u => u.role === "Admin");
    admins.forEach(adm => {
        console.log("[AUTH] Admin detected: " + adm.username + " (ID: " + adm.id + ")");
    });
}

// Executing operations
logAdmins(developers);
""",
                    isTabOpen = true,
                    isCurrentTab = true
                )
            )
            "react" -> listOf(
                FileEntity(
                    projectId = pId,
                    filePath = "App.jsx",
                    fileName = "App.jsx",
                    content = """import React, { useState } from 'react';

// React Offline Component State Example
export default function App() {
  const [toggle, setToggle] = useState(true);
  const [tasks, setTasks] = useState([
    { id: 1, text: 'Create React mobile compiler', done: true },
    { id: 2, text: 'Optimize local IDE memory footprint', done: false }
  ]);

  return (
    <div style={styles.container}>
      <h2 style={styles.header}>React Sandbox (JSX)</h2>
      <button style={styles.button} onClick={() => setToggle(!toggle)}>
        {toggle ? 'Hide Tasks' : 'Show Tasks'}
      </button>

      {toggle && (
        <ul style={styles.list}>
          {tasks.map(t => (
            <li key={t.id} style={{
              ...styles.item,
              textDecoration: t.done ? 'line-through' : 'none'
            }}>
              {t.text}
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}

const styles = {
  container: { padding: '20px', fontFamily: 'sans-serif' },
  header: { color: '#61dafb' },
  button: { background: '#20232a', color: '#fff', border: '1px solid #61dafb', padding: '10px', borderRadius: '4px' },
  list: { marginTop: '15px', color: '#ccc' },
  item: { padding: '5px 0' }
};
""",
                    isTabOpen = true,
                    isCurrentTab = true
                )
            )
            "react_ts" -> listOf(
                FileEntity(
                    projectId = pId,
                    filePath = "App.tsx",
                    fileName = "App.tsx",
                    content = """import React, { useState } from 'react';

interface Task {
  id: number;
  label: string;
  urgent: boolean;
}

export default function App() {
  const [tasks, setTasks] = useState<Task[]>([
    { id: 1, label: "Test compiler system", urgent: true },
    { id: 2, label: "Configure adaptive mobile UI", urgent: false }
  ]);

  return (
    <div style={{ padding: '24px', fontFamily: 'monospace', color: '#fff', backgroundColor: '#18181b' }}>
      <h3 style={{ color: '#10b981' }}>React TypeScript Component</h3>
      <p style={{ color: '#71717a' }}>Hot-Reload Sandbox</p>
      <div style={{ borderLeft: '3px solid #10b981', paddingLeft: '12px' }}>
        {tasks.map(t => (
          <div key={t.id} style={{ margin: '8px 0' }}>
            <span>[{t.urgent ? '🔥' : '⏳'}] {t.label}</span>
          </div>
        ))}
      </div>
    </div>
  );
}
""",
                    isTabOpen = true,
                    isCurrentTab = true
                )
            )
            "pwa" -> listOf(
                FileEntity(
                    projectId = pId,
                    filePath = "index.html",
                    fileName = "index.html",
                    content = """<!DOCTYPE html>
<html>
<head>
    <title>Progressive Web App</title>
    <meta name="theme-color" content="#4f46e5">
    <link rel="manifest" href="manifest.json">
</head>
<body>
    <h1>PWA Installed and Running Offline</h1>
    <script>
        if ('serviceWorker' in navigator) {
            navigator.serviceWorker.register('/sw.js');
        }
    </script>
</body>
</html>""",
                    isTabOpen = true,
                    isCurrentTab = true
                ),
                FileEntity(
                    projectId = pId,
                    filePath = "manifest.json",
                    fileName = "manifest.json",
                    content = """{
  "name": "Progressive Web App Template",
  "short_name": "PWA Template",
  "start_url": "/index.html",
  "display": "standalone",
  "background_color": "#09090b",
  "theme_color": "#4f46e5"
}""",
                    isTabOpen = true
                ),
                FileEntity(
                    projectId = pId,
                    filePath = "sw.js",
                    fileName = "sw.js",
                    content = """// Service Worker template caching offline assets
const CACHE_NAME = 'hyper-store-v1';

self.addEventListener('install', e => {
    console.log('sw installed');
});
"""
                )
            )
            else -> listOf(
                FileEntity(
                    projectId = pId,
                    filePath = "App.js",
                    fileName = "App.js",
                    content = """import React from 'react';
import { View, Text, StyleSheet, TouchableOpacity } from 'react-native';

export default function App() {
  return (
    <View style={styles.container}>
      <Text style={styles.label}>React Native Screen</Text>
      <TouchableOpacity style={styles.btn}>
        <Text style={styles.btnText}>Build APK</Text>
      </TouchableOpacity>
    </View>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1, justifyContent: 'center', alignItems: 'center' },
  label: { fontSize: 20 },
  btn: { backgroundColor: '#0284c7', padding: 12, borderRadius: 8 }
});
""",
                    isTabOpen = true,
                    isCurrentTab = true
                )
            )
        }
        projectDao.insertFiles(files)
        return pId.toLong()
    }
}
