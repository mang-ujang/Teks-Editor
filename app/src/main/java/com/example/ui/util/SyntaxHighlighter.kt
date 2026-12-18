package com.example.ui.util

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import com.example.data.FileLanguage

class SyntaxHighlightTransformation(
    private val language: FileLanguage,
    private val isDarkTheme: Boolean,
    private val syntaxHighlightEnabled: Boolean = true,
    private val searchMatches: List<IntRange> = emptyList(),
    private val activeMatchIndex: Int = -1
) : VisualTransformation {

    override fun filter(text: AnnotatedString): TransformedText {
        if (text.isEmpty()) {
            return TransformedText(text, OffsetMapping.Identity)
        }
        val base = if (syntaxHighlightEnabled && language != FileLanguage.TEXT) {
            SyntaxHighlighter.highlight(text.text, language, isDarkTheme)
        } else {
            AnnotatedString(text.text)
        }
        if (searchMatches.isEmpty()) {
            return TransformedText(base, OffsetMapping.Identity)
        }

        val otherMatchBg = if (isDarkTheme) Color(0xFF78350F) else Color(0xFFFFF176)
        val otherMatchFg = if (isDarkTheme) Color(0xFFFEF3C7) else Color(0xFF1E293B)
        val activeMatchBg = if (isDarkTheme) Color(0xFFFBBF24) else Color(0xFFF59E0B)
        val activeMatchFg = Color(0xFF0F172A)

        val builder = AnnotatedString.Builder(base)
        val maxLen = text.text.length
        searchMatches.forEachIndexed { idx, range ->
            val start = range.first.coerceIn(0, maxLen)
            val end = (range.last + 1).coerceIn(start, maxLen)
            if (start < end) {
                val isActive = idx == activeMatchIndex
                builder.addStyle(
                    style = SpanStyle(
                        background = if (isActive) activeMatchBg else otherMatchBg,
                        color = if (isActive) activeMatchFg else otherMatchFg,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold
                    ),
                    start = start,
                    end = end
                )
            }
        }
        return TransformedText(builder.toAnnotatedString(), OffsetMapping.Identity)
    }
}

object SyntaxHighlighter {

    private data class Palette(
        val keyword: Color,
        val string: Color,
        val comment: Color,
        val number: Color,
        val tagOrKey: Color,
        val attribute: Color,
        val heading: Color,
        val codeBlock: Color
    )

    private val LightPalette = Palette(
        keyword = Color(0xFF7C3AED),     // Deep Violet
        string = Color(0xFF047857),      // Emerald Green
        comment = Color(0xFF64748B),     // Slate Gray
        number = Color(0xFFD97706),      // Amber
        tagOrKey = Color(0xFF0284C7),    // Sky Blue
        attribute = Color(0xFFBE185D),   // Rose Pink
        heading = Color(0xFF1D4ED8),     // Royal Blue
        codeBlock = Color(0xFFB45309)    // Warm Brown
    )

    private val DarkPalette = Palette(
        keyword = Color(0xFFC084FC),     // Soft Purple
        string = Color(0xFF6EE7B7),      // Mint Green
        comment = Color(0xFF94A3B8),     // Muted Slate
        number = Color(0xFFFBBF24),      // Warm Gold
        tagOrKey = Color(0xFF38BDF8),    // Bright Cyan
        attribute = Color(0xFFF472B6),   // Pink
        heading = Color(0xFF60A5FA),     // Light Blue
        codeBlock = Color(0xFFFDBA74)    // Soft Orange
    )

    private val jsKeywords = setOf(
        "const", "let", "var", "function", "return", "if", "else", "for", "while", "do",
        "switch", "case", "break", "continue", "class", "extends", "new", "this", "super",
        "import", "from", "export", "default", "async", "await", "try", "catch", "finally",
        "true", "false", "null", "undefined", "typeof", "instanceof", "interface", "type"
    )

    private val pythonKeywords = setOf(
        "def", "class", "return", "if", "elif", "else", "for", "while", "break", "continue",
        "import", "from", "as", "pass", "try", "except", "finally", "raise", "with", "lambda",
        "yield", "async", "await", "True", "False", "None", "and", "or", "not", "in", "is", "self"
    )

    private val kotlinKeywords = setOf(
        "package", "import", "class", "interface", "object", "fun", "val", "var", "return",
        "if", "else", "when", "for", "while", "do", "try", "catch", "finally", "throw",
        "true", "false", "null", "is", "in", "as", "private", "public", "protected", "internal",
        "override", "open", "data", "sealed", "enum", "companion", "suspend", "by", "lazy"
    )

    private val sqlKeywords = setOf(
        "SELECT", "FROM", "WHERE", "INSERT", "INTO", "VALUES", "UPDATE", "SET", "DELETE",
        "CREATE", "TABLE", "DROP", "ALTER", "JOIN", "INNER", "LEFT", "RIGHT", "ON", "GROUP",
        "BY", "ORDER", "ASC", "DESC", "LIMIT", "AND", "OR", "NOT", "NULL", "PRIMARY", "KEY",
        "select", "from", "where", "insert", "into", "values", "update", "set", "delete",
        "create", "table", "drop", "alter", "join", "inner", "left", "right", "on", "group",
        "by", "order", "asc", "desc", "limit", "and", "or", "not", "null", "primary", "key"
    )

    fun highlight(source: String, language: FileLanguage, isDarkTheme: Boolean): AnnotatedString {
        if (source.isEmpty() || language == FileLanguage.TEXT) {
            return AnnotatedString(source)
        }
        // Cap highlighting for very huge texts (>45k chars) to keep typing latency zero
        if (source.length > 45_000) {
            return AnnotatedString(source)
        }

        val palette = if (isDarkTheme) DarkPalette else LightPalette
        val builder = AnnotatedString.Builder(source)

        when (language) {
            FileLanguage.HTML, FileLanguage.XML -> highlightHtmlOrXml(source, builder, palette)
            FileLanguage.CSS -> highlightCss(source, builder, palette)
            FileLanguage.JAVASCRIPT -> highlightCode(source, builder, palette, jsKeywords, slashComments = true, hashComments = false)
            FileLanguage.PYTHON -> highlightCode(source, builder, palette, pythonKeywords, slashComments = false, hashComments = true)
            FileLanguage.KOTLIN -> highlightCode(source, builder, palette, kotlinKeywords, slashComments = true, hashComments = false)
            FileLanguage.SQL -> highlightCode(source, builder, palette, sqlKeywords, slashComments = true, hashComments = true)
            FileLanguage.JSON -> highlightJson(source, builder, palette)
            FileLanguage.YAML -> highlightYaml(source, builder, palette)
            FileLanguage.MARKDOWN -> highlightMarkdown(source, builder, palette)
            FileLanguage.TEXT -> Unit
        }

        return builder.toAnnotatedString()
    }

    private fun applyRegex(
        source: String,
        builder: AnnotatedString.Builder,
        regex: Regex,
        style: SpanStyle,
        groupIndex: Int = 0
    ) {
        regex.findAll(source).forEach { match ->
            val group = match.groups[groupIndex]
            if (group != null) {
                builder.addStyle(style, group.range.first, group.range.last + 1)
            }
        }
    }

    private fun highlightHtmlOrXml(source: String, builder: AnnotatedString.Builder, palette: Palette) {
        // Tag brackets and tag names
        applyRegex(
            source,
            builder,
            Regex("</?[a-zA-Z0-9:_-]+|/?>"),
            SpanStyle(color = palette.tagOrKey, fontWeight = FontWeight.SemiBold)
        )
        // Attributes
        applyRegex(
            source,
            builder,
            Regex("\\b([a-zA-Z0-9:_-]+)\\s*="),
            SpanStyle(color = palette.attribute),
            groupIndex = 1
        )
        // Quoted values
        applyRegex(
            source,
            builder,
            Regex("\"[^\"\\n]*\"|'[^'\\n]*'"),
            SpanStyle(color = palette.string)
        )
        // HTML/XML comments
        applyRegex(
            source,
            builder,
            Regex("<!--[\\s\\S]*?-->"),
            SpanStyle(color = palette.comment, fontStyle = FontStyle.Italic)
        )
    }

    private fun highlightCss(source: String, builder: AnnotatedString.Builder, palette: Palette) {
        // Selectors
        applyRegex(
            source,
            builder,
            Regex("([.#]?[a-zA-Z0-9_-]+)\\s*\\{"),
            SpanStyle(color = palette.keyword, fontWeight = FontWeight.SemiBold),
            groupIndex = 1
        )
        // Property keys
        applyRegex(
            source,
            builder,
            Regex("\\b([a-zA-Z-]+)\\s*:"),
            SpanStyle(color = palette.tagOrKey),
            groupIndex = 1
        )
        // Numbers, units, hex colors
        applyRegex(
            source,
            builder,
            Regex("#[0-9a-fA-F]{3,8}\\b|\\b\\d+(\\.\\d+)?(px|em|rem|vh|vw|%|s|ms|deg)?\\b"),
            SpanStyle(color = palette.number)
        )
        // Strings
        applyRegex(
            source,
            builder,
            Regex("\"[^\"\\n]*\"|'[^'\\n]*'"),
            SpanStyle(color = palette.string)
        )
        // Comments
        applyRegex(
            source,
            builder,
            Regex("/\\*[\\s\\S]*?\\*/"),
            SpanStyle(color = palette.comment, fontStyle = FontStyle.Italic)
        )
    }

    private fun highlightCode(
        source: String,
        builder: AnnotatedString.Builder,
        palette: Palette,
        keywords: Set<String>,
        slashComments: Boolean,
        hashComments: Boolean
    ) {
        // Numbers
        applyRegex(
            source,
            builder,
            Regex("\\b\\d+(\\.\\d+)?\\b"),
            SpanStyle(color = palette.number)
        )
        // Function calls / definitions
        applyRegex(
            source,
            builder,
            Regex("\\b([a-zA-Z_][a-zA-Z0-9_]*)\\s*\\("),
            SpanStyle(color = palette.tagOrKey),
            groupIndex = 1
        )
        // Keywords
        val wordRegex = Regex("\\b[a-zA-Z_][a-zA-Z0-9_]*\\b")
        wordRegex.findAll(source).forEach { match ->
            if (match.value in keywords) {
                builder.addStyle(
                    SpanStyle(color = palette.keyword, fontWeight = FontWeight.Bold),
                    match.range.first,
                    match.range.last + 1
                )
            }
        }
        // Decorators / Annotations
        applyRegex(
            source,
            builder,
            Regex("@[a-zA-Z_][a-zA-Z0-9_]*"),
            SpanStyle(color = palette.attribute, fontWeight = FontWeight.SemiBold)
        )
        // Strings
        applyRegex(
            source,
            builder,
            Regex("\"\"\"[\\s\\S]*?\"\"\"|\"([^\"\\\\\\n]|\\\\.)*\"|'([^'\\\\\\n]|\\\\.)*'|`([^`\\\\]|\\\\.)*`"),
            SpanStyle(color = palette.string)
        )
        // Comments
        if (slashComments) {
            applyRegex(
                source,
                builder,
                Regex("//[^\\n]*|/\\*[\\s\\S]*?\\*/"),
                SpanStyle(color = palette.comment, fontStyle = FontStyle.Italic)
            )
        }
        if (hashComments) {
            applyRegex(
                source,
                builder,
                Regex("#[^\\n]*|--[^\\n]*"),
                SpanStyle(color = palette.comment, fontStyle = FontStyle.Italic)
            )
        }
    }

    private fun highlightJson(source: String, builder: AnnotatedString.Builder, palette: Palette) {
        // Booleans and null
        applyRegex(
            source,
            builder,
            Regex("\\b(true|false|null)\\b"),
            SpanStyle(color = palette.keyword, fontWeight = FontWeight.Bold)
        )
        // Numbers
        applyRegex(
            source,
            builder,
            Regex("-?\\b\\d+(\\.\\d+)?([eE][+-]?\\d+)?\\b"),
            SpanStyle(color = palette.number)
        )
        // All string values first
        applyRegex(
            source,
            builder,
            Regex("\"([^\"\\\\\\n]|\\\\.)*\""),
            SpanStyle(color = palette.string)
        )
        // JSON Keys (override string color when followed by colon)
        applyRegex(
            source,
            builder,
            Regex("(\"([^\"\\\\\\n]|\\\\.)*\")\\s*:"),
            SpanStyle(color = palette.tagOrKey, fontWeight = FontWeight.SemiBold),
            groupIndex = 1
        )
    }

    private fun highlightYaml(source: String, builder: AnnotatedString.Builder, palette: Palette) {
        // YAML keys
        applyRegex(
            source,
            builder,
            Regex("(?m)^\\s*-?\\s*([a-zA-Z0-9_.-]+)\\s*:"),
            SpanStyle(color = palette.tagOrKey, fontWeight = FontWeight.SemiBold),
            groupIndex = 1
        )
        // Booleans / null
        applyRegex(
            source,
            builder,
            Regex("\\b(true|false|yes|no|null|on|off)\\b", RegexOption.IGNORE_CASE),
            SpanStyle(color = palette.keyword, fontWeight = FontWeight.Bold)
        )
        // Numbers
        applyRegex(
            source,
            builder,
            Regex("\\b\\d+(\\.\\d+)?\\b"),
            SpanStyle(color = palette.number)
        )
        // Strings
        applyRegex(
            source,
            builder,
            Regex("\"[^\"\\n]*\"|'[^'\\n]*'"),
            SpanStyle(color = palette.string)
        )
        // Comments
        applyRegex(
            source,
            builder,
            Regex("#[^\\n]*"),
            SpanStyle(color = palette.comment, fontStyle = FontStyle.Italic)
        )
    }

    private fun highlightMarkdown(source: String, builder: AnnotatedString.Builder, palette: Palette) {
        // Headings (#, ##, ###)
        applyRegex(
            source,
            builder,
            Regex("(?m)^#{1,6}\\s+.*$"),
            SpanStyle(color = palette.heading, fontWeight = FontWeight.Bold)
        )
        // Bold **text**
        applyRegex(
            source,
            builder,
            Regex("\\*\\*[^*\\n]+\\*\\*|__[^_\\n]+__"),
            SpanStyle(color = palette.keyword, fontWeight = FontWeight.Bold)
        )
        // Italic *text*
        applyRegex(
            source,
            builder,
            Regex("(?<!\\*)\\*[^*\\n]+\\*(?!\\*)"),
            SpanStyle(fontStyle = FontStyle.Italic, color = palette.attribute)
        )
        // Inline code and code blocks
        applyRegex(
            source,
            builder,
            Regex("```[\\s\\S]*?```|`[^`\\n]+`"),
            SpanStyle(color = palette.codeBlock)
        )
        // Links [label](url)
        applyRegex(
            source,
            builder,
            Regex("\\[[^\\]]+\\]\\([^)]+\\)"),
            SpanStyle(color = palette.tagOrKey)
        )
        // Blockquotes
        applyRegex(
            source,
            builder,
            Regex("(?m)^>\\s+.*$"),
            SpanStyle(color = palette.comment, fontStyle = FontStyle.Italic)
        )
    }
}
