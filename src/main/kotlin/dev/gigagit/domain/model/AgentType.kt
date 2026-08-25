package dev.gigagit.domain.model

/**
 * Поддерживаемые локальные AI CLI.
 *
 * @author Sorface Developer
 */
enum class AgentType(val displayName: String) {
    CODEX("Codex"),
    GIGACODE("GigaCode"),
}
