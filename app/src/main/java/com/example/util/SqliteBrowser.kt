package com.example.util

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import java.lang.Exception

class SqliteBrowser(context: Context) {
    
    private val dbPath = "hyper_sandbox_sqlite.db"
    private var database: SQLiteDatabase = context.openOrCreateDatabase(dbPath, Context.MODE_PRIVATE, null)

    init {
        // Seed default sandbox data for demonstration
        try {
            database.execSQL("CREATE TABLE IF NOT EXISTS developers (id INTEGER PRIMARY KEY, name TEXT, role TEXT, commits INTEGER);")
            database.execSQL("INSERT OR IGNORE INTO developers VALUES (1, 'Emma', 'Lead Architect', 245);")
            database.execSQL("INSERT OR IGNORE INTO developers VALUES (2, 'Alice', 'React Engineer', 189);")
            database.execSQL("INSERT OR IGNORE INTO developers VALUES (3, 'Bob', 'Python Developer', 312);")
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    sealed interface SqlResult {
        data class QuerySuccess(val columns: List<String>, val rows: List<List<String>>) : SqlResult
        data class UpdateSuccess(val affectedRows: Int, val message: String) : SqlResult
        data class Error(val message: String) : SqlResult
    }

    fun executeSql(sql: String): SqlResult {
        val cleanSql = sql.trim()
        return try {
            if (cleanSql.lowercase().startsWith("select") || cleanSql.lowercase().startsWith("pragma")) {
                val cursor = database.rawQuery(cleanSql, null)
                cursor.use {
                    val columnNames = cursor.columnNames.toList()
                    val rows = mutableListOf<List<String>>()
                    while (cursor.moveToNext()) {
                        val row = mutableListOf<String>()
                        for (i in 0 until cursor.columnCount) {
                            row.add(cursor.getString(i) ?: "NULL")
                        }
                        rows.add(row)
                    }
                    SqlResult.QuerySuccess(columnNames, rows)
                }
            } else {
                database.execSQL(cleanSql)
                val cursor = database.rawQuery("SELECT changes()", null)
                var affected = 0
                cursor.use {
                    if (it.moveToFirst()) {
                        affected = it.getInt(0)
                    }
                }
                SqlResult.UpdateSuccess(affected, "Operation executed successfully.")
            }
        } catch (e: Exception) {
            SqlResult.Error(e.message ?: "SQL execution failed.")
        }
    }

    fun close() {
        if (database.isOpen) {
            database.close()
        }
    }
}
