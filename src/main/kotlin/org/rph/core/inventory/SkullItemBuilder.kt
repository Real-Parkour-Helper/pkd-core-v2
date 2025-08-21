package org.rph.core.inventory

import com.mojang.authlib.GameProfile
import com.mojang.authlib.properties.Property
import org.bukkit.Material
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.meta.SkullMeta
import java.lang.reflect.Field
import java.util.Base64
import java.util.UUID

class SkullItemBuilder {
    private val item = ItemStack(Material.SKULL_ITEM, 1, 3.toShort())
    private val meta: SkullMeta = (item.itemMeta as? SkullMeta)
        ?: error("SkullMeta is null for SKULL_ITEM")

    /** Common ItemMeta helpers */
    fun name(displayName: String) = apply { meta.displayName = displayName }
    fun lore(vararg lines: String) = apply { meta.lore = lines.toList() }
    fun amount(n: Int) = apply { item.amount = n }

    /** Make a classic player-head (uses Mojang profile lookup in-game) */
    fun owner(playerName: String) = apply { meta.owner = playerName }

    /** Apply a custom skin from a base64-encoded texture payload */
    fun textureBase64(b64: String) = apply { setGameProfile(makeProfileWithTexture(b64)) }

    /** Apply a custom skin from a full textures.minecraft.net URL */
    fun textureUrl(url: String) = apply {
        val json = """{"textures":{"SKIN":{"url":"$url"}}}"""
        val b64 = Base64.getEncoder().encodeToString(json.toByteArray(Charsets.UTF_8))
        textureBase64(b64)
    }

    /** Apply a custom skin from just the hash part */
    fun textureHash(hash: String) = apply {
        textureUrl("http://textures.minecraft.net/texture/$hash")
    }

    fun build(): ItemStack {
        item.itemMeta = meta
        return item
    }

    // --- internals ---

    private fun makeProfileWithTexture(b64: String): GameProfile {
        val profile = GameProfile(UUID.randomUUID(), null)
        profile.properties.put("textures", Property("textures", b64))
        return profile
    }

    private fun setGameProfile(profile: GameProfile) {
        // SkullMeta in 1.8 stores a private 'profile' field
        val f: Field = meta.javaClass.getDeclaredField("profile")
        f.isAccessible = true
        f.set(meta, profile)
    }
}