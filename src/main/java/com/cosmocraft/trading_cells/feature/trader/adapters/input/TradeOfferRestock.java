package com.cosmocraft.trading_cells.feature.trader.adapters.input;

import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;

/** Resets exhausted offers without changing prices, experience or other offer state. */
final class TradeOfferRestock {
    private TradeOfferRestock() {
    }

    static boolean resetUsedOffers(MerchantOffers offers) {
        boolean changed = false;
        for (MerchantOffer offer : offers) {
            if (offer.needsRestock()) {
                offer.resetUses();
                changed = true;
            }
        }
        return changed;
    }

}
