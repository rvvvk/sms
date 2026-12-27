package dev.sms.armor;

import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.ToDoubleFunction;

import static org.junit.jupiter.api.Assertions.*;

class ArmorPlannerTest {
	private final Ledger ledger = new Ledger();
	private final AtomicBoolean allowManual = new AtomicBoolean(false);
	private final ManualSwapPolicy policy = new ManualSwapPolicy(allowManual::get);

	private static Piece boots(String key, double durability, Object... enchants) {
		Map<String, Integer> map = new java.util.HashMap<>();
		for (int i = 0; i < enchants.length; i += 2) map.put((String) enchants[i], (Integer) enchants[i + 1]);
		return new Piece(key, ArmorSlot.FEET, map, durability, false);
	}

	private static ToDoubleFunction<Piece> enchant(String id) {
		return piece -> piece.level(id);
	}

	private static Need need(Priority priority, String enchant) {
		return new Need(enchant, priority, ArmorSlot.FEET, enchant(enchant));
	}

	private static Map<ArmorSlot, Piece> worn(Piece feet) {
		Map<ArmorSlot, Piece> map = new EnumMap<>(ArmorSlot.class);
		if (feet != null) map.put(ArmorSlot.FEET, feet);
		return map;
	}

	private List<Action> plan(Piece wornFeet, List<Piece> inventory, Need... needs) {
		return ArmorPlanner.plan(worn(wornFeet), inventory, List.of(needs), ledger, policy);
	}

	@Test
	void emptySlotIsFilled() {
		Piece soul = boots("soul", 1, "soul_speed", 3);
		assertEquals(List.of(new Action.Equip(ArmorSlot.FEET, soul)),
				plan(null, List.of(soul), need(Priority.ENVIRONMENT, "soul_speed")));
	}

	@Test
	void suitablePieceIsNotReplaced() {
		Piece wornBoots = boots("a", 1, "soul_speed", 3);
		assertTrue(plan(wornBoots, List.of(boots("b", 1, "soul_speed", 2)),
				need(Priority.ENVIRONMENT, "soul_speed")).isEmpty());
	}

	@Test
	void uselessCandidateIsNotEquipped() {
		assertTrue(plan(null, List.of(boots("plain", 1)), need(Priority.ENVIRONMENT, "soul_speed")).isEmpty());
	}

	@Test
	void manualArmorIsProtectedWhenSettingIsOff() {
		Piece mine = boots("mine", 1);
		Piece soul = boots("soul", 1, "soul_speed", 3);
		assertEquals(List.of(new Action.Blocked(ArmorSlot.FEET, soul, mine)),
				plan(mine, List.of(soul), need(Priority.ENVIRONMENT, "soul_speed")));
	}

	@Test
	void settingOnAsksThenApprovalAllowsUntilItemChanges() {
		allowManual.set(true);
		Piece mine = boots("mine", 1);
		Piece soul = boots("soul", 1, "soul_speed", 3);
		Need need = need(Priority.ENVIRONMENT, "soul_speed");
		assertEquals(List.of(new Action.AskPermission(ArmorSlot.FEET, soul, mine)), plan(mine, List.of(soul), need));
		policy.approve(ArmorSlot.FEET, "mine");
		assertEquals(List.of(new Action.Equip(ArmorSlot.FEET, soul)), plan(mine, List.of(soul), need));
		assertInstanceOf(Action.AskPermission.class,
				plan(boots("other", 1), List.of(soul), need).get(0));
		policy.approve(ArmorSlot.FEET, "mine");
		policy.clearApprovals();
		assertInstanceOf(Action.AskPermission.class, plan(mine, List.of(soul), need).get(0));
	}

	@Test
	void cursedManualArmorIsLeftAlone() {
		Piece cursed = new Piece("cursed", ArmorSlot.FEET, Map.of(), 1, true);
		allowManual.set(true);
		assertTrue(plan(cursed, List.of(boots("soul", 1, "soul_speed", 3)),
				need(Priority.ENVIRONMENT, "soul_speed")).isEmpty());
	}

	@Test
	void emergencyOutranksEnvironment() {
		Piece soul = boots("soul", 1, "soul_speed", 3);
		Piece blast = boots("blast", 1, "blast_protection", 1);
		List<Action> actions = plan(null, List.of(soul, blast),
				need(Priority.ENVIRONMENT, "soul_speed"), need(Priority.EMERGENCY, "blast_protection"));
		assertEquals(List.of(new Action.Equip(ArmorSlot.FEET, blast)), actions);
	}

	@Test
	void ownPieceIsReplacedByEmergencyPieceAndOriginalStaysRemembered() {
		Piece soul = boots("soul", 1, "soul_speed", 3);
		Piece blast = boots("blast", 1, "blast_protection", 1);
		ledger.recordSwap(ArmorSlot.FEET, "mine", "soul");
		List<Action> actions = plan(soul, List.of(blast),
				need(Priority.ENVIRONMENT, "soul_speed"), need(Priority.EMERGENCY, "blast_protection"));
		assertEquals(List.of(new Action.Equip(ArmorSlot.FEET, blast)), actions);
		ledger.recordSwap(ArmorSlot.FEET, "soul", "blast");
		assertEquals(new Ledger.Entry("mine", "blast"), ledger.entry(ArmorSlot.FEET));
	}

	@Test
	void noRestoreWhileAnotherTriggerStillNeedsTheSlot() {
		Piece soul = boots("soul", 1, "soul_speed", 3);
		ledger.recordSwap(ArmorSlot.FEET, "mine", "soul");
		assertTrue(plan(soul, List.of(), need(Priority.ENVIRONMENT, "soul_speed")).isEmpty());
		assertEquals(List.of(new Action.Restore(ArmorSlot.FEET, "mine")), plan(soul, List.of()));
	}

	@Test
	void restoreOfAnOriginallyEmptySlotHasNullKey() {
		Piece soul = boots("soul", 1, "soul_speed", 3);
		ledger.recordSwap(ArmorSlot.FEET, null, "soul");
		assertEquals(List.of(new Action.Restore(ArmorSlot.FEET, null)), plan(soul, List.of()));
	}

	@Test
	void manualChangeReleasesOwnershipSoNothingIsRestored() {
		ledger.recordSwap(ArmorSlot.FEET, "mine", "soul");
		Piece playerChoice = boots("player-choice", 1);
		assertEquals(List.of(ArmorSlot.FEET), ledger.reconcile(worn(playerChoice)));
		assertNull(ledger.entry(ArmorSlot.FEET));
		assertTrue(plan(playerChoice, List.of()).isEmpty());
	}

	@Test
	void swappingBackToTheOriginalClearsTheEntry() {
		ledger.recordSwap(ArmorSlot.FEET, "mine", "soul");
		ledger.recordSwap(ArmorSlot.FEET, "soul", "mine");
		assertNull(ledger.entry(ArmorSlot.FEET));
	}

	@Test
	void nearlyBrokenPiecesAreSkippedAndWornOnesRankLower() {
		Piece worn = boots("worn", 0.05, "protection", 4);
		Piece fresh = boots("fresh", 1.0, "protection", 4);
		Piece broken = boots("broken", 0.01, "protection", 4);
		Need need = need(Priority.DANGER, "protection");
		assertTrue(plan(null, List.of(broken), need).isEmpty());
		assertEquals(List.of(new Action.Equip(ArmorSlot.FEET, fresh)), plan(null, List.of(worn, fresh), need));
	}

	@Test
	void missingEverythingIsHandled() {
		assertTrue(ArmorPlanner.plan(Map.of(), List.of(), List.of(), ledger, policy).isEmpty());
		assertTrue(plan(null, List.of(), need(Priority.DANGER, "protection")).isEmpty());
	}
}
