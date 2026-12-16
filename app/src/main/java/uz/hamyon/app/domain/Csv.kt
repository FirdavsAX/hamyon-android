package uz.hamyon.app.domain

object Csv {
    fun escape(value: String): String {
        val needsQuotes = value.any { it == ',' || it == '"' || it == '\n' || it == '\r' || it == ';' }
        val escaped = value.replace("\"", "\"\"")
        return if (needsQuotes) "\"$escaped\"" else escaped
    }

    fun row(values: List<String>): String = values.joinToString(",") { escape(it) }
}
