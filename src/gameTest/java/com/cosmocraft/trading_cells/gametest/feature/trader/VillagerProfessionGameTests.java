package com.cosmocraft.trading_cells.gametest.feature.trader;

import com.cosmocraft.trading_cells.feature.trader.adapters.minecraft.VillagerPoiAdapter;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;

/** Exercises the shared serialized profession contract without relying on random offers. */
final class VillagerProfessionGameTests {
    private VillagerProfessionGameTests() {
    }

    static void verify(GameTestHelper helper) {
        CompoundTag transientCareer = villagerData("minecraft:farmer", 1, 0, 0);
        CompoundTag original = transientCareer.copy();
        helper.assertTrue(!VillagerPoiAdapter.refreshProfession(transientCareer, "minecraft:farmer"),
                "Identical profession is not a career change");
        helper.assertTrue(original.equals(transientCareer), "Existing offers remain unchanged");
        helper.assertTrue(VillagerPoiAdapter.refreshProfession(transientCareer, "minecraft:librarian"),
                "Untrained adult changes profession");
        helper.assertTrue(!transientCareer.contains("Offers"), "Changed profession invalidates old offers");
        helper.assertValueEqual(profession(transientCareer), "minecraft:librarian", "New profession stored");
        helper.assertValueEqual(transientCareer.getString("Unrelated").orElse(""), "preserve",
                "Unrelated entity data retained");

        for (CompoundTag locked : new CompoundTag[] {
                villagerData("minecraft:farmer", 1, 1, 0),
                villagerData("minecraft:farmer", 2, 0, 0)}) {
            CompoundTag before = locked.copy();
            helper.assertTrue(VillagerPoiAdapter.hasPersistentProfession(locked),
                    "XP and higher career level independently lock the profession");
            helper.assertTrue(!VillagerPoiAdapter.refreshProfession(locked, "minecraft:librarian"),
                    "Locked profession cannot change");
            helper.assertTrue(!VillagerPoiAdapter.clearTransientProfession(locked),
                    "Locked profession cannot be removed");
            helper.assertTrue(before.equals(locked), "Locked entity NBT remains identical");
        }

        CompoundTag baby = villagerData("minecraft:farmer", 1, 0, -1);
        helper.assertTrue(VillagerPoiAdapter.isBaby(baby), "Negative age identifies a baby");
        helper.assertTrue(!VillagerPoiAdapter.hasEmployedAdult(baby), "Baby cannot be employed");
        helper.assertTrue(VillagerPoiAdapter.refreshProfession(baby, "minecraft:librarian"),
                "Baby loses a transient career instead of acquiring the requested one");
        helper.assertValueEqual(profession(baby), "minecraft:none", "Baby remains unemployed");
        helper.assertTrue(!baby.contains("Offers"), "Baby's former offers removed");

        CompoundTag reset = villagerData("minecraft:farmer", 1, 0, 0);
        helper.assertTrue(VillagerPoiAdapter.hasEmployedAdult(reset), "Adult farmer is employed");
        helper.assertTrue(VillagerPoiAdapter.clearTransientProfession(reset), "Transient career cleared");
        helper.assertTrue(VillagerPoiAdapter.refreshProfession(reset, "minecraft:farmer"),
                "Same profession can be reassigned after clearing it");
        helper.assertTrue(!reset.contains("Offers"), "Reassignment does not restore stale offers");
        helper.assertValueEqual(profession(reset), "minecraft:farmer", "Reset restores career");

        CompoundTag missing = new CompoundTag();
        helper.assertTrue(!VillagerPoiAdapter.hasPersistentProfession(missing), "Missing career is unlocked");
        helper.assertTrue(!VillagerPoiAdapter.hasEmployedAdult(missing), "Missing career is not employed");
        helper.assertTrue(VillagerPoiAdapter.refreshProfession(missing, "minecraft:farmer"),
                "Missing career can be initialized");
        helper.assertValueEqual(missing.getCompound("VillagerData").orElseThrow().getInt("level").orElse(0),
                1, "Missing level defaults to one");
        helper.succeed();
    }

    private static CompoundTag villagerData(String profession, int level, int xp, int age) {
        CompoundTag data = new CompoundTag();
        CompoundTag career = new CompoundTag();
        career.putString("profession", profession);
        career.putInt("level", level);
        data.put("VillagerData", career);
        data.putInt("Xp", xp);
        data.putInt("Age", age);
        data.put("Offers", new CompoundTag());
        data.putString("Unrelated", "preserve");
        return data;
    }

    private static String profession(CompoundTag data) {
        return data.getCompound("VillagerData").orElseThrow().getString("profession").orElseThrow();
    }
}
