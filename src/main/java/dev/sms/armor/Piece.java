package dev.sms.armor;

import java.util.Map;

/**
 * What the planner knows about one armor item. {@code key} identifies the item ignoring damage
 * (item type plus enchantments and other components), so two identical items share a key.
 * {@code durability} is the fraction left, 0 to 1.
 */
public record Piece(String key, ArmorSlot slot, Map<String, Integer> enchants,
		double durability, boolean bindingCurse) {
	public static final double NEARLY_BROKEN = 0.02;

	public Piece {
		enchants = Map.copyOf(enchants);
	}

	public int level(String enchantment) {
		return enchants.getOrDefault(enchantment, 0);
	}

	public boolean nearlyBroken() {
		return durability < NEARLY_BROKEN;
	}
}
