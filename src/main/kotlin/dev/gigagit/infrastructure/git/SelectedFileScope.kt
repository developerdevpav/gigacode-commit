package dev.gigagit.infrastructure.git

import java.io.File
import java.nio.file.Path

/** Ограничивает дополнительные файлы выбранными unversioned-файлами. */
object SelectedFileScope {
    /**
     * Возвращает только уникальные unversioned-файлы, отсутствующие среди выбранных tracked-изменений.
     */
    fun unversionedFiles(
        selectedFiles: Collection<File>,
        selectedChangePaths: Collection<String>,
        isUnversioned: (File) -> Boolean,
    ): List<File> {
        val trackedPaths = selectedChangePaths.mapTo(mutableSetOf(), ::normalizedPath)
        return selectedFiles.asSequence()
            .filter(File::isFile)
            .filterNot { normalizedPath(it.absolutePath) in trackedPaths }
            .filter(isUnversioned)
            .distinctBy { normalizedPath(it.absolutePath) }
            .toList()
    }

    private fun normalizedPath(value: String): Path = Path.of(value).toAbsolutePath().normalize()
}
