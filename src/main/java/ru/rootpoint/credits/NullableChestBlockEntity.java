package ru.rootpoint.credits;

import net.minecraft.world.level.block.entity.ChestBlockEntity;
import org.jspecify.annotations.Nullable;

public record NullableChestBlockEntity(boolean integrityCompromised, @Nullable ChestBlockEntity blockEntity) {
}
