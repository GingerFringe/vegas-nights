package com.casinocraft.registry;

import com.casinocraft.CasinoCraft;
import com.casinocraft.GameType;
import com.casinocraft.block.GameBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

import java.util.EnumMap;
import java.util.Map;

public final class ModBlocks {
    private ModBlocks() {}

    public static final Map<GameType, GameBlock> BLOCKS = new EnumMap<>(GameType.class);
    public static final Map<GameType, Item> ITEMS = new EnumMap<>(GameType.class);

    /** Neon tube colors, in creative-tab order. */
    public static final String[] NEON_COLORS = {"pink", "red", "orange", "yellow", "green", "cyan", "blue", "purple", "white"};
    public static final Map<String, Block> NEON = new java.util.LinkedHashMap<>();
    public static Block GILDED_BLOCK, DANCE_FLOOR, CANNABIS_CROP, VELVET_ROPE, ELEVATOR, STORE_SIGN, VAULT_DOOR;
    public static net.minecraft.world.level.block.entity.BlockEntityType<com.casinocraft.block.StoreSignBlockEntity> STORE_SIGN_ENTITY;
    /** Decor blocks that have an item, in creative-tab order. */
    public static final java.util.List<Item> DECOR_ITEMS = new java.util.ArrayList<>();

    private static Block decor(String name, java.util.function.Function<BlockBehaviour.Properties, Block> f, BlockBehaviour.Properties props, boolean item) {
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, CasinoCraft.id(name));
        Block block = Registry.register(BuiltInRegistries.BLOCK, key, f.apply(props.setId(key)));
        if (item) {
            ResourceKey<Item> ikey = ResourceKey.create(Registries.ITEM, CasinoCraft.id(name));
            DECOR_ITEMS.add(Registry.register(BuiltInRegistries.ITEM, ikey, new BlockItem(block, new Item.Properties().setId(ikey).useBlockDescriptionPrefix())));
        }
        return block;
    }

    public static void init() {
        GILDED_BLOCK = decor("gilded_block", Block::new, BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).strength(3f, 6f)
                .sound(SoundType.METAL).requiresCorrectToolForDrops(), true);
        for (String c : NEON_COLORS) {
            NEON.put(c, decor("neon_" + c, Block::new, BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(0.6f)
                    .sound(SoundType.GLASS).lightLevel(st -> 15).emissiveRendering((st, l, pos) -> true), true));
        }
        VELVET_ROPE = decor("velvet_rope", com.casinocraft.block.VelvetRopeBlock::new, BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_RED).strength(-1.0f, 3600000.0f).noLootTable().noOcclusion().sound(SoundType.WOOL)
                .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK), true);
        ELEVATOR = decor("elevator", com.casinocraft.block.ElevatorBlock::new, BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL).strength(-1.0f, 3600000.0f).noLootTable().sound(SoundType.METAL).lightLevel(st -> 6)
                .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK), true);
        STORE_SIGN = decor("store_sign", com.casinocraft.block.StoreSignBlock::new, BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_BLACK).strength(-1.0f, 3600000.0f).noLootTable().noOcclusion().sound(SoundType.METAL).lightLevel(st -> 8)
                .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK), true);
        VAULT_DOOR = decor("vault_door", com.casinocraft.block.VaultDoorBlock::new, BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL).strength(-1.0f, 3600000.0f).noLootTable().sound(SoundType.METAL)
                .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK), true);
        STORE_SIGN_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, CasinoCraft.id("store_sign"),
                net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder.create(
                        com.casinocraft.block.StoreSignBlockEntity::new, STORE_SIGN).build());
        DANCE_FLOOR = decor("dance_floor", Block::new, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_MAGENTA).strength(1.5f)
                .sound(SoundType.GLASS).lightLevel(st -> 12).emissiveRendering((st, l, pos) -> true), true);
        if (!com.casinocraft.Edition.CLEAN) CANNABIS_CROP = decor("cannabis_crop", com.casinocraft.block.CannabisCropBlock::new, BlockBehaviour.Properties.of()
                .mapColor(MapColor.PLANT).noCollision().randomTicks().instabreak().sound(SoundType.CROP)
                .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY), false);
        for (GameType t : GameType.values()) {
            ResourceKey<net.minecraft.world.level.block.Block> key = ResourceKey.create(Registries.BLOCK, CasinoCraft.id(t.id()));
            BlockBehaviour.Properties props = BlockBehaviour.Properties.of()
                    .setId(key)
                    .mapColor(t.shape == GameType.Shape.TABLE ? MapColor.COLOR_GREEN : MapColor.COLOR_RED)
                    .strength(-1.0f, 3600000.0f) // casino games can't be broken (creative mode still can) or blown up
                    .noLootTable()
                    .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)
                    .sound(t.shape == GameType.Shape.MACHINE ? SoundType.METAL : SoundType.WOOD)
                    .noOcclusion()
                    .lightLevel(s -> t.shape == GameType.Shape.MACHINE ? 7 : t == GameType.BIG_SIX ? 5 : 0);
            GameBlock block = Registry.register(BuiltInRegistries.BLOCK, key, new GameBlock(t, props));
            BLOCKS.put(t, block);
            ResourceKey<Item> ikey = ResourceKey.create(Registries.ITEM, CasinoCraft.id(t.id()));
            Item item = Registry.register(BuiltInRegistries.ITEM, ikey,
                    new BlockItem(block, new Item.Properties().setId(ikey).useBlockDescriptionPrefix()));
            ITEMS.put(t, item);
        }
    }
}
