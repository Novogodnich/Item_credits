package ru.rootpoint.credits;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.item.ItemStack;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

public class CreditsHandler {
    private static final Set<Credit> credits = new HashSet<>();

    public static void add(Credit credit) {
        credits.add(credit);

        Set<ItemStack> itemStacks = new HashSet<>();
        for (ItemStack itemStack : credit.chestBlockEntity()) {
            itemStacks.add(itemStack);
        }

        ItemStack stack = itemStacks.stream().filter(s -> s.getItem().equals(credit.item())).findFirst().orElseThrow(() -> new IllegalArgumentException("Invalid chest item"));

        stack.setCount(stack.getCount() + 1);
    }

    public static Credit getCreditByChest(BlockPos chest) {
        return credits.stream().filter(c -> c.chest().equals(chest)).findAny().orElse(null);
    }

    public static void removeCredit(Credit credit) {
        credits.remove(credit);
        assert credit.chestBlockEntity().getLevel() != null;
        credit.chestBlockEntity().getLevel().removeBlock(credit.chest(), false);
    }

    protected static void collect() {
        final Set<UUID> collected = new HashSet<>();
        final AtomicInteger tickCounter = new AtomicInteger();
        Map<UUID, Set<WitherBoss>> activeCollectors = new HashMap<>();
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            tickCounter.getAndIncrement();

            if (tickCounter.get() >= 20) {
                tickCounter.set(0);

                final Set<Credit> toRemove = new HashSet<>();

                credits.stream().filter(c -> c.deadline() <= System.currentTimeMillis()).filter(c -> !collected.contains(c.player())).forEach(c -> {
                    ServerPlayer player = server.getPlayerList().getPlayer(c.player());
                    assert player != null;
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



                credits.stream().filter(c -> !collected.contains(c.player())).forEach(c -> {
                    ServerPlayer player = server.getPlayerList().getPlayer(c.player());
                    //BlockState state = c.chestBlockEntity().getLevel().getBlockState(c.chest());

                    final Set<WitherBoss> collectors = new HashSet<>();
                    //if (state.isAir() || state.getBlock() != Blocks.CHEST) {
                    if (c.chestBlockEntity().isRemoved()) {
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

                });

                credits.removeAll(toRemove);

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
