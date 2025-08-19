package org.rph.core.inventory

import org.bukkit.Material
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.meta.ItemMeta

class ItemBuilder(private val material: Material) {
    private val item = ItemStack(material)
    private val meta: ItemMeta = item.itemMeta ?: throw IllegalStateException("ItemMeta is null for $material")

    /**
     * Set the item name (display name) for the ItemStack.
     * Color codes can be used.
     */
    fun name(displayName: String): ItemBuilder {
        meta.displayName = displayName
        return this
    }

    /**
     * Set the item lore (description) for the ItemStack.
     */
    fun lore(vararg loreLines: String): ItemBuilder {
        meta.lore = loreLines.toList()
        return this
    }

    fun amount(amount: Int): ItemBuilder {
        item.amount = amount
        return this
    }

    /**
     * Set the durability of the ItemStack.
     * Durability can be used for items like dye to set color etc.
     */
    fun durability(durability: Short): ItemBuilder {
        item.durability = durability
        return this
    }

    /** Finalize and return your ItemStack */
    fun build(): ItemStack {
        item.itemMeta = meta
        return item
    }
}