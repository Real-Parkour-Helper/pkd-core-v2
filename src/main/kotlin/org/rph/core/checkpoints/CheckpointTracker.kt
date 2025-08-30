package org.rph.core.checkpoints

import org.bukkit.Bukkit
import org.bukkit.Location
import org.bukkit.entity.Player
import java.util.UUID

class CheckpointTracker(
    checkpointLocations: List<Location>,
    players: List<Player>,
    private val allowSkipping: Boolean = false,
    private val onCheckpoint: (Player, Int) -> Unit,
    private val onFinished: (Player) -> Unit,
    private val tickPrecision: Int = 2
) {

    private var tickCounter = 0
    private val checkpointLocations = checkpointLocations.toMutableList()
    private val checkpointMap: MutableMap<UUID, Int> = mutableMapOf()

    init {
        for (player in players) {
            checkpointMap[player.uniqueId] = 0 // Initialize all players at checkpoint 0
        }
    }

    fun resetTickCounter() {
        tickCounter = 0
    }

    /**
     * Run the tick which check for checkpoint updates
     */
    fun tick() {
        if (++tickCounter % tickPrecision != 0) return

        for (player in Bukkit.getOnlinePlayers()) {
            val location = player.location
            val currentCheckpoint = checkpointMap[player.uniqueId] ?: throw IllegalStateException("Player not found in checkpoint map")

            val followingCheckpoints = if (currentCheckpoint + 1 < checkpointLocations.size) {
                checkpointLocations.subList(currentCheckpoint + 1, checkpointLocations.size)
            } else {
                emptyList()
            }

            if (!allowSkipping) {
                val nextCheckpoint = followingCheckpoints.firstOrNull() ?: continue
                if (location.distance(nextCheckpoint) < 2.5) {
                    checkpointMap[player.uniqueId] = currentCheckpoint + 1

                    if (followingCheckpoints.size == 1) {
                        onFinished(player)
                    } else {
                        onCheckpoint(player, currentCheckpoint + 1) // do something with this
                    }
                }
            } else {
                for ((index, nextCheckpoint) in followingCheckpoints.withIndex()) {
                    if (location.distance(nextCheckpoint) < 2.5) {
                        checkpointMap[player.uniqueId] = currentCheckpoint + index + 1

                        if (index == followingCheckpoints.size - 1) {
                            onFinished(player)
                        } else {
                            onCheckpoint(player, currentCheckpoint + index + 1) // do something with this
                        }
                        break // Only update to the first reachable checkpoint
                    }
                }
            }
        }
    }

    /**
     * Resets the player to their last checkpoint.
     */
    fun resetToCheckpoint(player: Player) {
        val currentCheckpoint = checkpointMap[player.uniqueId] ?: throw IllegalStateException("Player not found in checkpoint map")
        val location = checkpointLocations[currentCheckpoint].clone().add(0.5, 0.5, 0.5)
        player.teleport(location)
    }

    fun getCheckpoint(index: Int): Location? {
        return checkpointLocations.getOrNull(index)
    }

    fun setCheckpoint(index: Int, location: Location) {
        if (index < 0 || index >= checkpointLocations.size) return
        checkpointLocations[index] = location
    }

    fun getCheckpoint(p: Player): Int? = checkpointMap[p.uniqueId]
    fun hasFinished(p: Player)    = (checkpointMap[p.uniqueId] ?: -1) >= checkpointLocations.lastIndex
}