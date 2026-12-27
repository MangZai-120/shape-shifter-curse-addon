/*
 * Copyright (c) 2026 MangZai-120
 * This file is part of the "shape shifter curse addon" project.
 * SPDX-License-Identifier: LicenseRef-AGPLNC-1.0
 */
package net.jackcooper.shapeShifterCurseAddon.item;

import net.jackcooper.shapeShifterCurseAddon.util.EquippedTracker;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.World;
import net.onixary.shapeShifterCurseFabric.items.accessory.AccessoryItem;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Effects are handled by the form or its powers. Each accessory keeps its own settings and tooltip. */
class FormAccessoryItem extends AccessoryItem {
    record Line(String suffix, Formatting color) {}

    private final Line[] lines;
    private final boolean appendBaseTooltip;

    FormAccessoryItem(Formatting accent) {
        this(accent, Formatting.GRAY, Formatting.LIGHT_PURPLE);
    }

    FormAccessoryItem(Formatting accent, Formatting detail, Formatting exclusive) {
        this(new Settings().maxCount(1).fireproof(),
                new Line(".tooltip_1", accent),
                new Line(".tooltip_2", detail),
                new Line(".tooltip_exclusive", exclusive));
    }

    FormAccessoryItem(Settings settings, Line... lines) {
        this(settings, true, lines);
    }

    static FormAccessoryItem withoutBaseTooltip(Settings settings, Line... lines) {
        return new FormAccessoryItem(settings, false, lines);
    }

    private FormAccessoryItem(Settings settings, boolean appendBaseTooltip, Line[] lines) {
        super(settings);
        this.lines = lines;
        this.appendBaseTooltip = appendBaseTooltip;
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
        String key = getTranslationKey();
        for (Line line : lines) {
            tooltip.add(Text.translatable(key + line.suffix()).formatted(line.color()));
        }
        if (appendBaseTooltip) super.appendTooltip(stack, world, tooltip, context);
    }

    /** 两个金沙岚饰品各自传入跟踪器，不共享玩家打点。 */
    abstract static class Tracked extends FormAccessoryItem {
        private final EquippedTracker tracker;

        Tracked(Settings settings, EquippedTracker tracker, Line... lines) {
            super(settings, lines);
            this.tracker = tracker;
        }

        @Override
        public void accessoryTick(ItemStack stack, LivingEntity entity, SlotData slot) {
            tracker.markEquipped(entity);
        }

        @Override
        public void onEquip(ItemStack stack, LivingEntity entity, SlotData slot) {
            tracker.markEquipped(entity);
        }

        @Override
        public void onUnequip(ItemStack stack, LivingEntity entity, SlotData slot) {
            if (entity instanceof ServerPlayerEntity player) tracker.remove(player.getUuid());
        }
    }
}
