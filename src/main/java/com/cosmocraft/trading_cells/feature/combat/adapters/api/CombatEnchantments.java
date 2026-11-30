package com.cosmocraft.trading_cells.feature.combat.adapters.api;

import com.cosmocraft.trading_cells.platform.neoforge.diagnostics.BoundedFailureLog;
import com.cosmocraft.trading_cells.platform.neoforge.bootstrap.TradingCells;
import com.cosmocraft.trading_cells.platform.neoforge.item.StoredEnchantmentLookup;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import org.apache.commons.lang3.mutable.MutableFloat;

/** Public combat boundary used by every mob-farm family and global combat event. */
public final class CombatEnchantments {
    private static final BoundedFailureLog<Identifier> DAMAGE_FAILURES = new BoundedFailureLog<>(64);
    private static final double SMITE_DAMAGE_PER_LEVEL = 2.5D;
    public static final ResourceKey<Enchantment> WARRIOR_TOUCH = ResourceKey.create(
            Registries.ENCHANTMENT,
            Identifier.fromNamespaceAndPath(TradingCells.MOD_ID, "warrior_touch")
    );
    public static final ResourceKey<Enchantment> DECAPITATION = ResourceKey.create(
            Registries.ENCHANTMENT,
            Identifier.fromNamespaceAndPath(TradingCells.MOD_ID, "decapitation")
    );

    private CombatEnchantments() {
    }

    public static boolean protectsWeapon(ItemStack stack, HolderLookup.Provider registries) {
        return level(stack, registries, WARRIOR_TOUCH) > 0;
    }

    public static int decapitationLevel(ItemStack stack, HolderLookup.Provider registries) {
        return Math.max(0, level(stack, registries, DECAPITATION));
    }

    public static double effectiveDamageLevel(
            ItemStack stack,
            ServerLevel level,
            EntityType<?> targetType
    ) {
        int sharpness = level(stack, level.registryAccess(), Enchantments.SHARPNESS);
        double fallback = sharpnessEquivalentLevel(sharpness);
        if (stack.isEmpty()) {
            return fallback;
        }

        // Use the patched native visitor: NeoForge supplies the complete effective
        // enchantment set, including dynamic additions/removals. Never prefilter NBT.
        ItemStack attackerWeapon = stack.copy();
        List<DamageEnchantment> enchantments = new ArrayList<>();
        try {
            EnchantmentHelper.runIterationOnItem(stack,
                    (holder, amount) -> enchantments.add(new DamageEnchantment(holder, amount)));
        } catch (RuntimeException | LinkageError failure) {
            reportDamageFailure(targetType, failure);
            return fallback;
        }
        if (enchantments.isEmpty()) {
            return fallback;
        }

        Entity target = targetType.create(level, EntitySpawnReason.LOAD);
        Villager attacker = EntityTypes.VILLAGER.create(level, EntitySpawnReason.LOAD);
        if (target == null || attacker == null) {
            return fallback;
        }
        attacker.setItemSlot(EquipmentSlot.MAINHAND, attackerWeapon);
        try {
            // Same ordered effect calls as EnchantmentHelper.modifyDamage in 26.3.
            // Do not query enchantments again: dynamic event results are not a cache.
            var source = level.damageSources().mobAttack(attacker);
            var damage = new MutableFloat(1.0F);
            for (DamageEnchantment enchantment : enchantments) {
                enchantment.holder().value().modifyDamage(level, enchantment.level(), stack, target, source, damage);
            }
            double standardEffect = Math.max(0.0D, damage.floatValue() - 1.0D) / SMITE_DAMAGE_PER_LEVEL;
            return Double.isFinite(standardEffect) ? Math.max(fallback, standardEffect) : fallback;
        } catch (RuntimeException | LinkageError failure) {
            reportDamageFailure(targetType, failure);
            return fallback;
        }
    }

    private static void reportDamageFailure(EntityType<?> targetType, Throwable failure) {
        Identifier id = BuiltInRegistries.ENTITY_TYPE.getKey(targetType);
        DAMAGE_FAILURES.report(id, "Enchantment damage simulation failed for " + id
                + "; using sharpness fallback.", failure);
    }

    private record DamageEnchantment(Holder<Enchantment> holder, int level) { }

    public static int lootingLevel(ItemStack stack, HolderLookup.Provider registries) {
        return level(stack, registries, Enchantments.LOOTING);
    }

    public static int sweepingEdgeLevel(ItemStack stack, HolderLookup.Provider registries) {
        return level(stack, registries, Enchantments.SWEEPING_EDGE);
    }

    public static boolean isWarriorTouchStoredOnBook(ItemStack stack) {
        return StoredEnchantmentLookup.contains(stack, WARRIOR_TOUCH);
    }

    public static boolean isDecapitationStoredOnBook(ItemStack stack) {
        return StoredEnchantmentLookup.contains(stack, DECAPITATION);
    }


    private static double sharpnessEquivalentLevel(int sharpnessLevel) {
        if (sharpnessLevel <= 0) {
            return 0.0D;
        }
        return (1.0D + 0.5D * (sharpnessLevel - 1)) / SMITE_DAMAGE_PER_LEVEL;
    }

    private static int level(
            ItemStack stack,
            HolderLookup.Provider registries,
            ResourceKey<Enchantment> key
    ) {
        if (stack.isEmpty()) {
            return 0;
        }
        return registries.lookup(Registries.ENCHANTMENT)
                .flatMap(enchantments -> enchantments.get(key))
                .map(stack::getEnchantmentLevel)
                .orElse(0);
    }
}
