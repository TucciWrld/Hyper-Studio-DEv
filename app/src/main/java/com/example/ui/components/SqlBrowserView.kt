package com.example.ui.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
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
import com.example.util.SqliteBrowser

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SqlBrowserView(
    viewModel: IdeViewModel,
    modifier: Modifier = Modifier
) {
    val sqlOutput by viewModel.sqlOutput.collectAsState()
    var queryText by remember { mutableStateOf("SELECT * FROM developers;") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(VsCodeBg)
            .padding(12.dp)
            .verticalScroll(rememberScrollState())
    ) {
        // Core Database Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = "DB Icon",
                tint = VsCodeCyan,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = "Local SQLite Sandbox Engine",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Runs SQL queries directly offline inside the local device database.",
                    color = Color.Gray,
                    fontSize = 11.sp
                )
            }
        }

        // Help Information Card
        Card(
            colors = CardDefaults.cardColors(containerColor = VsCodeSidebar),
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "Seeded Tables for Prototyping:",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "ℹ️ Table: 'developers'\nColumns: id (INT), name (TEXT), role (TEXT), commits (INT)\n\nTry running commands like:\n• SELECT * FROM developers WHERE commits > 200;\n• INSERT INTO developers VALUES (4, 'Marcus', 'DevOps', 140);",
                    color = Color.LightGray,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }

        // Query Input Field
        Text(
            text = "WRITE SQL STATEMENT:",
            color = Color.Gray,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 6.dp)
        )

        OutlinedTextField(
            value = queryText,
            onValueChange = { queryText = it },
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp),
            textStyle = TextStyle(
                color = Color.White,
                fontFamily = FontFamily.Monospace,
                fontSize = 13.sp,
                lineHeight = 17.sp
            ),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = VsCodeAccentBorder,
                unfocusedBorderColor = Color.DarkGray,
                focusedContainerColor = VsCodeSidebar,
                unfocusedContainerColor = VsCodeSidebar
            )
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Action Exec Button
        Button(
            onClick = { viewModel.runSqlStatement(queryText) },
            colors = ButtonDefaults.buttonColors(containerColor = VsCodeAccent),
            modifier = Modifier.align(Alignment.End)
        ) {
            Icon(Icons.Default.PlayArrow, contentDescription = "Run Query")
            Spacer(modifier = Modifier.width(6.dp))
            Text("Execute Query", fontSize = 13.sp)
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "OUTPUT LOGS & RESULTS:",
            color = Color.Gray,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        // Sql Execution Output Card
        Card(
            colors = CardDefaults.cardColors(containerColor = VsCodeSidebar),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 160.dp, max = 340.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp)
            ) {
                when (val result = sqlOutput) {
                    null -> {
                        Text(
                            text = "Sandbox initialized. Standard SQLite output reports will render here.",
                            color = Color.Gray,
                            fontSize = 13.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    is SqliteBrowser.SqlResult.Error -> {
                        Text(
                            text = "❌ SQLiteException Trace:\n${result.message}",
                            color = Color(0xFFEF4444),
                            fontSize = 13.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    is SqliteBrowser.SqlResult.UpdateSuccess -> {
                        Text(
                            text = "✅ Query Success!\n${result.message}\nTotal Affected database rows: ${result.affectedRows}",
                            color = Color(0xFF10B981),
                            fontSize = 13.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    is SqliteBrowser.SqlResult.QuerySuccess -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            Text(
                                text = "💡 Columns returned: ${result.columns.size} | Rows: ${result.rows.size}",
                                color = Color(0xFF10B981),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )

                            // Render table values grid
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .horizontalScroll(rememberScrollState())
                                    .verticalScroll(rememberScrollState())
                            ) {
                                Column {
                                    // Table Header Row
                                    Row(
                                        modifier = Modifier
                                            .background(Color(0xFF333333))
                                            .padding(vertical = 6.dp)
                                    ) {
                                        result.columns.forEach { colName ->
                                            Text(
                                                text = colName.uppercase(),
                                                color = Color.White,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = FontFamily.Monospace,
                                                modifier = Modifier
                                                    .width(110.dp)
                                                    .padding(horizontal = 6.dp)
                                            )
                                        }
                                    }

                                    // Table Data Rows
                                    result.rows.forEachIndexed { rowIndex, rowVals ->
                                        Row(
                                            modifier = Modifier
                                                .background(if (rowIndex % 2 == 0) Color(0xFF1A1A1A) else Color(0xFF222222))
                                                .padding(vertical = 6.dp)
                                        ) {
                                            rowVals.forEach { cellVal ->
                                                Text(
                                                    text = cellVal,
                                                    color = Color.LightGray,
                                                    fontSize = 12.sp,
                                                    fontFamily = FontFamily.Monospace,
                                                    modifier = Modifier
                                                        .width(110.dp)
                                                        .padding(horizontal = 6.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
