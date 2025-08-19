package org.rph.core.inventory.hotbar

class HotbarSlot(
    private val parent: HotbarLayout
) {
    private val states = mutableMapOf<Int, HotbarSlotState>()
    private var currentStateIndex: Int = 0

    /**
     * Define a new slot state with the given index.
     */
    fun state(index: Int, block: HotbarSlotState.() -> Unit) {
        val state = HotbarSlotState(this, index).apply(block)
        states[index] = state
    }

    /**
     * Set the current state of the hotbar slot.
     */
    fun setState(index: Int) {
        if (states.containsKey(index)) {
            currentStateIndex = index
            parent.apply()
        } else {
            throw IllegalArgumentException("No hotbar state defined for index $index")
        }
    }

    /**
     * Get the current state of the hotbar slot.
     * Throws an exception if the current state does not exist.
     */
    fun getCurrentState(): HotbarSlotState {
        return states[currentStateIndex]
            ?: throw IllegalArgumentException("No hotbar state defined for index $currentStateIndex")
    }
}