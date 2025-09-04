package org.rph.core.checkpoints

class TickTimer {

    private var running = false
    private var elapsedTicks: Long = 0

    companion object {
        fun formatTicks(ticks: Long): String {
            if (ticks < 0) return "00:00.000" // Handle edge case of subtracting 1 from 0
            val totalSeconds = ticks / 20
            val minutes = totalSeconds / 60
            val seconds = totalSeconds % 60
            val milliseconds = (ticks % 20) * 50
            return String.format("%02d:%02d.%03d", minutes, seconds, milliseconds)
        }
    }

    /**
     * Starts the tick timer.
     */
    fun start() {
        running = true
    }

    /**
     * Stops the tick timer.
     */
    fun stop() {
        running = false
    }

    /**
     * Increments the tick counter by one.
     */
    fun tick() {
        if (!running) return
        elapsedTicks++
    }

    /**
     * Resets the tick counter to zero.
     */
    fun reset() {
        elapsedTicks = 0
    }

    /**
     * Returns the number of elapsed ticks since the last reset.
     */
    fun getElapsedTicks(): Long {
        return elapsedTicks
    }

    /**
     * Returns the elapsed time formatted as mm:ss.SSS
     */
    fun getElapsedTimeString(): String {
        return formatTicks(this.elapsedTicks)
    }

}