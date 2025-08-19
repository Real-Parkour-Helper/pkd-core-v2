package org.rph.core.inventory.hotbar

import org.bukkit.entity.Player

class HotbarLayout {
    lateinit var player: Player

    companion object {
        /**
         * Create a new HotbarLayout instance with a block to configure it.
         */
        fun new(block: HotbarLayout.() -> Unit): HotbarLayout {
            return HotbarLayout().apply(block)
        }
    }

    private val slots = mutableMapOf<Int, HotbarSlot>()

    /**
     * Define a new slot at the given index.
     */
    fun slot(index: Int, block: HotbarSlot.() -> Unit) {
        val slot = HotbarSlot(this).apply(block)
        slots[index] = slot
    }

    /**
     * Get the slot at the given index.
     * Throws an exception if the slot does not exist.
     */
    fun getSlot(index: Int): HotbarSlot {
        return slots[index] ?: throw IllegalArgumentException("No hotbar slot defined for index $index")
    }

    /**
     * Apply the layout
     */
    fun apply() {
        if (!::player.isInitialized) {
            throw IllegalStateException("Player is not initialized. Please set the player before applying the layout.")
        }

        for ((index, slot) in slots) {
            val state = slot.getCurrentState()
            player.inventory.setItem(index, state.item)
        }
        player.updateInventory()
    }
}