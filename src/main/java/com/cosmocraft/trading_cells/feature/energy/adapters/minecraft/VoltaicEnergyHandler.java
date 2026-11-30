package com.cosmocraft.trading_cells.feature.energy.adapters.minecraft;

import com.cosmocraft.trading_cells.feature.energy.adapters.api.StormChargeData;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import java.util.Objects;

/**
 * Transactional Energy.ITEM via ItemAccess.exchange(), not a detached copy of
 * the capability provider's ItemStack. Every commit and rollback follows the
 * owning inventory slot's NeoForge transaction journal.
 */
public final class VoltaicEnergyHandler implements EnergyHandler {
    private final ItemAccess access;

    public VoltaicEnergyHandler(ItemAccess access) {
        this.access = Objects.requireNonNull(access, "Item access");
    }

    private ItemStack current() {
        return access.getResource().toStack();
    }

    @Override
    public long getAmountAsLong() {
        return access.getAmount() == 1 ? StormChargeData.charge(current()) : 0;
    }

    @Override
    public long getCapacityAsLong() {
        return access.getAmount() == 1 ? StormChargeData.capacity(current()) : 0;
    }

    @Override
    public int insert(int maximum, TransactionContext transaction) {
        if (maximum <= 0 || access.getAmount() != 1) { return 0; }
        ItemStack replacement = current();
        int old = StormChargeData.charge(replacement);
        int moved = Math.min(maximum, StormChargeData.capacity(replacement) - old);
        return exchange(replacement, old + moved, moved, transaction);
    }

    @Override
    public int extract(int maximum, TransactionContext transaction) {
        if (maximum <= 0 || access.getAmount() != 1) { return 0; }
        ItemStack replacement = current();
        int old = StormChargeData.charge(replacement);
        int moved = Math.min(maximum, old);
        return exchange(replacement, old - moved, moved, transaction);
    }

    private int exchange(ItemStack replacement, int next, int moved, TransactionContext transaction) {
        if (moved <= 0) { return 0; }
        StormChargeData.setCharge(replacement, next);
        // Exchange atomically replaces the entire metadata-bearing resource.
        return access.exchange(ItemResource.of(replacement), 1, transaction) == 1
                ? moved : 0;
    }
}
