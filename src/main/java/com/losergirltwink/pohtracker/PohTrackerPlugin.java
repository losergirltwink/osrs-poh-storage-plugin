package com.losergirltwink.pohtracker;

import com.google.inject.Provides;
import com.losergirltwink.pohtracker.costumeroom.CostumeRoomTracker;
import com.losergirltwink.pohtracker.csv.CsvExportManager;
import com.losergirltwink.pohtracker.stash.StashUnitTracker;
import com.losergirltwink.pohtracker.webhook.WebhookSyncManager;
import javax.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.ChatMessageType;
import net.runelite.api.GameState;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.events.WidgetLoaded;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;

@Slf4j
@PluginDescriptor(
	name = "POH Tracker"
)
public class PohTrackerPlugin extends Plugin
{
	private static final String STASH_UNIT_BUILT_MESSAGE = "You build a STASH unit.";

	@Inject
	private PohTrackerConfig config;

	@Inject
	private StashUnitTracker stashUnitTracker;

	@Inject
	private CostumeRoomTracker costumeRoomTracker;

	@Inject
	private WebhookSyncManager webhookSyncManager;

	@Inject
	private CsvExportManager csvExportManager;

	@Override
	protected void startUp() throws Exception
	{
		log.debug("POH Tracker started!");
	}

	@Override
	protected void shutDown() throws Exception
	{
		csvExportManager.shutdown();
		log.debug("POH Tracker stopped!");
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		if (event.getGameState() == GameState.LOGGED_IN)
		{
			stashUnitTracker.queueRecheck();
		}
	}

	@Subscribe
	public void onChatMessage(ChatMessage event)
	{
		if (event.getType() == ChatMessageType.SPAM && STASH_UNIT_BUILT_MESSAGE.equals(event.getMessage()))
		{
			stashUnitTracker.queueRecheck();
		}
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		boolean stashChanged = stashUnitTracker.onGameTick();
		boolean costumeRoomChanged = costumeRoomTracker.onGameTick();

		if (stashChanged || costumeRoomChanged)
		{
			csvExportManager.export(stashUnitTracker.getBuiltStatus(), costumeRoomTracker.getStoredItems());
			webhookSyncManager.sync(stashUnitTracker.getBuiltStatus(), costumeRoomTracker.getStoredItems());
		}
	}

	@Subscribe
	public void onMenuOptionClicked(MenuOptionClicked event)
	{
		costumeRoomTracker.onMenuOptionClicked(event);
	}

	@Subscribe
	public void onWidgetLoaded(WidgetLoaded event)
	{
		costumeRoomTracker.onWidgetLoaded(event);
	}

	@Provides
	PohTrackerConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(PohTrackerConfig.class);
	}
}
