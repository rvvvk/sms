package dev.sms.client;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import dev.sms.config.ConfigStore;
import dev.sms.config.SmsConfig;
import dev.sms.config.Trigger;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;

import java.io.IOException;
import java.util.Arrays;
import java.util.Optional;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal;

/** The /sms command tree. */
final class SmsCommand {
	private final SmsConfig config;
	private final ConfigStore store;
	private final Logger logger;

	SmsCommand(SmsConfig config, ConfigStore store, Logger logger) {
		this.config = config;
		this.store = store;
		this.logger = logger;
	}

	void register(CommandDispatcher<FabricClientCommandSource> dispatcher) {
		dispatcher.register(literal("sms")
				.executes(context -> status(context.getSource()))
				.then(argument("seconds",
						IntegerArgumentType.integer(SmsConfig.MIN_TIMEOUT, SmsConfig.MAX_TIMEOUT))
						.executes(context -> setTimeout(context.getSource(),
								IntegerArgumentType.getInteger(context, "seconds"))))
				.then(literal("eq")
						.then(literal("on").executes(context -> setEq(context.getSource(), true)))
						.then(literal("off").executes(context -> setEq(context.getSource(), false))))
				.then(literal("toggle")
						.then(argument("trigger", StringArgumentType.word())
								.suggests((context, builder) -> {
									Arrays.stream(Trigger.values()).map(Trigger::id)
											.filter(id -> id.startsWith(builder.getRemainingLowerCase()))
											.forEach(builder::suggest);
									return builder.buildFuture();
								})
								.executes(context -> toggle(context.getSource(),
										StringArgumentType.getString(context, "trigger"))))));
	}

	private int status(FabricClientCommandSource source) {
		send(source, "Smart Armor Switcher (early build: armor switching is not active yet)");
		send(source, "Timeout: " + config.timeoutSeconds() + "s | Manual unequip: "
				+ onOff(config.allowManualUnequip()));
		for (Trigger trigger : Trigger.values()) {
			send(source, "  " + trigger.id() + ": " + onOff(config.isEnabled(trigger)));
		}
		return 1;
	}

	private int setTimeout(FabricClientCommandSource source, int seconds) {
		config.setTimeoutSeconds(seconds);
		return saveAndReport(source, "Timeout set to " + seconds + "s");
	}

	private int setEq(FabricClientCommandSource source, boolean allow) {
		config.setAllowManualUnequip(allow);
		return saveAndReport(source, allow
				? "Manual armor may be swapped, after you confirm"
				: "Manual armor will never be removed");
	}

	private int toggle(FabricClientCommandSource source, String id) {
		Optional<Trigger> trigger = Trigger.byId(id);
		if (trigger.isEmpty()) {
			send(source, "Unknown trigger: " + id);
			return 0;
		}
		boolean enabled = !config.isEnabled(trigger.get());
		config.setEnabled(trigger.get(), enabled);
		return saveAndReport(source, id + " is now " + onOff(enabled));
	}

	private int saveAndReport(FabricClientCommandSource source, String message) {
		try {
			store.save(config);
			send(source, message);
		} catch (IOException e) {
			logger.error("Could not save the config", e);
			send(source, message + " (for this session only: saving failed)");
		}
		return 1;
	}

	private static void send(FabricClientCommandSource source, String text) {
		source.sendFeedback(Component.literal(text));
	}

	private static String onOff(boolean value) {
		return value ? "ON" : "OFF";
	}
}
