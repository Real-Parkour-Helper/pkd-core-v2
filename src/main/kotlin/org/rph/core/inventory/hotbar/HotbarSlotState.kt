package org.rph.core.inventory.hotbar

import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack

class HotbarSlotState(
    val parent: HotbarSlot,
    private val stateIndex: Int
) {
    lateinit var item: ItemStack
    lateinit var onClick: (Player) -> Unit

    fun invokeClick(player: Player) {
        if (::onClick.isInitialized) {
            onClick(player)
        } else {
            throw IllegalStateException("onClick function is not initialized for state index $stateIndex")
        }
    }
}