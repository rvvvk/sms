package dev.sms.armor;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Pure decision logic: given what is worn, carried and needed, say what to change. */
public final class ArmorPlanner {
	private static final double EPS = 1e-9;

	private ArmorPlanner() {}

	/**
	 * @param worn      armor currently worn; a missing slot is empty
	 * @param inventory armor in the inventory, not including worn pieces
	 * @param needs     everything active triggers currently want
	 */
	public static List<Action> plan(Map<ArmorSlot, Piece> worn, List<Piece> inventory,
			List<Need> needs, Ledger ledger, ManualSwapPolicy policy) {
		List<Action> actions = new ArrayList<>();
		for (ArmorSlot slot : ArmorSlot.values()) {
			planSlot(slot, worn.get(slot), inventory, needs, ledger, policy, actions);
		}
		return actions;
	}

	private static void planSlot(ArmorSlot slot, Piece current, List<Piece> inventory,
			List<Need> allNeeds, Ledger ledger, ManualSwapPolicy policy, List<Action> out) {
		List<Need> needs = allNeeds.stream().filter(need -> need.slot() == slot).toList();
		boolean owned = ledger.owns(slot, current);

		if (needs.isEmpty()) {
			if (owned) out.add(new Action.Restore(slot, ledger.entry(slot).originalKey()));
			return;
		}

		double[] currentScore = score(current, needs);
		Piece best = null;
		double[] bestScore = new double[Priority.values().length];
		for (Piece candidate : inventory) {
			if (candidate.slot() != slot || candidate.nearlyBroken()) continue;
			double[] candidateScore = score(candidate, needs);
			if (beats(candidateScore, bestScore)) {
				best = candidate;
				bestScore = candidateScore;
			}
		}
		if (best == null || !beats(bestScore, currentScore)) return;

		if (current == null || owned) {
			out.add(new Action.Equip(slot, best));
		} else if (!current.bindingCurse()) {
			switch (policy.check(slot, current.key())) {
				case ALLOW -> out.add(new Action.Equip(slot, best));
				case ASK -> out.add(new Action.AskPermission(slot, best, current));
				case DENY -> out.add(new Action.Blocked(slot, best, current));
			}
		}
	}

	/** One total per priority level; nearly worn-out pieces count for a little less. */
	private static double[] score(Piece piece, List<Need> needs) {
		double[] parts = new double[Priority.values().length];
		if (piece == null) return parts;
		double wear = 0.75 + 0.25 * piece.durability();
		for (Need need : needs) {
			parts[need.priority().ordinal()] += need.scorer().applyAsDouble(piece) * wear;
		}
		return parts;
	}

	/** Compares level by level, emergencies first. Ties are not improvements. */
	private static boolean beats(double[] a, double[] b) {
		for (int i = 0; i < a.length; i++) {
			if (a[i] > b[i] + EPS) return true;
			if (a[i] < b[i] - EPS) return false;
		}
		return false;
	}
}
