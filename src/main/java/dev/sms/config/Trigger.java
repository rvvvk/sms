package dev.sms.config;

import java.util.Locale;
import java.util.Optional;

/** Conditions that can be switched on and off individually. */
public enum Trigger {
	DAMAGE, FALL, EXPLOSION, SOUL_SAND, POWDER_SNOW, WATER, LAVA, ELYTRA;

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	public static Optional<Trigger> byId(String id) {
		for (Trigger trigger : values()) {
			if (trigger.id().equals(id)) return Optional.of(trigger);
		}
		return Optional.empty();
	}
}
