package dev.gigagit.infrastructure.git

import com.intellij.openapi.application.readAction
import com.intellij.openapi.diff.impl.patch.IdeaTextPatchBuilder
import com.intellij.openapi.diff.impl.patch.UnifiedDiffWriter
import com.intellij.openapi.project.Project
import com.intellij.openapi.vcs.ProjectLevelVcsManager
import com.intellij.openapi.vcs.changes.Change
import com.intellij.openapi.vcs.changes.ChangeListManager
import com.intellij.openapi.vfs.LocalFileSystem
import dev.gigagit.application.port.CommitContextProvider
import dev.gigagit.domain.model.CommitContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.StringWriter
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path

/** Сборщик контекста на базе выбранных IDEA Change, без повторного выбора файлов через Git CLI. */
class IdeaCommitContextProvider : CommitContextProvider {
    override suspend fun collect(
        project: Project,
        changes: Collection<Change>,
        selectedFiles: Collection<File>,
        currentMessage: String,
        maxDiffCharacters: Int,
        ticketPattern: String,
    ): CommitContext {
        require(maxDiffCharacters in 1_000..1_000_000) { "Размер diff должен быть от 1000 до 1000000 символов" }
        val basePath = requireNotNull(project.basePath) { "У проекта отсутствует базовый каталог" }
        val repositoryRoots = readAction {
            ProjectLevelVcsManager.getInstance(project).getAllVcsRoots()
                .filter { it.vcs?.name.equals(GIT_VCS_NAME, ignoreCase = true) }
                .map { Path.of(it.path.path) }
        }
        val selectedChangePaths = selectedPaths(changes, emptyList())
        val selectedUnversionedFiles = readAction {
            val changeListManager = ChangeListManager.getInstance(project)
            val localFileSystem = LocalFileSystem.getInstance()
            SelectedFileScope.unversionedFiles(selectedFiles, selectedChangePaths) { file ->
                localFileSystem.findFileByIoFile(file)?.let(changeListManager::isUnversioned) == true
            }
        }
        val paths = selectedPaths(changes, selectedUnversionedFiles)
        val selectedRoots = repositoryRoots.filter { root ->
            paths.any { path -> Path.of(path).toAbsolutePath().normalize().startsWith(root.toAbsolutePath().normalize()) }
        }.ifEmpty { repositoryRoots.take(1) }
        val repositoryRoot = selectedRoots.firstOrNull()?.toString() ?: basePath
        val branchesByRoot = withContext(Dispatchers.IO) {
            selectedRoots.associateWith(::branchName)
        }
        val branchLines = branchesByRoot.map { (root, branchName) -> "${root.fileName}: $branchName" }
        val branch = if (branchesByRoot.size == 1) branchesByRoot.values.single() else branchLines.joinToString(", ")
        val patch = createPatch(project, changes, Path.of(basePath))
        val unversioned = withContext(Dispatchers.IO) {
            unversionedSnapshot(changes, selectedUnversionedFiles, Path.of(repositoryRoot))
        }
        val combinedDiff = listOf(patch, unversioned).filter(String::isNotBlank).joinToString("\n\n")
        val ticket = runCatching { Regex(ticketPattern).find(branch)?.value.orEmpty() }
            .getOrElse { throw IllegalArgumentException("Некорректное регулярное выражение задачи: ${it.message}", it) }

        return CommitContext(
            branch = branch,
            branches = branchLines.joinToString("\n"),
            repository = selectedRoots.joinToString(", ") { it.fileName.toString() }
                .ifBlank { Path.of(repositoryRoot).fileName.toString() },
            repositoryRoot = repositoryRoot,
            files = paths.map { relativize(Path.of(repositoryRoot), Path.of(it)) }.distinct().sorted().joinToString("\n"),
            fileCount = paths.distinct().size,
            diff = DiffTruncator.truncate(combinedDiff, maxDiffCharacters),
            currentMessage = currentMessage,
            ticket = ticket,
        )
    }

    private suspend fun createPatch(project: Project, changes: Collection<Change>, basePath: Path): String = readAction {
        if (changes.isEmpty()) return@readAction ""
        val patches = IdeaTextPatchBuilder.buildPatch(project, changes.toList(), basePath, false, false)
        val writer = StringWriter()
        UnifiedDiffWriter.write(project, basePath, patches, writer, "\n", null, null)
        writer.toString().trim()
    }

    private fun selectedPaths(changes: Collection<Change>, selectedFiles: Collection<File>): List<String> = buildList {
        changes.forEach { change ->
            val path = change.afterRevision?.file?.path ?: change.beforeRevision?.file?.path
            if (path != null) add(path)
        }
        selectedFiles.filter(File::isFile).mapTo(this) { it.absolutePath }
    }.distinct()

    private fun unversionedSnapshot(changes: Collection<Change>, files: Collection<File>, root: Path): String {
        val changed = selectedPaths(changes, emptyList()).map { Path.of(it).toAbsolutePath().normalize() }.toSet()
        return files.asSequence()
            .filter(File::isFile)
            .filterNot { it.toPath().toAbsolutePath().normalize() in changed }
            .map { file ->
                val content = runCatching { Files.readString(file.toPath(), StandardCharsets.UTF_8) }
                    .getOrDefault("(не удалось прочитать файл)")
                    .take(MAX_UNVERSIONED_CHARACTERS)
                "### ${relativize(root, file.toPath())}\n$content"
            }
            .joinToString("\n\n")
    }

    private fun branchName(repositoryRoot: Path): String {
        val symbolicName = git(repositoryRoot, "rev-parse", "--abbrev-ref", "HEAD")
        if (symbolicName.isNotBlank() && symbolicName != "HEAD") return symbolicName
        return git(repositoryRoot, "rev-parse", "--short=12", "HEAD").ifBlank { "DETACHED" }
    }

    private fun git(repositoryRoot: Path, vararg arguments: String): String = runCatching {
        val process = ProcessBuilder(listOf("git", "-C", repositoryRoot.toString()) + arguments)
            .redirectErrorStream(true)
            .start()
        val output = process.inputStream.bufferedReader(StandardCharsets.UTF_8).use { it.readText() }.trim()
        if (process.waitFor() == 0) output else ""
    }.getOrDefault("")

    private fun relativize(root: Path, value: Path): String = runCatching {
        root.toAbsolutePath().normalize().relativize(value.toAbsolutePath().normalize()).toString().replace('\\', '/')
    }.getOrElse { value.toString().replace('\\', '/') }

    private companion object {
        const val MAX_UNVERSIONED_CHARACTERS = 8_000
        const val GIT_VCS_NAME = "Git"
    }
}
