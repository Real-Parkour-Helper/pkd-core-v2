import org.junit.Test
import org.rph.core.checkpoints.TickTimer
import kotlin.test.assertEquals

class TimerTests {

    @Test
    fun `test tick timer conversion`() {
        val times = mapOf(
            1 to "00:00.050",
            2 to "00:00.100",
            20 to "00:01.000",
            20*60 to "01:00.000",
            20*60 + 3 to "01:00.150",
        )

        for ((ticks, string) in times) {
            val t = TickTimer()
            t.start()
            repeat(ticks) { t.tick() }
            assertEquals(t.getElapsedTimeString(), string)
        }
    }

}