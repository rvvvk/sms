package dev.sms.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ConfigStoreTest {
	@TempDir Path dir;

	private Path file() {
		return dir.resolve("sms.json");
	}

	@Test
	void missingFileCreatesDefaults() throws IOException {
		SmsConfig config = new ConfigStore(file()).load();
		assertEquals(5, config.timeoutSeconds());
		assertFalse(config.allowManualUnequip());
		for (Trigger trigger : Trigger.values()) assertTrue(config.isEnabled(trigger));
		assertTrue(Files.exists(file()));
	}

	@Test
	void settingsSurviveReload() throws IOException {
		ConfigStore store = new ConfigStore(file());
		SmsConfig config = store.load();
		config.setTimeoutSeconds(30);
		config.setAllowManualUnequip(true);
		config.setEnabled(Trigger.LAVA, false);
		store.save(config);
		SmsConfig reloaded = store.load();
		assertEquals(30, reloaded.timeoutSeconds());
		assertTrue(reloaded.allowManualUnequip());
		assertFalse(reloaded.isEnabled(Trigger.LAVA));
	}

	@Test
	void corruptFileIsBackedUp() throws IOException {
		Files.writeString(file(), "{not json");
		assertEquals(5, new ConfigStore(file()).load().timeoutSeconds());
		assertEquals("{not json", Files.readString(dir.resolve("sms.json.bak")));
	}

	@Test
	void emptyFileGivesDefaults() throws IOException {
		Files.writeString(file(), "");
		assertEquals(5, new ConfigStore(file()).load().timeoutSeconds());
	}

	@Test
	void invalidAndMissingValuesAreRepaired() throws IOException {
		Files.writeString(file(), "{\"timeoutSeconds\":-4,\"triggers\":{\"water\":false,\"lava\":null},\"future\":1}");
		SmsConfig config = new ConfigStore(file()).load();
		assertEquals(5, config.timeoutSeconds());
		assertFalse(config.isEnabled(Trigger.WATER));
		assertTrue(config.isEnabled(Trigger.LAVA));
	}

	@Test
	void unchangedFileIsNotRewritten() throws IOException {
		ConfigStore store = new ConfigStore(file());
		store.load();
		var before = java.nio.file.attribute.FileTime.fromMillis(1000);
		Files.setLastModifiedTime(file(), before);
		store.load();
		assertEquals(before, Files.getLastModifiedTime(file()));
	}

	@Test
	void rejectsOutOfRangeTimeout() {
		SmsConfig config = new SmsConfig();
		assertThrows(IllegalArgumentException.class, () -> config.setTimeoutSeconds(0));
		assertThrows(IllegalArgumentException.class, () -> config.setTimeoutSeconds(301));
	}
}
