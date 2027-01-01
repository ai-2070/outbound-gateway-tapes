package app.outbound

import org.junit.Assert.assertEquals
import org.junit.Test

class GetTapesTest {
    /** The names shown in the example folder have to be ones the app really finds. */
    @Test fun exampleFolderIsRecognised() {
        assertEquals("1-1", Tapes.match("Orientation.mp3")?.id); assertEquals("1-2", Tapes.match("Introduction to Focus 10.mp3")?.id); assertEquals("2-1", Tapes.match("Introduction to Focus 12.mp3")?.id)
        assertEquals(1, Tapes.wave("Gateway/Wave I/Wave I")); assertEquals(2, Tapes.wave("Gateway/Wave II/Introduction to Focus 12"))
    }
}
