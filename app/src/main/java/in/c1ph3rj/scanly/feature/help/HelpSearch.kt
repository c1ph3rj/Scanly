package `in`.c1ph3rj.scanly.feature.help

import `in`.c1ph3rj.scanly.feature.tools.ToolActionId
import java.text.Normalizer
import java.util.Locale

/** A [HelpTopic] with its text in the app's current language. */
data class ResolvedHelpTopic(
    val id: String,
    val group: HelpGroup,
    val groupTitle: String,
    val title: String,
    val caption: String?,
    val tool: ToolActionId?,
    val questions: List<ResolvedHelpQuestion>,
)

data class ResolvedHelpQuestion(
    val id: String,
    val question: String,
    val answer: String,
)

/**
 * Topics of [group] (all when null) that match every word of [query], ignoring case and accents.
 * A topic whose name or caption matches keeps all its questions; otherwise only the questions that
 * match stay, with the topic's name counting towards them ("merge order").
 */
fun searchHelp(
    topics: List<ResolvedHelpTopic>,
    query: String,
    group: HelpGroup? = null,
): List<ResolvedHelpTopic> {
    val inGroup = if (group == null) topics else topics.filter { it.group == group }
    val words = query.foldForSearch().split(WhitespaceRegex).filter(String::isNotBlank)
    if (words.isEmpty()) return inGroup
    return inGroup.mapNotNull { topic ->
        val heading = "${topic.title} ${topic.caption.orEmpty()}".foldForSearch()
        if (words.all(heading::contains)) return@mapNotNull topic
        val matches = topic.questions.filter { item ->
            val text = "$heading ${item.question} ${item.answer}".foldForSearch()
            words.all(text::contains)
        }
        if (matches.isEmpty()) null else topic.copy(questions = matches)
    }
}

private val WhitespaceRegex = Regex("\\s+")

// Latin, Greek and Cyrillic accents only: marks in Indic, Thai and Arabic scripts carry meaning.
private val AccentRegex = Regex("[\\u0300-\\u036f]")

private fun String.foldForSearch(): String =
    Normalizer.normalize(this, Normalizer.Form.NFD).replace(AccentRegex, "").lowercase(Locale.ROOT)
