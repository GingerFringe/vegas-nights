package com.casinocraft.game;

import com.casinocraft.config.CasinoConfig;
import com.casinocraft.entity.CasinoNpc;
import com.casinocraft.perm.Managers;
import com.casinocraft.shop.Shop;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Buying from shopkeeper NPCs. Prices come from the config, in dollars; shops take cash only. */
public final class ShopHandler extends GameHandler {
    private final Map<UUID, Integer> talkingTo = new HashMap<>();

    ShopHandler() {
        super(null);
    }

    void talk(ServerPlayer p, CasinoNpc npc) {
        talkingTo.put(p.getUUID(), npc.getId());
    }

    /** The shopkeeper the player is talking to, if still close enough. */
    CasinoNpc npc(ServerPlayer p) {
        Integer id = talkingTo.get(p.getUUID());
        if (id == null) return null;
        Entity e = p.level().getEntity(id);
        if (!(e instanceof CasinoNpc npc) || npc.shop() == null || npc.distanceToSqr(p) > 8 * 8) return null;
        return npc;
    }

    static long price(String item) {
        Long base = CasinoConfig.get().prices.get(item);
        if (base == null) return -1;
        return Math.round(base * CasinoConfig.get().general.shopPriceMultiplier);
    }

    static boolean open(Shop shop) {
        CasinoConfig.General g = CasinoConfig.get().general;
        return g.shopsEnabled && (shop != Shop.BLACK_MARKET || g.blackMarketEnabled);
    }

    static boolean allowed(ServerPlayer p, Shop shop) {
        var perm = CasinoConfig.get().permissions;
        if (Managers.isManager(p)) return true;
        return perm.playersCanShop && (shop != Shop.BLACK_MARKET || perm.playersCanBuyWeapons);
    }

    @Override
    public CompoundTag state(ServerPlayer p) {
        CompoundTag t = new CompoundTag();
        CasinoNpc npc = npc(p);
        if (npc == null) return t;
        Shop shop = npc.shop();
        t.putString("shop", shop.id());
        t.putString("title", shop.title);
        t.putBoolean("closed", !open(shop));
        t.putLong("cash", com.casinocraft.economy.Cash.value(p));
        ListTag offers = new ListTag();
        for (Shop.Offer o : shop.offers) {
            long price = price(o.item());
            Item item = item(o.item());
            if (price < 0 || item == null) continue;
            CompoundTag c = new CompoundTag();
            c.putString("id", o.item());
            c.putInt("count", o.count());
            c.putLong("price", price);
            offers.add(c);
        }
        t.put("offers", offers);
        return t;
    }

    private static Item item(String id) {
        Identifier rl = Identifier.tryParse(id);
        if (rl == null) return null;
        Item it = BuiltInRegistries.ITEM.getValue(rl);
        return it == Items.AIR ? null : it;
    }

    @Override
    public String action(ServerPlayer p, String action, CompoundTag args) {
        CasinoNpc npc = npc(p);
        if (npc == null) throw new GameError("You walked away from the shop");
        Shop shop = npc.shop();
        if (!"buy".equals(action)) throw new GameError("Unknown action");
        if (!open(shop)) throw new GameError("This shop is closed on this world");
        if (!allowed(p, shop)) throw new GameError("A casino manager has to let you buy here");
        String id = args.getStringOr("item", "");
        int times = Math.max(1, Math.min(args.getIntOr("times", 1), 64));
        Shop.Offer offer = null;
        for (Shop.Offer o : shop.offers) if (o.item().equals(id)) offer = o;
        Item item = item(id);
        long price = price(id);
        if (offer == null || item == null || price < 0) throw new GameError("That's not for sale here");
        long total = price * times;
        if (!com.casinocraft.economy.Cash.pay(p, total))
            throw new GameError("Not enough cash - trade credits for cash at a cashier or the bank");
        int left = offer.count() * times;
        int max = new ItemStack(item).getMaxStackSize();
        while (left > 0) {
            int k = Math.min(left, max);
            ItemStack stack = new ItemStack(item, k);
            if (!p.getInventory().add(stack) || !stack.isEmpty()) p.drop(stack, false);
            left -= k;
        }
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), com.casinocraft.registry.ModSounds.CASH, SoundSource.PLAYERS, 0.8f, 1.0f);
        String name = new ItemStack(item).getHoverName().getString();
        return "Bought " + (offer.count() * times > 1 ? offer.count() * times + " x " : "") + name + " for " + com.casinocraft.item.MoneyItem.dollars(total);
    }
}
