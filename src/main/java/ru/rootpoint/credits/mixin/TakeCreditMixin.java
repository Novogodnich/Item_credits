package ru.rootpoint.credits.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.rootpoint.credits.*;

import java.util.HashSet;
import java.util.Set;

@Mixin(AbstractContainerMenu.class)
public class TakeCreditMixin {
    @Inject(method = "removed",at = @At("HEAD"))
    private void onMenuClosed(Player player, CallbackInfo ci) {
        if (player instanceof ServerPlayer && !player.level().isClientSide() && (Object) this instanceof ChestMenu chestMenu) {
            if (chestMenu.getContainer() instanceof ChestBlockEntity chestEntity) {
                BlockPos chestPos = chestEntity.getBlockPos();
                Pos pos = new Pos(chestPos.getX(), chestPos.getY(), chestPos.getZ(), player.level().dimension());

                if (Credits.containsChest(chestPos, player.level().dimension())) {
                    int totalItems = 0;
                    final Set<ItemStack> itemStacks = new HashSet<>();
                    for (int i = 0; i < chestEntity.getContainerSize(); i++) {
                        ItemStack stack = chestEntity.getItem(i);
                        if (!stack.isEmpty()) {
                            totalItems++;
                            itemStacks.add(stack);
                        }
                    }

                    boolean resume = true;

                    if (CreditsHandler.getCreditByChest(pos) != null) {
                        Credit credit = CreditsHandler.getCreditByChest(pos);
                        ItemStack stack = itemStacks.stream().filter(s -> s.getItem().equals(credit.getItem())).findFirst().orElse(null);
                        if (stack == null || stack.count() < 4) resume = false;
                        else {
                            stack.setCount(stack.getCount() - 3);
                            CreditsHandler.removeCredit(credit, player.level());
                            resume = false;
                        }
                    }
                    if (resume) {
                        if (totalItems == 1) {
                            Item item = null;
                            var iterator = chestEntity.iterator();
                            while (iterator.hasNext()) {
                                Item current = iterator.next().getItem();
                                if (current != Items.AIR) {
                                    item = current;
                                    break;
                                }
                            }
                            if (item == null) return;
                            CreditsHandler.add(new Credit(player.getUUID(), new Pos(chestPos.getX(), chestPos.getY(), chestPos.getZ(), player.level().dimension()), BuiltInRegistries.ITEM.getKey(item).toString(), System.currentTimeMillis() + 86_400_000, player.level().dimension().identifier().toString()), player.level());
                            ModStorage.get().pendingChests.remove(pos);
                            ModStorage.save();
                        }
                    }
                }
            }
        }
    }
}
