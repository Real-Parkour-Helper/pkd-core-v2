package org.rph.core.boost

import org.bukkit.Bukkit
import org.bukkit.entity.Player
import org.bukkit.event.Listener
import org.bukkit.plugin.java.JavaPlugin

object CooldownAPI : Listener {

    private lateinit var plugin: JavaPlugin
    private var tickTask: Int? = null
    private val cooldownTasks = mutableMapOf<Int, () -> Boolean>()

    fun startCooldownVisuals(player: Player, duration: Long, onCooldownEnd: () -> Unit): Int {
        val totalTicks = duration / 50
        var ticksLeft = totalTicks
        var hasEnded = false
        val uuid = player.uniqueId

        fun task(): Boolean {
            if (hasEnded) return true
            val p = Bukkit.getPlayer(uuid) ?: return false
            if (!p.isOnline) return false

            val secondsLeft = (ticksLeft / 20).toInt()
            val progress = ticksLeft.toFloat() / totalTicks

            p.level = secondsLeft
            p.exp = progress

            if (ticksLeft-- <= 0) {
                hasEnded = true
                p.level = 0
                p.exp = 0f
                onCooldownEnd()
                return true
            }

            return false
        }

        val nextKey = cooldownTasks.keys.size
        cooldownTasks[nextKey] = ::task

        startTickTaskIfNeeded()
        return nextKey
    }

    fun stopCooldown(key: Int) {
        cooldownTasks.remove(key)
    }

    fun register(plugin: JavaPlugin) {
        Bukkit.getPluginManager().registerEvents(this, plugin)
        this.plugin = plugin
    }

    private fun startTickTaskIfNeeded() {
        if (tickTask == null) {
            if (!::plugin.isInitialized) error("plugin not initialized in CooldownAPI!")
            tickTask = Bukkit.getScheduler().scheduleSyncRepeatingTask(plugin, {
                val done = mutableListOf<Int>()
                cooldownTasks.forEach { (idx, task) ->
                    if (task.invoke()) {
                        done.add(idx)
                    }
                }
                done.forEach { cooldownTasks.remove(it) }
            }, 0L, 1L)
        }
    }

}