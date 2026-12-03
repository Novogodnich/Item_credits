package ru.rootpoint.credits;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

public record Pos(int x, int y, int z, ResourceKey<Level> level) {
}
