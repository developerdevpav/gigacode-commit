package dev.gigagit.infrastructure.cli

import dev.gigagit.domain.model.CliArgument
import dev.gigagit.domain.model.CliProfile
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("Сборка явных аргументов AI CLI")
class CliCommandBuilderTest {
    private val builder = CliCommandBuilder()

    @Test
    @DisplayName("сохраняет порядок ключей и позиционных аргументов")
    fun preservesArgumentOrder() {
        val profile = CliProfile(
            executable = "codex",
            arguments = listOf(
                CliArgument(value = "exec"),
                CliArgument(key = "--sandbox", value = "read-only"),
                CliArgument(key = "--ephemeral"),
                CliArgument(enabled = false, key = "--model", value = "disabled"),
                CliArgument(key = "--output-last-message", value = "{responseFile}"),
                CliArgument(value = "-"),
            ),
        )

        assertThat(builder.build(profile, mapOf("responseFile" to "/tmp/response.json"))).containsExactly(
            "codex",
            "exec",
            "--sandbox",
            "read-only",
            "--ephemeral",
            "--output-last-message",
            "/tmp/response.json",
            "-",
        )
    }

    @Test
    @DisplayName("отклоняет неизвестный placeholder")
    fun rejectsUnknownPlaceholder() {
        val profile = CliProfile("gigacode", listOf(CliArgument(key = "--value", value = "{unknown}")))

        assertThatThrownBy { builder.build(profile, emptyMap()) }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining("unknown")
    }
}
