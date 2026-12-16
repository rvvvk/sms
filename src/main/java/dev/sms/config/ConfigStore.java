package dev.sms.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Loads and saves the JSON config file. */
public final class ConfigStore {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private final Path file;

	public ConfigStore(Path file) {
		this.file = file;
	}

	/** A corrupt file is kept as .bak and replaced with defaults. */
	public SmsConfig load() throws IOException {
		SmsConfig config = null;
		if (Files.exists(file)) {
			try {
				config = GSON.fromJson(Files.readString(file), SmsConfig.class);
			} catch (JsonParseException | java.nio.charset.CharacterCodingException e) {
				config = null;
			}
			if (config == null) {
				Files.move(file, sibling(".bak"), StandardCopyOption.REPLACE_EXISTING);
			}
		}
		boolean missing = config == null;
		if (missing) config = new SmsConfig();
		if (config.sanitize() || missing) save(config);
		return config;
	}

	public void save(SmsConfig config) throws IOException {
		Files.createDirectories(file.toAbsolutePath().getParent());
		Path temp = sibling(".tmp");
		Files.writeString(temp, GSON.toJson(config));
		try {
			Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
		} catch (AtomicMoveNotSupportedException e) {
			Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
		}
	}

	private Path sibling(String suffix) {
		return file.resolveSibling(file.getFileName() + suffix);
	}
}
