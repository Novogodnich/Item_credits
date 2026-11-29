package ru.rootpoint.credits;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.ChestBlockEntity;

import java.util.UUID;

public record Credit(UUID player, BlockPos chest, Item item, long deadline, ChestBlockEntity chestBlockEntity) {
}
