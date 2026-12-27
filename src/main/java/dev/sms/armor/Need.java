package dev.sms.armor;

import java.util.function.ToDoubleFunction;

/** One trigger's wish for one slot. The scorer rates a piece; 0 or less means useless for this need. */
public record Need(String source, Priority priority, ArmorSlot slot, ToDoubleFunction<Piece> scorer) {
}
