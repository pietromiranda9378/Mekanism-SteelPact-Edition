package mekanism.common.steelpact;

import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * SteelPact Edition trimmer for Mekanism (1.20.1).
 *
 * Hides sci-fi / unrealistic equipment, teleportation, wireless QIO storage,
 * SPS/antimatter, and MekaSuit/Meka-Tool items from creative tabs and removes
 * their crafting recipes while keeping all core industrial processing, cables,
 * pipes, generators, reactors, Atomic Disassembler, and Digital Miner intact.
 */
public final class SteelPactTrim {

    public static final Set<String> HIDDEN_PATHS = Set.of(
        // MekaSuit & Meka-Tool
        "mekasuit_helmet",
        "mekasuit_bodyarmor",
        "mekasuit_pants",
        "mekasuit_boots",
        "meka_tool",
        "modification_station",
        "module_base",
        // Flight & sci-fi mobility
        "jetpack",
        "jetpack_armored",
        "free_runners",
        "free_runners_armored",
        "hdpe_elytra",
        // Teleporters & Quantum
        "portable_teleporter",
        "teleporter",
        "teleporter_frame",
        "teleportation_core",
        "quantum_entangloporter",
        // Wireless QIO storage (preserves FOB/territory logistics)
        "portable_qio_dashboard",
        "qio_drive_array",
        "qio_dashboard",
        "qio_importer",
        "qio_exporter",
        "qio_redstone_adapter",
        "qio_drive_base",
        "qio_drive_hyper_dense",
        "qio_drive_time_dilating",
        "qio_drive_supermassive",
        // Sci-fi weapons/gear/misc (hazmat replaced by HBM unified radiation/hazmat)
        "hazmat_mask",
        "hazmat_gown",
        "hazmat_pants",
        "hazmat_boots",
        "electric_bow",
        "flamethrower",
        "robit",
        "scuba_mask",
        "scuba_tank",
        // SPS & Antimatter
        "sps_casing",
        "sps_port",
        "supercharged_coil",
        "antiprotonic_nucleosynthesizer",
        "pellet_antimatter"
    );

    private SteelPactTrim() {
    }

    public static boolean isHiddenPath(String path) {
        if (path == null) {
            return false;
        }
        if (HIDDEN_PATHS.contains(path)) {
            return true;
        }
        return path.startsWith("module_") && path.endsWith("_unit");
    }

    public static boolean isHidden(ItemLike itemLike) {
        if (itemLike == null) {
            return false;
        }
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(itemLike.asItem());
        return id != null && "mekanism".equals(id.getNamespace()) && isHiddenPath(id.getPath());
    }
}
