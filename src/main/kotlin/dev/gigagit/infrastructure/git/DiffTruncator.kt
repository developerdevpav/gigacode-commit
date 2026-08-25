package dev.gigagit.infrastructure.git

/** Сохраняет заголовки и изменённые строки при ограничении размера diff. */
object DiffTruncator {
    fun truncate(diff: String, maxCharacters: Int): String {
        if (diff.length <= maxCharacters) return diff
        require(maxCharacters >= 1_000) { "Максимальный размер diff должен быть не меньше 1000 символов" }

        val result = StringBuilder()
        var changedLines = 0
        var contextLines = 0
        var omitted = 0
        for (line in diff.lineSequence()) {
            if (line.startsWith("@@")) {
                changedLines = 0
                contextLines = 0
            }
            val include = when {
                isHeader(line) -> true
                line.startsWith("+") || line.startsWith("-") -> changedLines++ < 30
                line.startsWith(" ") -> contextLines++ < 5
                else -> false
            }
            if (!include || result.length + line.length + 1 > maxCharacters - 80) {
                omitted++
                continue
            }
            if (result.isNotEmpty()) result.append('\n')
            result.append(line)
        }
        if (omitted > 0) result.append("\n...[пропущено строк diff: ").append(omitted).append(']')
        return result.toString()
    }

    private fun isHeader(line: String): Boolean = line.startsWith("diff --git ") ||
        line.startsWith("index ") ||
        line.startsWith("--- ") ||
        line.startsWith("+++ ") ||
        line.startsWith("@@") ||
        line.startsWith("new file mode ") ||
        line.startsWith("deleted file mode ") ||
        line.startsWith("rename from ") ||
        line.startsWith("rename to ") ||
        line.startsWith("### ")
}
