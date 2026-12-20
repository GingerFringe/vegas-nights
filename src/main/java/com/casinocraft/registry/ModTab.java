package com.casinocraft.registry;

import com.casinocraft.CasinoCraft;
import com.casinocraft.GameType;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

public final class ModTab {
    private ModTab() {}

    public static void init() {
        CreativeModeTab tab = FabricItemGroup.builder()
                .icon(() -> new ItemStack(ModBlocks.ITEMS.get(GameType.SLOTS)))
                .title(Component.translatable("itemGroup.casinocraft"))
                .displayItems((params, output) -> {
                    for (GameType t : GameType.values()) output.accept(ModBlocks.ITEMS.get(t));
                    for (var item : ModItems.ALL) output.accept(item);
                })
                .build();
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, CasinoCraft.id("casinocraft"), tab);
    }
}
