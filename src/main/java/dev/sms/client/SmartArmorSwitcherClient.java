package dev.sms.client;

import dev.sms.config.ConfigStore;
import dev.sms.config.SmsConfig;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

public final class SmartArmorSwitcherClient implements ClientModInitializer {
	private static final Logger LOGGER = LoggerFactory.getLogger("smartarmorswitcher");

	@Override
	public void onInitializeClient() {
		ConfigStore store = new ConfigStore(
				FabricLoader.getInstance().getConfigDir().resolve("smartarmorswitcher.json"));
		SmsConfig config;
		try {
			config = store.load();
		} catch (IOException e) {
			LOGGER.error("Could not read or write the config; using defaults", e);
			config = new SmsConfig();
		}
		SmsCommand command = new SmsCommand(config, store, LOGGER);
		ClientCommandRegistrationCallback.EVENT.register(
				(dispatcher, registryAccess) -> command.register(dispatcher));
	}
}
