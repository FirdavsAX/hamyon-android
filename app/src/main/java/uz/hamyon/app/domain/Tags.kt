package uz.hamyon.app.domain

object Tags {
    fun parse(input: String): List<String> =
        input.split(',', '#')
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
            .distinct()

    fun join(tags: List<String>): String = tags.joinToString(",")
}
