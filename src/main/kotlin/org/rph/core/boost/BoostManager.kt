package org.rph.core.boost

import com.comphenix.protocol.PacketType
import com.comphenix.protocol.ProtocolLibrary
import com.comphenix.protocol.events.PacketContainer
import org.bukkit.Bukkit
import org.bukkit.entity.Player
import java.util.UUID
import kotlin.math.*

class BoostManager(
    private val uuid: UUID,
    private val cooldownProvider: () -> Int
) {

    private var lastBoostTime: Long = 0L
    private var cooldownTask: Int = -1

    fun tryBoost(onSuccess: () -> Unit, onCooldownEnd: () -> Unit, onFail: (secondsLeft: Int) -> Unit) {
        val player = this.getPlayer() ?: return

        val now = System.currentTimeMillis()
        val cooldown = cooldownProvider() * 1000L
        val remaining = (lastBoostTime + cooldown) - now

        if (remaining > 0) {
            onFail(floor(remaining / 1000.0).toInt())
            return
        }

        applyBoost(player)
        onSuccess()
        lastBoostTime = now
        cooldownTask = CooldownAPI.startCooldownVisuals(player, cooldown) {
            lastBoostTime = 0L
            onCooldownEnd()
        }
    }

    fun stopCooldown() {
        if (cooldownTask == -1) return
        CooldownAPI.stopCooldown(cooldownTask)
        cooldownTask = -1
        getPlayer()?.exp = 0f
        getPlayer()?.level = 0
        lastBoostTime = 0L
    }

    private fun applyBoost(player: Player) {
        val magnitude = 12000
        val yaw = player.location.yaw
        val pitch = player.location.pitch

        val yawRad = Math.toRadians(yaw.toDouble())
        val pitchRad = Math.toRadians(pitch.toDouble())

        var x = -cos(pitchRad) * sin(yawRad)
        var y = -sin(pitchRad)
        var z = cos(pitchRad) * cos(yawRad)

        val length = sqrt(x * x + y * y + z * z)
        x /= length
        y /= length
        z /= length

        val packet = PacketContainer(PacketType.Play.Server.ENTITY_VELOCITY)
        packet.integers
            .write(0, player.entityId)
            .write(1, (x * magnitude).toInt())
            .write(2, (y * magnitude).toInt())
            .write(3, (z * magnitude).toInt())

        try {
            ProtocolLibrary.getProtocolManager().sendServerPacket(player, packet)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun getPlayer(): Player? = Bukkit.getPlayer(uuid)

}