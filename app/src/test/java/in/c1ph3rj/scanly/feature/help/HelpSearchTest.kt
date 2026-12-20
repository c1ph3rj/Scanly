package `in`.c1ph3rj.scanly.feature.help

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HelpSearchTest {
    private val merge = topic(
        id = "merge",
        group = HelpGroup.PDF,
        title = "Merge",
        caption = "Combine files",
        "How do I join PDFs?" to "Put them in order.",
        "Are my files changed?" to "No.",
    )
    private val text = topic(
        id = "text",
        group = HelpGroup.LIBRARY,
        title = "Reconnaissance",
        caption = null,
        "Où est le texte modifié ?" to "Dans le menu.",
        "Which languages?" to "Hindi हिन्दी and more.",
    )
    private val topics = listOf(merge, text)

    @Test
    fun blankQueryKeepsEverythingInTheGroup() {
        assertEquals(topics, searchHelp(topics, "  "))
        assertEquals(listOf(text), searchHelp(topics, "", HelpGroup.LIBRARY))
    }

    @Test
    fun topicNameOrCaptionKeepsAllItsQuestions() {
        assertEquals(listOf(merge), searchHelp(topics, "merge"))
        assertEquals(listOf(merge), searchHelp(topics, "COMBINE"))
    }

    @Test
    fun otherwiseOnlyMatchingQuestionsStayAndEveryWordCounts() {
        assertEquals(listOf("q0"), searchHelp(topics, "merge order").single().questions.map { it.id })
        assertTrue(searchHelp(topics, "merge hindi").isEmpty())
    }

    @Test
    fun accentsAreOptionalAndOtherScriptsMatch() {
        assertEquals(listOf("q0"), searchHelp(topics, "modifie").single().questions.map { it.id })
        assertEquals(listOf("q1"), searchHelp(topics, "हिन्दी").single().questions.map { it.id })
    }

    @Test
    fun groupLimitsTheSearch() {
        assertTrue(searchHelp(topics, "merge", HelpGroup.LIBRARY).isEmpty())
    }

    private fun topic(
        id: String,
        group: HelpGroup,
        title: String,
        caption: String?,
        vararg questions: Pair<String, String>,
    ) = ResolvedHelpTopic(
        id = id,
        group = group,
        groupTitle = group.name,
        title = title,
        caption = caption,
        tool = null,
        questions = questions.mapIndexed { index, (question, answer) -> ResolvedHelpQuestion("q$index", question, answer) },
    )
}
