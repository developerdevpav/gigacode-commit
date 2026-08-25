package dev.gigagit.domain.model

/**
 * Грамматическая форма заголовка сообщения commit.
 *
 * @property displayName название для интерфейса настроек;
 * @property subjectInstruction обязательное требование к полю `subject` в запросе к AI.
 * @author Sorface Developer
 */
enum class CommitMessageMood(
    val displayName: String,
    val subjectInstruction: String,
) {
    INFINITIVE(
        displayName = "Инфинитивное",
        subjectInstruction =
            "Сформулируй заголовок с глаголом в неопределённой форме: например, «Добавить», «Исправить» или «Настроить».",
    ),
    INDICATIVE(
        displayName = "Изъявительное",
        subjectInstruction =
            "Сформулируй заголовок с глаголом в изъявительном наклонении: например, «Добавляет», «Исправляет» или «Настраивает».",
    ),
    COMPLETED_RESULT(
        displayName = "Выполненный результат",
        subjectInstruction =
            "Коммит-сообщение описывай как уже выполненный результат. " +
                "Используй краткие страдательные причастия прошедшего времени: " +
                "«Добавлено», «Изменено», «Исправлено», «Удалено», «Обновлено», «Реализовано». " +
                "Не используй инфинитивы: «Добавить», «Изменить», «Исправить».",
    );

    companion object {
        /** Форма сообщения для новых настроек плагина. */
        val DEFAULT: CommitMessageMood = COMPLETED_RESULT
    }
}
