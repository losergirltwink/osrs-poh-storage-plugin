package com.losergirltwink.pohtracker;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;

@ConfigGroup("poh-tracker")
public interface PohTrackerConfig extends Config
{
	@ConfigSection(
		name = "Webhook sync",
		description = "Send POH storage contents to an external webhook (e.g. a Google Apps Script bound to a Sheet)",
		position = 0
	)
	String webhookSection = "webhookSection";

	@ConfigItem(
		keyName = "webhookEnabled",
		name = "Enable webhook sync",
		description = "Send POH storage contents to the webhook URL below whenever they change",
		warning = "This feature submits your IP address to a 3rd-party server not controlled or verified by RuneLite developers",
		section = webhookSection,
		position = 0
	)
	default boolean webhookEnabled()
	{
		return false;
	}

	@ConfigItem(
		keyName = "webhookUrl",
		name = "Webhook URL",
		description = "The URL to POST POH storage contents to, e.g. a Google Apps Script Web App URL",
		section = webhookSection,
		position = 1
	)
	default String webhookUrl()
	{
		return "";
	}
}
