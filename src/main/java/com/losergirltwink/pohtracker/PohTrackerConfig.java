package com.losergirltwink.pohtracker;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;

@ConfigGroup("poh-tracker")
public interface PohTrackerConfig extends Config
{
	@ConfigSection(
		name = "CSV export",
		description = "Write POH storage contents to CSV files in the RuneLite folder whenever they change",
		position = 0
	)
	String csvSection = "csvSection";

	@ConfigItem(
		keyName = "csvExportEnabled",
		name = "Enable CSV export",
		description = "Write stash-units.csv and costume-room.csv to .runelite/poh-tracker/ whenever contents change",
		section = csvSection,
		position = 0
	)
	default boolean csvExportEnabled()
	{
		return true;
	}

	@ConfigSection(
		name = "Webhook sync",
		description = "Send POH storage contents to an external webhook (e.g. a Google Apps Script bound to a Sheet)",
		position = 1
	)
	String webhookSection = "webhookSection";

	@ConfigItem(
		keyName = "webhookEnabled",
		name = "Enable webhook sync",
		description = "Send POH storage contents to the webhook URL below whenever they change",
		warning = "This feature submits your IP address to a 3rd-party server not controlled or verified by RuneLite developers",
		section = webhookSection,
		position = 1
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
		position = 2
	)
	default String webhookUrl()
	{
		return "";
	}

	@ConfigItem(
		keyName = "webhookSecret",
		name = "Webhook shared secret",
		description = "Optional. Sent in every payload so your receiving script can reject requests that don't include it "
			+ "-- recommended since the webhook URL itself has no authentication",
		secret = true,
		section = webhookSection,
		position = 3
	)
	default String webhookSecret()
	{
		return "";
	}
}
