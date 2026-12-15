package ru.lqdfire.ecanimations.animation.menu;

import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

public record WeightedItem(@NotNull ItemStack item, double weight) {}
