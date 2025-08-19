import org.bukkit.Material
import org.rph.core.inventory.ItemBuilder
import org.rph.core.inventory.hotbar.HotbarAPI

fun main() {
    HotbarAPI.registerLayout("layout1") {
        slot(0) {
            state(0) {
                item = ItemBuilder(Material.DIAMOND_SWORD)
                    .name("Sword")
                    .lore("Sword lore fr")
                    .build()

                onClick = {
                    println("Clicked on Sword")
                    parent.setState(1)
                }
            }
            state(1) {
                item = ItemBuilder(Material.GOLD_SWORD)
                    .name("Gold Sword")
                    .lore("Gold Sword lore fr")
                    .build()

                onClick = {
                    println("Clicked on Gold Sword")
                    parent.setState(0)
                }
            }
        }

        // ...
    }
}