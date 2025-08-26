package org.rph.core.inventory.hotbar

import com.comphenix.protocol.PacketType
import com.comphenix.protocol.ProtocolLibrary
import com.comphenix.protocol.events.ListenerPriority
import com.comphenix.protocol.events.PacketEvent
import com.comphenix.protocol.events.PacketAdapter
import com.comphenix.protocol.wrappers.EnumWrappers
import org.bukkit.Bukkit
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.player.PlayerJoinEvent
import org.bukkit.plugin.Plugin
import java.util.UUID

object HotbarAPI : Listener {
    private val registeredLayouts = mutableMapOf<String, HotbarLayout.() -> Unit>()
    private val activeLayouts = mutableMapOf<UUID, HotbarLayout>()

    private val heldSlots = mutableMapOf<UUID, Int>() // currently used slots by players
    private val lastClickTime = mutableMapOf<UUID, Long>() // to debounce
    private val DEBOUNCE_TIME = 50L

    /**
     * Register a hotbar layout with a unique name.
     * The layout can be applied later using the name.
     */
    fun registerLayout(name: String, layout: HotbarLayout.() -> Unit) {
        if (registeredLayouts.containsKey(name)) {
            throw IllegalArgumentException("Hotbar layout with name '$name' is already registered.")
        }
        registeredLayouts[name] = layout
    }

    /**
     * Apply a registered hotbar layout to a player.
     */
    fun applyLayout(player: Player, name: String) {
        val layout = registeredLayouts[name]
            ?: throw IllegalArgumentException("No hotbar layout registered with name '$name'.")

        val instance = HotbarLayout.new {
            this.player = player
            layout()
        }
        activeLayouts[player.uniqueId] = instance
        player.inventory.clear()
        instance.apply()
    }

    @EventHandler
    fun onPlayerJoin(event: PlayerJoinEvent) {
        // if this player had a layout applied, reapply it
        val player = event.player
        if (activeLayouts.containsKey(player.uniqueId)) {
            activeLayouts[player.uniqueId]?.apply()
        }
    }

    /**
     * Remove a hotbar layout from a player.
     * This will clear the player's hotbar.
     */
    fun removeLayout(player: Player) {
        activeLayouts.remove(player.uniqueId)
        for (i in 0..8) { // Clear the hotbar slots
            player.inventory.setItem(i, null)
        }
        player.updateInventory()
    }

    /**
     * Handle an interaction event for a player.
     */
    fun handleInteract(player: Player) {
        val currentTime = System.currentTimeMillis()
        val lastTime = lastClickTime[player.uniqueId] ?: 0L

        if (currentTime - lastTime < DEBOUNCE_TIME) {
            return
        }

        lastClickTime[player.uniqueId] = currentTime

        val slot = heldSlots[player.uniqueId] ?: player.inventory.heldItemSlot
        activeLayouts[player.uniqueId]?.getSlot(slot)?.getCurrentState()?.invokeClick(player)
    }

    /**
     * Register the hotbar api
     */
    fun register(plugin: Plugin) {
        Bukkit.getPluginManager().registerEvents(this, plugin)
        registerPacketListeners(plugin)
    }

    /**
     * Register the packet listeners
     */
    private fun registerPacketListeners(plugin: Plugin) {
        val manager = ProtocolLibrary.getProtocolManager()

        manager.addPacketListener(object :
            PacketAdapter(plugin, ListenerPriority.HIGHEST, PacketType.Play.Client.HELD_ITEM_SLOT) {
            override fun onPacketReceiving(event: PacketEvent) {
                val newSlot = event.packet.integers.read(0)
                heldSlots[event.player.uniqueId] = newSlot
            }
        })

        manager.addPacketListener(object : PacketAdapter(
            plugin, ListenerPriority.HIGHEST,
            PacketType.Play.Client.BLOCK_PLACE,
            PacketType.Play.Client.USE_ITEM,
            PacketType.Play.Client.ARM_ANIMATION
        ) {
            override fun onPacketReceiving(event: PacketEvent) {
                handleInteract(event.player)
            }
        })

        manager.addPacketListener(object : PacketAdapter(
            plugin, ListenerPriority.HIGHEST,
            PacketType.Play.Client.BLOCK_DIG
        ) {
            override fun onPacketReceiving(event: PacketEvent) {
                val player = event.player
                if (!activeLayouts.containsKey(player.uniqueId)) {
                    return
                }

                val digType = event.packet.playerDigTypes.read(0)
                if (digType == EnumWrappers.PlayerDigType.DROP_ITEM || digType == EnumWrappers.PlayerDigType.DROP_ALL_ITEMS) {
                    event.isCancelled = true
                    event.player.updateInventory()
                }
            }
        })

        manager.addPacketListener(object : PacketAdapter(
            plugin, ListenerPriority.HIGHEST,
            PacketType.Play.Client.WINDOW_CLICK
        ) {
            override fun onPacketReceiving(event: PacketEvent) {
                val player = event.player
                if (!activeLayouts.containsKey(player.uniqueId)) {
                    return
                }

                val slot = event.packet.integers.read(1) - 36
                val activeSlot = activeLayouts[player.uniqueId]?.getSlot(slot)
                if (slot < 0 || activeSlot == null) return

                val mode = event.packet.integers.read(3)

                val cancel = when (mode) {
                    0, 1, 2, 3, 4, 5, 6 -> true
                    else -> false
                }

                if (cancel) {
                    event.isCancelled = true
                    Bukkit.getScheduler().runTask(plugin) { player.updateInventory() }
                }
            }
        })
    }
}