package com.cosmocraft.trading_cells.feature.combat.adapters.input;

import com.cosmocraft.trading_cells.feature.combat.adapters.api.CombatEnchantments;
import com.cosmocraft.trading_cells.feature.combat.adapters.api.CombatHeadDrops;
import com.cosmocraft.trading_cells.feature.combat.domain.model.DecapitationRules;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

/** Adds at most one real vanilla or conventionally registered modded head per victim. */
public final class DecapitationLootAdapter {
    private DecapitationLootAdapter() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(DecapitationLootAdapter::onLivingDrops);
        NeoForge.EVENT_BUS.addListener(DecapitationLootAdapter::onTagsUpdated);
    }

    public static void onLivingDrops(LivingDropsEvent event) {
        if (!(event.getSource().getEntity() instanceof Player attacker)) {
            return;
        }
        ItemStack weapon = event.getSource().getWeaponItem();
        if (weapon == null || weapon.isEmpty()) {
            weapon = attacker.getMainHandItem();
        }
        int decapitation = CombatEnchantments.decapitationLevel(weapon, attacker.registryAccess());
        if (decapitation <= 0) {
            return;
        }

        LivingEntity victim = event.getEntity();
        ItemStack head = CombatHeadDrops.headFor(victim);
        if (head.isEmpty() || alreadyDropped(event, head.getItem())) {
            return;
        }

        int looting = CombatEnchantments.lootingLevel(weapon, attacker.registryAccess());
        double chance = victim.getType() == EntityTypes.WITHER_SKELETON
                ? DecapitationRules.supplementalNativeHeadChance(looting, decapitation)
                : DecapitationRules.decapitationHeadChance(decapitation);
        if (victim.getRandom().nextDouble() >= chance) {
            return;
        }

        event.getDrops().add(new ItemEntity(
                victim.level(),
                victim.getX(),
                victim.getY(),
                victim.getZ(),
                head
        ));
    }

    public static void onTagsUpdated(TagsUpdatedEvent.ServerDataLoad event) {
        CombatHeadDrops.invalidateCache();
    }

    public static ItemStack headFor(LivingEntity victim) { return CombatHeadDrops.headFor(victim); }

    private static boolean alreadyDropped(LivingDropsEvent event, Item head) {
        return event.getDrops().stream().anyMatch(drop -> drop.getItem().is(head));
    }
}
