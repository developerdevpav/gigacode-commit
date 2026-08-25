package dev.gigagit.infrastructure.git

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path

@DisplayName("Граница выбранных файлов для анализа")
class SelectedFileScopeTest {
    @field:TempDir
    lateinit var directory: Path

    @Test
    @DisplayName("добавляет только выбранные unversioned-файлы")
    fun includesOnlyUnversionedFilesOutsideSelectedChanges() {
        val selectedChange = Files.createFile(directory.resolve("tracked-selected.txt")).toFile()
        val unrelatedTracked = Files.createFile(directory.resolve("tracked-unrelated.txt")).toFile()
        val selectedUnversioned = Files.createFile(directory.resolve("unversioned-selected.txt")).toFile()

        val result = SelectedFileScope.unversionedFiles(
            selectedFiles = listOf(selectedChange, unrelatedTracked, selectedUnversioned, selectedUnversioned),
            selectedChangePaths = listOf(selectedChange.absolutePath),
            isUnversioned = { it == selectedUnversioned },
        )

        assertThat(result).containsExactly(selectedUnversioned)
    }
}
