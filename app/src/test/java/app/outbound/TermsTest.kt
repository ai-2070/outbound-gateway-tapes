package app.outbound

import org.junit.Assert.*
import org.junit.Test

class TermsTest {
    @Test fun everyLinkLeadsSomewhere() {
        assertEquals(Terms.all.size, Terms.all.map { it.id }.toSet().size)
        for (t in Terms.all) {
            (t.tapes + t.also).forEach { assertNotNull("${t.id}: tape $it", Tapes[it]) }
            t.journeys.forEach { id -> assertTrue("${t.id}: journey $id", Programs.all.any { it.id == id }) }
            assertTrue(t.id, t.steps.size >= 2)
            assertTrue(t.id, t.pages.all { it in 0 until Terms.WORKBOOK_PAGES })
        }
    }

    @Test fun bridgeLinksLeadSomewhere() = Bridge.links.forEach { assertNotNull(it.first, Terms[it.second.second]) }

    @Test fun tapesShowWhatTheyTeach() {
        assertEquals("f10", Terms.inFull("1-2").first().id)
        assertEquals("map", Terms.inFull("2-6").first().id)
        assertEquals("leaving", Terms.inFull("3-6").first().id)
        assertEquals(1, Terms.inFull("3-2").count { it.figure == Figure.BAR })
        for (x in Tapes.all) { val f = Terms.inFull(x.id).mapNotNull { it.figure }; assertEquals(x.id, f.toSet().size, f.size) }
    }
}
