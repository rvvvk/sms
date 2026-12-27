package dev.sms.armor;

/** What the planner asks the executor to do. The planner never touches the inventory itself. */
public sealed interface Action {
	ArmorSlot slot();

	/** Put this inventory piece on. */
	record Equip(ArmorSlot slot, Piece piece) implements Action {}

	/** Give the slot back to the original item; a null key means the slot was empty. */
	record Restore(ArmorSlot slot, String originalKey) implements Action {}

	/** Replacing the player's own armor needs their confirmation first. */
	record AskPermission(ArmorSlot slot, Piece wanted, Piece current) implements Action {}

	/** Wanted a swap but the setting forbids touching the player's own armor. */
	record Blocked(ArmorSlot slot, Piece wanted, Piece current) implements Action {}
}
