package ru.rootpoint.credits;

import com.mojang.brigadier.Command;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.jetbrains.annotations.Contract;
import org.jspecify.annotations.NonNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Credits implements ModInitializer {
	public static final String MOD_ID = "credits";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		ModStorage.load();
		CommandRegistrationCallback.EVENT.register((dispatcher, _, _) -> dispatcher.register(
                Commands.literal("credit")
                        .executes(context -> {
                            context.getSource().sendSuccess(
                                    () -> {
                                        ServerPlayer player = context.getSource().getPlayer();
                                        if (player == null) {
                                            return Component.empty();
                                        }

                                        BlockPos blockPos = player.blockPosition().relative(player.getDirection());

                                        ModStorage.get().chests.add(new Pos(blockPos.getX(), blockPos.getY(), blockPos.getZ(), player.level().dimension()));
										ModStorage.get().pendingChests.add(new Pos(blockPos.getX(), blockPos.getY(), blockPos.getZ(), player.level().dimension()));
                                        ModStorage.save();
                                        spawnChest(player.level(), blockPos);

                                        return Component.keybind("You taken a credit");
                                    },
                                    false
                            );
                            return Command.SINGLE_SUCCESS;
                        })
        ));
		CreditsHandler.collect();
	}

	public static boolean containsChest(@NonNull BlockPos pos, ResourceKey<Level> level) {
		return ModStorage.get().chests.contains(new Pos(pos.getX(), pos.getY(), pos.getZ(), level));
	}

	public static void spawnChest(@NonNull ServerLevel level, BlockPos pos) {
		level.setBlock(pos, Blocks.CHEST.defaultBlockState(), Block.UPDATE_ALL);
	}

	@Contract("_ -> new")
	public static @NonNull Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
