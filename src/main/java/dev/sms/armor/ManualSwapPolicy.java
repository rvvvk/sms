package dev.sms.armor;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.BooleanSupplier;

/** Decides whether SMS may replace armor the player put on themselves. */
public final class ManualSwapPolicy {
	public enum Permission { DENY, ASK, ALLOW }

	private final BooleanSupplier allowManual;
	private final Map<ArmorSlot, String> approvals = new EnumMap<>(ArmorSlot.class);

	public ManualSwapPolicy(BooleanSupplier allowManual) {
		this.allowManual = allowManual;
	}

	public Permission check(ArmorSlot slot, String currentKey) {
		if (!allowManual.getAsBoolean()) return Permission.DENY;
		return currentKey.equals(approvals.get(slot)) ? Permission.ALLOW : Permission.ASK;
	}

	/** Approval holds for this exact item. Wearing something else in the slot cancels it. */
	public void approve(ArmorSlot slot, String currentKey) {
		approvals.put(slot, currentKey);
	}

	/** Call when leaving a world. */
	public void clearApprovals() {
		approvals.clear();
	}
}
