package dev.gigagit.infrastructure.git

import com.intellij.openapi.application.readAction
import com.intellij.openapi.diff.impl.patch.IdeaTextPatchBuilder
import com.intellij.openapi.diff.impl.patch.UnifiedDiffWriter
import com.intellij.openapi.project.Project
import com.intellij.openapi.vcs.changes.Change
import com.intellij.openapi.vcs.changes.ChangeListManager
import com.intellij.openapi.vfs.LocalFileSystem
import dev.gigagit.application.port.CommitContextProvider
import dev.gigagit.domain.model.CommitContext
import git4idea.repo.GitRepository
import git4idea.repo.GitRepositoryManager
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
        val repositories = GitRepositoryManager.getInstance(project).repositories
        val selectedChangePaths = selectedPaths(changes, emptyList())
        val selectedUnversionedFiles = readAction {
            val changeListManager = ChangeListManager.getInstance(project)
            val localFileSystem = LocalFileSystem.getInstance()
            SelectedFileScope.unversionedFiles(selectedFiles, selectedChangePaths) { file ->
                localFileSystem.findFileByIoFile(file)?.let(changeListManager::isUnversioned) == true
            }
        }
        val paths = selectedPaths(changes, selectedUnversionedFiles)
        val selectedRepositories = repositories.filter { repository ->
            paths.any { it.startsWith(repository.root.path.trimEnd('/') + "/") || it == repository.root.path }
        }.ifEmpty { repositories.take(1) }
        val primaryRepository = selectedRepositories.firstOrNull()
        val repositoryRoot = primaryRepository?.root?.path ?: basePath
        val branchLines = selectedRepositories.map { "${it.root.name}: ${branchName(it)}" }
        val branch = if (selectedRepositories.size == 1) branchName(selectedRepositories.single()) else branchLines.joinToString(", ")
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
            repository = selectedRepositories.joinToString(", ") { it.root.name }.ifBlank { Path.of(repositoryRoot).fileName.toString() },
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

    private fun branchName(repository: GitRepository): String =
        repository.currentBranchName ?: repository.currentRevision?.take(12).orEmpty().ifBlank { "DETACHED" }

    private fun relativize(root: Path, value: Path): String = runCatching {
        root.toAbsolutePath().normalize().relativize(value.toAbsolutePath().normalize()).toString().replace('\\', '/')
    }.getOrElse { value.toString().replace('\\', '/') }

    private companion object {
        const val MAX_UNVERSIONED_CHARACTERS = 8_000
    }
}
