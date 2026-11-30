package com.cosmocraft.trading_cells.feature.energy.adapters.api;

import com.cosmocraft.trading_cells.feature.energy.adapters.minecraft.VoltaicCapacitorItem;
import com.cosmocraft.trading_cells.feature.energy.domain.model.StormChargeRules;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/**
 * Single authoritative FE value for the existing Voltaic Capacitor.
 * The old StormCharge component is read-only fallback for existing worlds.
 * Every write migrates it to TradingCellsFE while retaining other custom data.
 * Existing callers use charge()/setCharge() as compatibility facades, but
 * the stored units and the weapon/charger contract are now Forge Energy.
 */
public final class StormChargeData {
    private static final String FE = "TradingCellsFE";
    private static final String LEGACY = "TradingCellsStormCharge";
    private static final String ENERGY_VERSION = "TradingCellsFEVersion";
    private static final int CURRENT_ENERGY_VERSION = 2;

    private StormChargeData() { }

    public static int charge(ItemStack battery) {
        int capacity = capacity(battery);
        if (capacity == 0) {
            return 0;
        }
        var tag = battery.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        int amount = tag.contains(FE) ? tag.getIntOr(FE, 0) : tag.getIntOr(LEGACY, 0);
        // Old 256-unit capacitors were fully charged at 256 FE. Convert
        // both historical FE and storm-charge formats to the x4 scale
        // ONCE, on read; the first transactional write stores version 2.
        if (tag.getIntOr(ENERGY_VERSION, 0) < CURRENT_ENERGY_VERSION) {
            return StormChargeRules.clamp(amount, StormChargeRules.LEGACY_CAPACITY)
                    * StormChargeRules.FE_PER_USE;
        }
        return StormChargeRules.clamp(amount, capacity);
    }

    public static int capacity(ItemStack battery) {
        return battery.getItem() instanceof VoltaicCapacitorItem item ? item.capacity() : 0;
    }

    public static void setCharge(ItemStack battery, int charge) {
        int capacity = capacity(battery);
        if (capacity == 0) {
            return;
        }
        var tag = battery.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        tag.putInt(FE, StormChargeRules.clamp(charge, capacity));
        tag.putInt(ENERGY_VERSION, CURRENT_ENERGY_VERSION);
        tag.remove(LEGACY);
        battery.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    /** Transactional NeoForge item energy extraction, including weapon use. */
    public static boolean consumeFE(ItemStack battery, int required) {
        if (capacity(battery) == 0 || required < 0 || charge(battery) < required) {
            return false;
        }
        if (required == 0) { return true; }
        // ItemAccess.forStack has an isolated transaction-owned one-slot
        // wrapper; commit its updated resource back to the caller's stack.
        var access = ItemAccess.forStack(battery);
        var handler = access.getCapability(Capabilities.Energy.ITEM);
        if (handler == null) { return false; }
        try (var transaction = Transaction.openRoot()) {
            if (handler.extract(required, transaction) != required) { return false; }
            transaction.commit();
        }
        setCharge(battery, charge(access.getResource().toStack()));
        return true;
    }
}
