package com.example.util

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.example.ui.theme.*

object Highlighter {

    private val pythonKeywords = setOf(
        "def", "class", "import", "from", "as", "return", "if", "else", "elif",
        "for", "while", "in", "and", "or", "not", "is", "None", "True", "False",
        "try", "except", "lambda", "global", "with", "pass", "break", "continue"
    )

    private val jsKeywords = setOf(
        "function", "const", "let", "var", "import", "from", "export", "default",
        "return", "if", "else", "for", "while", "class", "extends", "new", "this",
        "typeof", "instanceof", "null", "undefined", "true", "false", "await", "async",
        "interface", "type", "any", "keyof", "readonly", "string", "number", "boolean", "void"
    )

    fun getHighlightedCode(code: String, fileName: String): AnnotatedString {
        val extension = fileName.substringAfterLast(".", "").lowercase()
        return buildAnnotatedString {
            append(code)
            
            // Default styling
            addStyle(SpanStyle(color = VsCodeLightGray, fontFamily = FontFamily.Monospace), 0, code.length)

            try {
                when (extension) {
                    "py" -> highlightPython(code, this)
                    "html", "xml" -> highlightHtml(code, this)
                    "css" -> highlightCss(code, this)
                    "js", "ts", "jsx", "tsx" -> highlightJsTs(code, this)
                    "json" -> highlightJson(code, this)
                    else -> highlightGeneric(code, this)
                }
            } catch (e: Exception) {
                // Return gracefully if regex parsing fails
            }
        }
    }

    private fun highlightPython(code: String, builder: AnnotatedString.Builder) {
        val wordRegex = Regex("\\b\\w+\\b")
        val stringDoubleRegex = Regex("\"[^\"]*\"")
        val stringSingleRegex = Regex("'[^']*'")
        val numberRegex = Regex("\\b\\d+\\b")
        val commentRegex = Regex("#.*")

        // 1. Highlight numbers
        for (match in numberRegex.findAll(code)) {
            builder.addStyle(SpanStyle(color = VsCodeCyan), match.range.first, match.range.last + 1)
        }

        // 2. Highlight keywords and functions
        for (match in wordRegex.findAll(code)) {
            val word = match.value
            if (pythonKeywords.contains(word)) {
                builder.addStyle(SpanStyle(color = VsCodeKeyword, fontWeight = FontWeight.Bold), match.range.first, match.range.last + 1)
            } else if (code.getOrNull(match.range.last + 1) == '(') {
                builder.addStyle(SpanStyle(color = VsCodeYellow), match.range.first, match.range.last + 1)
            }
        }

        // 3. Highlight strings
        for (match in stringDoubleRegex.findAll(code)) {
            builder.addStyle(SpanStyle(color = VsCodeString), match.range.first, match.range.last + 1)
        }
        for (match in stringSingleRegex.findAll(code)) {
            builder.addStyle(SpanStyle(color = VsCodeString), match.range.first, match.range.last + 1)
        }

        // 4. Highlight comments
        for (match in commentRegex.findAll(code)) {
            builder.addStyle(SpanStyle(color = VsCodeGreen), match.range.first, match.range.last + 1)
        }
    }

    private fun highlightJsTs(code: String, builder: AnnotatedString.Builder) {
        val wordRegex = Regex("\\b\\w+\\b")
        val stringDoubleRegex = Regex("\"[^\"]*\"")
        val stringSingleRegex = Regex("'[^']*'")
        val stringBacktickRegex = Regex("`[^`]*`")
        val numberRegex = Regex("\\b\\d+\\b")
        val commentLineRegex = Regex("//.*")
        val commentBlockRegex = Regex("/\\*[^*]*\\*+(?:[^/*][^*]*\\*+)*/")

        for (match in numberRegex.findAll(code)) {
            builder.addStyle(SpanStyle(color = VsCodeCyan), match.range.first, match.range.last + 1)
        }

        for (match in wordRegex.findAll(code)) {
            val word = match.value
            if (jsKeywords.contains(word)) {
                builder.addStyle(SpanStyle(color = VsCodeKeyword, fontWeight = FontWeight.Bold), match.range.first, match.range.last + 1)
            } else if (code.getOrNull(match.range.last + 1) == '(') {
                builder.addStyle(SpanStyle(color = VsCodeYellow), match.range.first, match.range.last + 1)
            }
        }

        for (match in stringDoubleRegex.findAll(code)) {
            builder.addStyle(SpanStyle(color = VsCodeString), match.range.first, match.range.last + 1)
        }
        for (match in stringSingleRegex.findAll(code)) {
            builder.addStyle(SpanStyle(color = VsCodeString), match.range.first, match.range.last + 1)
        }
        for (match in stringBacktickRegex.findAll(code)) {
            builder.addStyle(SpanStyle(color = VsCodeString), match.range.first, match.range.last + 1)
        }

        for (match in commentLineRegex.findAll(code)) {
            builder.addStyle(SpanStyle(color = VsCodeGreen), match.range.first, match.range.last + 1)
        }
        for (match in commentBlockRegex.findAll(code)) {
            builder.addStyle(SpanStyle(color = VsCodeGreen), match.range.first, match.range.last + 1)
        }
    }

    private fun highlightHtml(code: String, builder: AnnotatedString.Builder) {
        val tagRegex = Regex("<[^>]+>")
        val stringDoubleRegex = Regex("\"[^\"]*\"")
        val commentRegex = Regex("<!--[^-]*-->")

        for (match in tagRegex.findAll(code)) {
            // style the whole tag as tag color
            builder.addStyle(SpanStyle(color = VsCodeXmlTag), match.range.first, match.range.last + 1)
        }

        // Re-highlight attributes and values inside tags
        for (match in stringDoubleRegex.findAll(code)) {
            builder.addStyle(SpanStyle(color = VsCodeString), match.range.first, match.range.last + 1)
        }

        for (match in commentRegex.findAll(code)) {
            builder.addStyle(SpanStyle(color = VsCodeGreen), match.range.first, match.range.last + 1)
        }
    }

    private fun highlightCss(code: String, builder: AnnotatedString.Builder) {
        val propertyRegex = Regex("\\b[a-zA-Z\\-]+(?=\\s*:)")
        val valueRegex = Regex("(?<=:)\\s*[^;\\n]+")
        val classRegex = Regex("\\.[a-zA-Z0-9\\-_]+")
        val commentRegex = Regex("/\\*[^*]*\\*+(?:[^/*][^*]*\\*+)*/")

        for (match in classRegex.findAll(code)) {
            builder.addStyle(SpanStyle(color = VsCodeYellow), match.range.first, match.range.last + 1)
        }

        for (match in propertyRegex.findAll(code)) {
            builder.addStyle(SpanStyle(color = VsCodeCyan), match.range.first, match.range.last + 1)
        }

        for (match in valueRegex.findAll(code)) {
            builder.addStyle(SpanStyle(color = VsCodeString), match.range.first, match.range.last + 1)
        }

        for (match in commentRegex.findAll(code)) {
            builder.addStyle(SpanStyle(color = VsCodeGreen), match.range.first, match.range.last + 1)
        }
    }

    private fun highlightJson(code: String, builder: AnnotatedString.Builder) {
        val keyRegex = Regex("\"[^\"]*\"(?=\\s*:)")
        val stringRegex = Regex("(?<=:)\\s*\"[^\"]*\"")
        val numRegex = Regex("\\b\\d+\\b")

        for (match in numRegex.findAll(code)) {
            builder.addStyle(SpanStyle(color = VsCodeCyan), match.range.first, match.range.last + 1)
        }

        for (match in keyRegex.findAll(code)) {
            builder.addStyle(SpanStyle(color = VsCodeKeyword), match.range.first, match.range.last + 1)
        }

        for (match in stringRegex.findAll(code)) {
            builder.addStyle(SpanStyle(color = VsCodeString), match.range.first, match.range.last + 1)
        }
    }

    private fun highlightGeneric(code: String, builder: AnnotatedString.Builder) {
        val stringDoubleRegex = Regex("\"[^\"]*\"")
        val commentRegex = Regex("//.*")

        for (match in stringDoubleRegex.findAll(code)) {
            builder.addStyle(SpanStyle(color = VsCodeString), match.range.first, match.range.last + 1)
        }
        for (match in commentRegex.findAll(code)) {
            builder.addStyle(SpanStyle(color = VsCodeGreen), match.range.first, match.range.last + 1)
        }
    }
}
