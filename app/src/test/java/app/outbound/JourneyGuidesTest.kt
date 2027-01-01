package app.outbound

import org.junit.Assert.*
import org.junit.Test

class JourneyGuidesTest {
    @Test fun everyJourneyIsExplained() {
        for (p in Programs.all + Programs.all.filter(Programs::canPrepare).map(Programs::prepared)) {
            assertNotNull(p.id, JourneyGuides[p]); assertTrue(p.id, p.brief.isNotEmpty())
            for (s in p.stages) assertNotNull("${p.id}/${s.title}", Notes.of(p, s))
            val drawn = p.stages.mapNotNull { JourneyGuides.figure(p, it) }
            assertTrue(p.id, drawn.isNotEmpty()); assertEquals("${p.id} repeats a drawing", drawn.toSet().size, drawn.size)
        }
    }
    @Test fun preparingLeadsToFocus10AndKeepsTheRest() {
        assertFalse(listOf(Programs.exit, Programs.first, Programs.ten, Programs.twelve, Programs.walk, Programs.dailyBridge, Programs.target, Programs.signal.copy(id = "mine")).any(Programs::canPrepare))
        for (p in Programs.all.filter(Programs::canPrepare)) Programs.prepared(p).let {
            assertEquals(Focus.F10, Programs.focus(it.stages[1])); assertEquals(p.stages.drop(1), it.stages.drop(2)); assertEquals(p.id, it.id)
        }
    }
    @Test fun copiesInTheLabStayPlain() = Programs.signal.copy(id = "mine").let { assertNull(JourneyGuides[it]); assertTrue(JourneyGuides.terms(it).isEmpty()); assertNull(JourneyGuides.figure(it, it.stages[0])) }
}
