package dev.sms.armor;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Remembers which armor slots SMS changed, so only its own changes are ever undone. */
public final class Ledger {
	/** originalKey is null when the slot was empty before SMS touched it. */
	public record Entry(String originalKey, String equippedKey) {}

	private final Map<ArmorSlot, Entry> entries = new EnumMap<>(ArmorSlot.class);

	public Entry entry(ArmorSlot slot) {
		return entries.get(slot);
	}

	/** True only if the slot still holds exactly the piece SMS put there. */
	public boolean owns(ArmorSlot slot, Piece worn) {
		Entry entry = entries.get(slot);
		return entry != null && worn != null && entry.equippedKey().equals(worn.key());
	}

	/** Call after the server confirmed a swap. previousKey is null for an empty slot. */
	public void recordSwap(ArmorSlot slot, String previousKey, String newKey) {
		Entry existing = entries.get(slot);
		String original = existing != null ? existing.originalKey() : previousKey;
		if (Objects.equals(original, newKey)) {
			entries.remove(slot);
		} else {
			entries.put(slot, new Entry(original, newKey));
		}
	}

	/** Forget a slot, for example after a finished restore. */
	public void release(ArmorSlot slot) {
		entries.remove(slot);
	}

	/**
	 * Drops slots that no longer hold SMS's piece: the player or another mod changed them.
	 * Their choice stands, so nothing will be restored there. Returns the released slots.
	 */
	public List<ArmorSlot> reconcile(Map<ArmorSlot, Piece> worn) {
		List<ArmorSlot> released = new ArrayList<>();
		for (ArmorSlot slot : ArmorSlot.values()) {
			Entry entry = entries.get(slot);
			if (entry != null && !owns(slot, worn.get(slot))) {
				entries.remove(slot);
				released.add(slot);
			}
		}
		return released;
	}

	public void clear() {
		entries.clear();
	}
}
