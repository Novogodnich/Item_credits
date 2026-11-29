package ru.rootpoint.credits;

import com.mojang.brigadier.Command;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.jetbrains.annotations.Contract;
import org.jspecify.annotations.NonNull;
import java.util.HashSet;
import java.util.Set;

public class Credits implements ModInitializer {
	public static final String MOD_ID = "credits";
	private static final Set<BlockPos> chests = new HashSet<>();

	@Override
	public void onInitialize() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
			dispatcher.register(
					Commands.literal("credit")
							.executes(context -> {
								context.getSource().sendSuccess(
										() -> {
											ServerPlayer player = context.getSource().getPlayer();
											if (player == null) {
												return Component.empty();
											}

											BlockPos blockPos = player.blockPosition().relative(player.getDirection());

											chests.add(blockPos);
											spawnChest(player.level(), blockPos);

											return Component.keybind("You taken a credit");
										},
										false
								);
								return Command.SINGLE_SUCCESS;
							})
			);
		});
		CreditsHandler.collect();
	}

	public static boolean containsChest(BlockPos pos) {
		return chests.contains(pos);
	}

	public static void spawnChest(@NonNull ServerLevel level, BlockPos pos) {
		level.setBlock(pos, Blocks.CHEST.defaultBlockState(), Block.UPDATE_ALL);
	}

	@Contract("_ -> new")
	public static @NonNull Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
