package ru.rootpoint.credits;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

public class CreditsHandler {
    protected static Set<Credit> credits() {
        return ModStorage.get().credits;
    }

    public static void add(Credit credit, Level level) {
        try {
            credits().add(credit);
            ModStorage.save();

            Set<ItemStack> itemStacks = new HashSet<>();
            for (ItemStack itemStack : credit.getChestEntity(level).blockEntity()) {
                itemStacks.add(itemStack);
            }

            ItemStack stack = itemStacks.stream().filter(s -> s.getItem().equals(credit.getItem())).findFirst().orElseThrow(() -> new IllegalArgumentException("Invalid chest item"));

            stack.setCount(stack.getCount() + 1);
        } catch (NullPointerException e) {
            Credits.LOGGER.error("Failed to add credit!", e);
        }
    }

    public static Credit getCreditByChest(Pos chest) {
        return credits().stream().filter(c -> c.chest().equals(chest)).findAny().orElse(null);
    }

    public static void removeCredit(Credit credit, Level server) {
        try {
            credits().remove(credit);
            ModStorage.get().pendingChests.remove(credit.chest());
            ModStorage.save();
            assert credit.getChestEntity(server).blockEntity().getLevel() != null;
            credit.getChestEntity(server).blockEntity().getLevel().removeBlock(new BlockPos(credit.chest().x(), credit.chest().y(), credit.chest().z()), false);
        } catch (NullPointerException e) {
            Credits.LOGGER.error("Could not remove credit", e);
        }
    }

    protected static void collect() {
        final Set<UUID> collected = new HashSet<>();
        final AtomicInteger tickCounter = new AtomicInteger();
        final Set<Pos> collectedBlocks = new HashSet<>();
        Map<UUID, Set<WitherBoss>> activeCollectors = new HashMap<>();
        ServerTickEvents.END_SERVER_TICK.register((MinecraftServer server) -> {
            tickCounter.getAndIncrement();

            if (tickCounter.get() >= 20) {
                tickCounter.set(0);

                final Set<Credit> toRemove = new HashSet<>();

                credits().stream().filter(c -> c.deadline() <= System.currentTimeMillis()).filter(c -> !collected.contains(c.player())).forEach(c -> {
                    ServerPlayer player = server.getPlayerList().getPlayer(c.player());
                    if (player == null) return;
                    player.sendSystemMessage(Component.literal("Did you think percentages were just numbers? No. Percentages are wings. And right now, they are spreading out above your head."));
                    final Set<WitherBoss> collectors = new HashSet<>();
                    for (short i = 0; i < 11; i++) {
                        WitherBoss collector = new WitherBoss(EntityTypes.WITHER, player.level());
                        collector.setPos(player.getX(), player.getY(), player.getZ());
                        player.level().addFreshEntity(collector);
                        collectors.add(collector);
                    }
                    activeCollectors.put(player.getUUID(), collectors);
                    collected.add(player.getUUID());
                    toRemove.add(c);
                });



                credits().stream().filter(c -> !collected.contains(c.player())).forEach(c -> {
                    try {
                        ServerPlayer player = server.getPlayerList().getPlayer(c.player());

                        final Set<WitherBoss> collectors = new HashSet<>();
                        if (c.getChestEntity(server.getLevel(ResourceKey.create(Registries.DIMENSION, Identifier.tryParse(c.dimension())))).integrityCompromised() || c.getChestEntity(server.getLevel(ResourceKey.create(Registries.DIMENSION, Identifier.tryParse(c.dimension())))).blockEntity().isRemoved()) {
                            toRemove.add(c);
                            for (short i = 0; i < 11; i++) {
                                WitherBoss collector = new WitherBoss(EntityTypes.WITHER, player.level());
                                collector.setPos(player.getX(), player.getY(), player.getZ());
                                player.level().addFreshEntity(collector);
                                collectors.add(collector);
                            }
                            collected.add(c.player());
                        }

                        activeCollectors.put(player.getUUID(), collectors);
                    } catch (NullPointerException e) {
                        if (c.player() == null) Credits.LOGGER.error("Player`s UUID is null!", e);
                        else if (server.getPlayerList().getPlayer(c.player()) == null) Credits.LOGGER.error("Player not found!", e);
                        if (!e.getMessage().startsWith("Cannot invoke \"net.minecraft.world.level.block.entity.ChestBlockEntity.isRemoved()\" because the return value of \"ru.rootpoint.credits.")) Credits.LOGGER.error("Could not collect!", e);
                    }
                });

                credits().removeAll(toRemove);
                if (!toRemove.isEmpty()) ModStorage.save();

                ModStorage.get().pendingChests.stream().filter(p -> !collectedBlocks.contains(p)).forEach(c -> {
                    try {
                        //Credits.LOGGER.info("Level: " + c.level());
                        BlockState state = server.getLevel(c.level()).getBlockState(new BlockPos(c.x(), c.y(), c.z()));
                        boolean kill = state.getBlock() != Blocks.CHEST;

                        if (kill) {
                            server.getLevel(c.level()).explode(null, c.x(), c.y(), c.z(), 20, true, Level.ExplosionInteraction.TNT);
                            collectedBlocks.add(c);
                        }
                    } catch (NullPointerException e) {
                        Credits.LOGGER.error("Could not explode! Level: " + c.level(), e);
                    }
                });

                activeCollectors.entrySet().removeIf(entry -> {
                    ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
                    if (player == null || !player.isAlive()) {
                        entry.getValue().forEach(Entity::discard);
                        return true;
                    }
                    return false;
                });

                collected.clear();
            }
        });
    }

}
