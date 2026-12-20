package com.casinocraft.registry;

import com.casinocraft.CasinoCraft;
import com.casinocraft.entity.CasinoNpc;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public final class ModEntities {
    private ModEntities() {}

    public static final ResourceKey<EntityType<?>> NPC_KEY = ResourceKey.create(Registries.ENTITY_TYPE, CasinoCraft.id("casino_npc"));

    public static final EntityType<CasinoNpc> NPC = Registry.register(BuiltInRegistries.ENTITY_TYPE, NPC_KEY,
            EntityType.Builder.<CasinoNpc>of(CasinoNpc::new, MobCategory.MISC)
                    .sized(0.6f, 1.8f)
                    .eyeHeight(1.62f)
                    .clientTrackingRange(5)
                    .fireImmune()
                    .noLootTable()
                    .build(NPC_KEY));

    public static final ResourceKey<EntityType<?>> CAR_KEY = ResourceKey.create(Registries.ENTITY_TYPE, CasinoCraft.id("car"));

    public static final EntityType<com.casinocraft.entity.CarEntity> CAR = Registry.register(BuiltInRegistries.ENTITY_TYPE, CAR_KEY,
            EntityType.Builder.<com.casinocraft.entity.CarEntity>of(com.casinocraft.entity.CarEntity::new, MobCategory.MISC)
                    .sized(2.1f, 1.6f)
                    .eyeHeight(1.0f)
                    .clientTrackingRange(6)
                    .fireImmune()
                    .noLootTable()
                    .build(CAR_KEY));

    public static final ResourceKey<EntityType<?>> JOSE_KEY = ResourceKey.create(Registries.ENTITY_TYPE, CasinoCraft.id("jose"));
    public static final EntityType<com.casinocraft.boss.JoseEntity> JOSE = Registry.register(BuiltInRegistries.ENTITY_TYPE, JOSE_KEY,
            EntityType.Builder.<com.casinocraft.boss.JoseEntity>of(com.casinocraft.boss.JoseEntity::new, MobCategory.MONSTER)
                    .sized(0.6f, 1.95f).eyeHeight(1.62f).clientTrackingRange(10).noLootTable().build(JOSE_KEY));

    public static final ResourceKey<EntityType<?>> GOON_KEY = ResourceKey.create(Registries.ENTITY_TYPE, CasinoCraft.id("goon"));
    public static final EntityType<com.casinocraft.boss.GoonEntity> GOON = Registry.register(BuiltInRegistries.ENTITY_TYPE, GOON_KEY,
            EntityType.Builder.<com.casinocraft.boss.GoonEntity>of(com.casinocraft.boss.GoonEntity::new, MobCategory.MONSTER)
                    .sized(0.6f, 1.95f).eyeHeight(1.62f).clientTrackingRange(10).noLootTable().build(GOON_KEY));

    public static void init() {
        FabricDefaultAttributeRegistry.register(JOSE, com.casinocraft.boss.JoseEntity.attributes());
        FabricDefaultAttributeRegistry.register(GOON, com.casinocraft.boss.GoonEntity.attributes());
        FabricDefaultAttributeRegistry.register(NPC, CasinoNpc.attributes());
        FabricDefaultAttributeRegistry.register(CAR, com.casinocraft.entity.CarEntity.attributes());
    }
}
