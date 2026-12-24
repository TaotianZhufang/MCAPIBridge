package org.taskchou.mcapibridge.block;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;
import org.taskchou.mcapibridge.GameApi;

public final class DeviceItem extends BlockItem {
    private final String tooltip;

    public DeviceItem(Block block, String path) {
        super(block, GameApi.itemProperties(path));
        tooltip = "block.mcapibridge." + path + ".desc";
    }

    @Override
    // #if >=1.21.5
    public void appendHoverText(ItemStack stack, TooltipContext context,
            net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> lines,
            TooltipFlag flag) {
        super.appendHoverText(stack, context, display, lines, flag);
        lines.accept(Component.translatable(tooltip).withStyle(ChatFormatting.GRAY));
    }
    // #else
    public void appendHoverText(ItemStack stack,
            // #if >=1.20.5
            TooltipContext context,
            // #else
            net.minecraft.world.level.Level context,
            // #endif
            java.util.List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        lines.add(Component.translatable(tooltip).withStyle(ChatFormatting.GRAY));
    }
    // #endif
}
