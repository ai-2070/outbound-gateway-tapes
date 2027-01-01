package app.outbound

import org.junit.Assert.*
import org.junit.Test

class MarksTest {
    private val all = Tapes.all.map { it.id }.toSet()

    @Test fun stoppingHalfWayKeepsThePlace() {
        val m = Marks.stopped(Mark(times = 2), 700, 2000, 5)
        assertEquals(Mark(700, 2000, 2, 5), m); assertEquals(700, m.resume)
    }
    @Test fun reachingTheEndCountsOnceAndStartsOver() {
        val m = Marks.stopped(Mark(700, 2000, 2, 5), 1950, 2000, 9)
        assertEquals(Mark(0, 2000, 3, 9), m); assertNull(m.resume)
    }
    @Test fun nothingToResumeAtTheVeryStartOrEndOrWithoutALength() {
        assertNull(Mark(5, 2000).resume); assertNull(Mark(1990, 2000).resume); assertFalse(Marks.over(0, 0))
    }
    @Test fun skippingToTheEndCountsButAnAccidentalStartDoesNot() {
        assertTrue(Marks.counts(5, true, 1810, 1810)); assertTrue(Marks.counts(5, false, 1800, 1810)); assertTrue(Marks.counts(5, true, 900, 1810)); assertTrue(Marks.counts(60, false, 60, 1810))
        assertFalse(Marks.counts(5, false, 5, 1810)); assertFalse(Marks.counts(99, true, 0, 0))
    }
    @Test fun fourFifthsCountAsHeardOnceAndKeepThePlace() {
        assertEquals(0, Marks.stopped(null, 1599, 2000, 1).times)
        val m = Marks.stopped(null, 1600, 2000, 1); assertEquals(1, m.times); assertEquals(1600, m.resume)
        assertNull(Marks.unfinished(mapOf("1-1" to m), all)); assertEquals("1-2", Marks.next(mapOf("1-1" to m), all)?.id)
        // Hearing the rest of it does not count again, but starting over does.
        assertEquals(1, Marks.stopped(Marks.playing(m, 1700, 2000, 2), 2000, 2000, 3).times)
        assertEquals(2, Marks.stopped(Marks.playing(m, 60, 2000, 2), 2000, 2000, 3).times)
    }
    @Test fun theCourseGoesOnFromTheTapeFinishedLast() {
        assertEquals("1-1", Marks.next(emptyMap(), all)?.id)
        val m = mapOf("3-2" to Mark(times = 1, last = 9), "1-1" to Mark(times = 1, last = 3))
        assertEquals("3-3", Marks.next(m, all)?.id)
        assertEquals("3-5", Marks.next(m, all - "3-3" - "3-4")?.id)
        assertEquals("1-2", Marks.next(mapOf("8-8" to Mark(times = 1, last = 9), "1-1" to Mark(times = 1, last = 3)), all)?.id)
        assertNull(Marks.next(all.associateWith { Mark(times = 1) }, all)); assertNull(Marks.next(emptyMap(), emptySet()))
    }
    @Test fun anUnfinishedTapeComesFirstUntilAnotherIsPlayed() {
        val half = Mark(700, 2000, 0, 5)
        assertEquals("2-1", Marks.unfinished(mapOf("2-1" to half), all)?.id)
        assertNull(Marks.unfinished(mapOf("2-1" to half, "2-2" to Mark(times = 1, last = 8)), all))
        assertNull(Marks.unfinished(mapOf("2-1" to half), all - "2-1"))
    }
    @Test fun backupsKeepTheNewerPlace() {
        val a = Data(marks = mapOf("1-1" to Mark(10, 20, 0, 1), "1-2" to Mark(times = 1, last = 9))); val b = Data(marks = mapOf("1-1" to Mark(times = 1, last = 4), "1-2" to Mark(last = 2), "1-3" to Mark(last = 1)))
        assertEquals(mapOf("1-1" to Mark(times = 1, last = 4), "1-2" to Mark(times = 1, last = 9), "1-3" to Mark(last = 1)), Backup.merge(a, b).marks)
        assertEquals(a, Store.json.decodeFromString(Data.serializer(), Store.json.encodeToString(Data.serializer(), a)))
    }
}
