package com.cosmocraft.trading_cells.platform.neoforge.machine;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.HashSet;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Immutable, read-only projection for multiblock viewers. No world mutation or REI dependency. */
public record MultiblockBlueprint(Component title, int width, int depth, int height,
                                  List<Placement> placements) {
    public record Placement(int x, int y, int z, Item item, boolean air, BlockState state) {
        public Placement(int x, int y, int z, Item item, boolean air) {
            this(x, y, z, item, air, item instanceof BlockItem block
                    ? block.getBlock().defaultBlockState() : Blocks.AIR.defaultBlockState());
        }
    }

    public MultiblockBlueprint {
        if (width < 1 || depth < 1 || height < 1) {
            throw new IllegalArgumentException("Invalid blueprint dimensions");
        }
        placements = List.copyOf(placements);
        var occupied = new HashSet<Integer>();
        for (var p : placements) {
            if (p.x() < 0 || p.x() >= width || p.y() < 0 || p.y() >= height
                    || p.z() < 0 || p.z() >= depth || p.air() != (p.item() == Items.AIR)
                    || !occupied.add((p.y() * depth + p.z()) * width + p.x())) {
                throw new IllegalArgumentException("Invalid blueprint cell");
            }
        }
    }

    public List<Cell> layer(int y) {
        if (y < 0 || y >= height) {
            throw new IllegalArgumentException("Invalid blueprint layer");
        }
        var cells = new ArrayList<Cell>(width * depth);
        for (int i = 0; i < width * depth; i++) {
            cells.add(new Cell(ItemStack.EMPTY, false));
        }
        for (var p : placements) {
            if (p.y() == y) {
                cells.set(p.z() * width + p.x(), new Cell(
                        p.air() ? ItemStack.EMPTY : new ItemStack(p.item()), p.air()));
            }
        }
        return List.copyOf(cells);
    }

    public List<ItemStack> materials() {
        var counts = new LinkedHashMap<Item, Integer>();
        for (var p : placements) {
            if (!p.air()) {
                counts.merge(p.item(), 1, Integer::sum);
            }
        }
        return counts.entrySet().stream().map(e -> new ItemStack(e.getKey(), e.getValue())).toList();
    }

    public record Cell(ItemStack stack, boolean air) {}
}
