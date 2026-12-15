package `in`.c1ph3rj.scanly.feature.library

import `in`.c1ph3rj.scanly.domain.model.DocumentKind
import org.junit.Assert.assertEquals
import org.junit.Test

class LibraryWideScopeTest {
    @Test
    fun everyScopeSurvivesItsKey() {
        val scopes = listOf(LibraryWideScope.All, LibraryWideScope.Unfiled, LibraryWideScope.Folder("a:b")) +
            DocumentKind.entries.map { LibraryWideScope.Kind(it) }

        scopes.forEach { assertEquals(it, LibraryWideScope.fromKey(it.toKey())) }
    }

    @Test
    fun unknownKeysFallBackToAllDocuments() {
        assertEquals(LibraryWideScope.All, LibraryWideScope.fromKey(""))
        assertEquals(LibraryWideScope.All, LibraryWideScope.fromKey("kind:nonsense"))
    }
}
