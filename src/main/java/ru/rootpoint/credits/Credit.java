package ru.rootpoint.credits;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import org.jspecify.annotations.NonNull;

import java.util.UUID;

public record Credit(UUID player, Pos chest, String itemId, long deadline, String dimension) {
    public Item getItem() {
        Identifier id = Identifier.tryParse(this.itemId);
        if (id == null) {
            return Items.AIR;
        }
        return BuiltInRegistries.ITEM.getValue(id);
    }

    public @NonNull NullableChestBlockEntity getChestEntity(Level level) {
        Identifier dimId = Identifier.tryParse(this.dimension);
        if (dimId == null) {
            Credits.LOGGER.warn("Null dimension");
            Credits.LOGGER.warn("Dimension: {}", this.dimension);
            return new NullableChestBlockEntity(true, null);
        }

        if (level == null) {
            Credits.LOGGER.warn("Null level");
            return new NullableChestBlockEntity(true, null);
        }

        BlockPos blockPos = new BlockPos(this.chest.x(), this.chest.y(), this.chest.z());

        if (!level.isLoaded(blockPos)) {
            Credits.LOGGER.warn("Level is not loaded");
            return new NullableChestBlockEntity(false, null);
        }

        if (level.getBlockEntity(blockPos) instanceof ChestBlockEntity chestEntity) {
            return new NullableChestBlockEntity(false, chestEntity);
        }
        return new NullableChestBlockEntity(true, null);
    }
}
