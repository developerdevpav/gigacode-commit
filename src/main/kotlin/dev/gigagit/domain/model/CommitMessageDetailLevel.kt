package dev.gigagit.domain.model

/**
 * Требуемая подробность описания изменений в `body` сообщения commit.
 *
 * @property displayName название для интерфейса настроек;
 * @property bodyInstruction обязательное требование к полю `body` в запросе к AI.
 * @author Sorface Developer
 */
enum class CommitMessageDetailLevel(
    val displayName: String,
    val bodyInstruction: String,
) {
    CONCISE(
        displayName = "Кратко",
        bodyInstruction =
            "Опиши изменения в body одним коротким предложением до 160 символов. Укажи только главное изменение.",
    ),
    BALANCED(
        displayName = "Сбалансированно",
        bodyInstruction =
            "Опиши изменения в body одним-тремя содержательными предложениями до 500 символов: что изменено и как это влияет на поведение.",
    ),
    DETAILED(
        displayName = "Подробно",
        bodyInstruction =
            "Опиши изменения в body тремя-шестью содержательными предложениями до 1200 символов. " +
                "Раскрой существенные изменения реализации, их назначение и влияние на поведение.",
    );

    companion object {
        /** Подробность описания для новых настроек плагина. */
        val DEFAULT: CommitMessageDetailLevel = BALANCED
    }
}
