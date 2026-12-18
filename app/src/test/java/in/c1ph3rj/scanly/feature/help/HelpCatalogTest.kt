package `in`.c1ph3rj.scanly.feature.help

import `in`.c1ph3rj.scanly.R
import `in`.c1ph3rj.scanly.feature.tools.ToolActionId
import `in`.c1ph3rj.scanly.navigation.SettingsFaqDestination
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class HelpCatalogTest {
    private val values = listOf(File("src/main/res/values"), File("app/src/main/res/values")).first(File::isDirectory)
    private val help = readStrings(File(values, "strings_help.xml"))
    private val english = values.listFiles { file -> file.name.endsWith("strings.xml") || file.name.startsWith("strings_") }!!
        .map(::readStrings)
        .reduce { all, file -> all + file }
    private val resourceNames = R.string::class.java.fields.associate { it.getInt(null) to it.name }

    private fun text(id: Int): String = english[resourceNames.getValue(id)].orEmpty()

    @Test
    fun everyToolHasExactlyOneSectionWithContent() {
        ToolActionId.entries.forEach { tool ->
            assertEquals("$tool: sections", 1, HelpCatalog.topics.count { it.tool == tool })
            val topic = HelpCatalog.topicForToolId(tool.name)
            assertNotNull("$tool: no section for its route argument", topic)
            assertEquals(tool, topic!!.tool)
            assertTrue("$tool: caption", text(topic.captionRes!!).isNotBlank())
        }
    }

    @Test
    fun everySectionHasTitleQuestionsAndAnswers() {
        HelpCatalog.topics.forEach { topic ->
            assertTrue("${topic.id}: title", text(topic.titleRes).isNotBlank())
            assertTrue("${topic.id}: no questions", topic.questions.isNotEmpty())
            topic.questions.forEach { item ->
                assertEquals("help_${item.id}_question", resourceNames[item.questionRes])
                assertEquals("help_${item.id}_answer", resourceNames[item.answerRes])
                assertTrue("${item.id}: question", text(item.questionRes).isNotBlank())
                assertTrue("${item.id}: answer", text(item.answerRes).isNotBlank())
            }
        }
    }

    @Test
    fun idsAreUniqueAndEveryWrittenAnswerIsShown() {
        val topicIds = HelpCatalog.topics.map { it.id }
        assertEquals(topicIds.distinct(), topicIds)
        val questionIds = HelpCatalog.topics.flatMap { topic -> topic.questions.map { it.id } }
        assertEquals(questionIds.distinct(), questionIds)
        val written = help.keys.filter { it.endsWith("_answer") }.map { it.removePrefix("help_").removeSuffix("_answer") }
        assertEquals(written.toSet(), questionIds.toSet())
    }

    /** Steps must name buttons exactly as the app shows them. */
    @Test
    fun quotedLabelsExistInTheApp() {
        val labels = english.filterKeys { it !in help }.values.toSet() + labelsWithoutResource
        help.forEach { (name, text) ->
            Regex("“([^”]+)”").findAll(text).map { it.groupValues[1] }.forEach { label ->
                assertTrue("$name quotes “$label”, which is not a label in the app", label in labels)
            }
        }
    }

    @Test
    fun unknownOrMissingToolOpensPlainHelp() {
        assertNull(HelpCatalog.topicForToolId(null))
        assertNull(HelpCatalog.topicForToolId("NotATool"))
        assertEquals(0, initialHelpItemIndex(HelpCatalog.topics, null))
    }

    @Test
    fun listOpensAtTheFocusedSection() {
        // The rows HelpScreen builds: each group's heading, then its topics.
        val rows = HelpCatalog.topics.groupBy { it.group }
            .flatMap { (group, topics) -> listOf(group.name) + topics.map { it.id } }
        HelpCatalog.topics.forEach { topic ->
            val index = initialHelpItemIndex(HelpCatalog.topics, topic.id)
            val isFirstInGroup = HelpCatalog.topics.first { it.group == topic.group } == topic
            assertEquals(topic.id, rows[if (isFirstInGroup) index + 1 else index])
        }
    }

    @Test
    fun routeCarriesTheToolOnlyWhenThereIsOne() {
        assertEquals("settings/faq", SettingsFaqDestination.createRoute())
        assertEquals("settings/faq?toolId=PdfMerge", SettingsFaqDestination.createRoute(ToolActionId.PdfMerge.name))
    }

    private fun readStrings(file: File): Map<String, String> {
        val nodes = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).getElementsByTagName("string")
        return (0 until nodes.length).map { nodes.item(it) as Element }.associate { element ->
            element.getAttribute("name") to
                element.textContent.removeSurrounding("\"").replace("\\'", "'").replace("\\\"", "\"")
        }
    }

    private companion object {
        /** "AUTO" is drawn as is in the camera; "View all tools" is Home's link to the Tools tab. */
        val labelsWithoutResource = setOf("AUTO", "View all tools")
    }
}
