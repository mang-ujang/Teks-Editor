package com.example.data

enum class FileLanguage(
    val id: String,
    val displayName: String,
    val badge: String,
    val defaultExtension: String,
    val isCodeFormat: Boolean
) {
    TEXT("text", "Plain Text (.txt)", "TXT", "txt", false),
    MARKDOWN("markdown", "Markdown / README (.md)", "MD", "md", true),
    HTML("html", "HTML (.html)", "HTML", "html", true),
    CSS("css", "CSS (.css)", "CSS", "css", true),
    JAVASCRIPT("javascript", "JavaScript / TypeScript (.js)", "JS", "js", true),
    PYTHON("python", "Python (.py)", "PY", "py", true),
    KOTLIN("kotlin", "Kotlin / Java (.kt)", "KT", "kt", true),
    JSON("json", "JSON Config (.json)", "JSON", "json", true),
    XML("xml", "XML Config (.xml)", "XML", "xml", true),
    YAML("yaml", "YAML Config (.yaml)", "YAML", "yaml", true),
    SQL("sql", "SQL / Shell (.sql)", "SQL", "sql", true);

    companion object {
        fun fromId(id: String): FileLanguage {
            return entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: TEXT
        }

        fun detectFromFileNameOrContent(fileName: String, content: String = ""): FileLanguage {
            val lower = fileName.trim().lowercase()
            return when {
                lower.endsWith(".md") || lower.endsWith(".markdown") || lower.contains("readme") -> MARKDOWN
                lower.endsWith(".html") || lower.endsWith(".htm") -> HTML
                lower.endsWith(".css") || lower.endsWith(".scss") -> CSS
                lower.endsWith(".js") || lower.endsWith(".ts") || lower.endsWith(".jsx") || lower.endsWith(".tsx") -> JAVASCRIPT
                lower.endsWith(".py") -> PYTHON
                lower.endsWith(".kt") || lower.endsWith(".kts") || lower.endsWith(".java") -> KOTLIN
                lower.endsWith(".json") -> JSON
                lower.endsWith(".xml") -> XML
                lower.endsWith(".yaml") || lower.endsWith(".yml") -> YAML
                lower.endsWith(".sql") || lower.endsWith(".sh") -> SQL
                content.trimStart().startsWith("<!DOCTYPE html", ignoreCase = true) ||
                        content.trimStart().startsWith("<html", ignoreCase = true) -> HTML
                content.trimStart().startsWith("<?xml", ignoreCase = true) -> XML
                (content.trimStart().startsWith("{") && content.trimEnd().endsWith("}")) ||
                        (content.trimStart().startsWith("[") && content.trimEnd().endsWith("]")) -> JSON
                else -> TEXT
            }
        }
    }
}
