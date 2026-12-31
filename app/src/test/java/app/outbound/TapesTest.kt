package app.outbound

import org.junit.Assert.*
import org.junit.Test

class TapesTest {
    @Test fun catalogueIsComplete() {
        assertEquals((1..8).flatMap { w -> (1..if (w == 8) 8 else 6).map { "$w-$it" } }, Tapes.all.map { it.id })
        for (t in Tapes.all) {
            assertEquals(t.title, t, Tapes.match(t.title + ".flac"))
            assertTrue(t.title, t.halves.isNotEmpty() && t.halves.all { it < Tapes.manualPages[t.wave - 1] * if (t.wave in Tapes.wholePages) 1 else 2 })
        }
    }

    @Test fun recognisesFilesAsTheyAreActuallyNamed() {
        fun id(n: String) = Tapes.match(n)?.id
        assertEquals("1-5", id("CD3 - 5 - Exploration, Sleep.flac"))
        assertEquals("4-4", id("CD2 - 4 - NVC I.flac"))
        assertEquals("4-5", id("CD3 - 5 - NVC II.flac"))
        assertEquals("4-6", id("CD3 - 6 - Compoint.flac"))
        assertEquals("6-5", id("CD3 - 5 - Movement to Locale 2 - Intro Focus 21.flac"))
        assertEquals("2-6", id("The Gateway Experience - Wave II - Threshold #6 - Living Body Map.flac"))
        assertEquals("1-4", id("The Gateway Experience - Wave I - Discovery #4 - Release & Recharge.flac"))
        assertEquals("7-4", id("Wave VII - 4 - Introduction to Focus 27.flac"))
        assertEquals("7-5", id("Voyager 5 - Retrieval.flac"))
        assertEquals("8-4", id("Wave VIII - 4 - Healing & Regeneration Center.flac"))
        assertEquals("8-2", id("02 Meeting With The Entry Director.flac"))
        assertNull(id("Catnapper.mp3"))
        assertEquals((1..8).toList(), Tapes.roman.map { Tapes.wave("/Gateway/Wave $it/Wave $it - Manual") })
    }

    @Test fun sortsAFolder() {
        val s = Shelves.sort(listOf(
            "/Wave V - Exploring Focus 15/CD1 - 1 - Exploring Intuition.flac" to "a",
            "/Wave V - Exploring Focus 15/CD2 - 3 - Exploring Intuition.flac" to "b",
            "/Wave V - Exploring Focus 15/My tones.mp3" to "c",
            "/HemiSync - Gateway Experience - Wave IV Adventure.pdf" to "p4",
            "/HemiSync - Gateway Experience - Wave I Discovery.pdf" to "p1",
            "/Wave IV/Notes for Wave IV.pdf" to "n4",
            "/CIA's Gateway Analysis and Assessment.pdf" to "cia",
            "/cover.jpg" to "x"))
        assertEquals(listOf("cia", "n4"), s.documents.map { it.uri })
        assertEquals(mapOf("5-3" to "a"), s.tapes.mapValues { it.value.uri })
        assertEquals(listOf("c"), s.others.map { it.uri })
        assertEquals(mapOf(4 to "p4", 1 to "p1"), s.manuals)
    }

    @Test fun everyTapeHasAGuideAndALevel() {
        for (t in Tapes.all) {
            val g = TapeGuides[t.id]
            assertNotNull("${t.title} guide", g)
            assertTrue(t.title, g!!.aim.isNotBlank() && g.steps.isNotBlank() && g.tip.isNotBlank())
            // The manual gives no level for The Absolute.
            if (t.id != "8-8") assertNotNull("${t.title} level", t.level)
        }
    }
}
