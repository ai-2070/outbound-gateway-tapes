package app.outbound

import org.junit.Assert.*
import org.junit.Test

class JourneyGuidesTest {
    @Test fun everyJourneyIsExplained() {
        for (p in Programs.all) {
            assertNotNull(p.id, JourneyGuides[p]); assertTrue(p.id, p.brief.isNotEmpty())
            for (s in p.stages) assertNotNull("${p.id}/${s.title}", Notes.of(p, s))
            val drawn = p.stages.mapNotNull { JourneyGuides.figure(p, it) }
            assertTrue(p.id, drawn.isNotEmpty()); assertEquals("${p.id} repeats a drawing", drawn.toSet().size, drawn.size)
        }
    }
    @Test fun copiesInTheLabStayPlain() = Programs.signal.copy(id = "mine").let { assertNull(JourneyGuides[it]); assertTrue(JourneyGuides.terms(it).isEmpty()); assertNull(JourneyGuides.figure(it, it.stages[0])) }
}
