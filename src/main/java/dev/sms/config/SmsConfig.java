package dev.sms.config;

import java.util.LinkedHashMap;
import java.util.Map;

/** User settings. Field initializers are the defaults for anything missing from the file. */
public final class SmsConfig {
	public static final int MIN_TIMEOUT = 1;
	public static final int MAX_TIMEOUT = 300;
	public static final int DEFAULT_TIMEOUT = 5;
	public static final int SCHEMA_VERSION = 1;

	int schemaVersion = SCHEMA_VERSION;
	int timeoutSeconds = DEFAULT_TIMEOUT;
	boolean allowManualUnequip = false;
	Map<String, Boolean> triggers = new LinkedHashMap<>();

	public int timeoutSeconds() {
		return timeoutSeconds;
	}

	public void setTimeoutSeconds(int seconds) {
		if (seconds < MIN_TIMEOUT || seconds > MAX_TIMEOUT) {
			throw new IllegalArgumentException("Timeout must be " + MIN_TIMEOUT + "-" + MAX_TIMEOUT);
		}
		timeoutSeconds = seconds;
	}

	public boolean allowManualUnequip() {
		return allowManualUnequip;
	}

	public void setAllowManualUnequip(boolean allow) {
		allowManualUnequip = allow;
	}

	public boolean isEnabled(Trigger trigger) {
		return triggers.getOrDefault(trigger.id(), true);
	}

	public void setEnabled(Trigger trigger, boolean enabled) {
		triggers.put(trigger.id(), enabled);
	}

	/** Repairs invalid or missing values. Returns true if anything changed. */
	boolean sanitize() {
		boolean changed = false;
		if (timeoutSeconds < MIN_TIMEOUT || timeoutSeconds > MAX_TIMEOUT) {
			timeoutSeconds = DEFAULT_TIMEOUT;
			changed = true;
		}
		if (triggers == null) {
			triggers = new LinkedHashMap<>();
			changed = true;
		}
		for (Trigger trigger : Trigger.values()) {
			if (triggers.get(trigger.id()) == null) {
				triggers.put(trigger.id(), true);
				changed = true;
			}
		}
		return changed;
	}
}
