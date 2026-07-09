package com.losergirltwink.pohtracker;

import com.google.inject.Provides;
import javax.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;

@Slf4j
@PluginDescriptor(
	name = "POH Tracker"
)
public class PohTrackerPlugin extends Plugin
{
	@Inject
	private PohTrackerConfig config;

	@Override
	protected void startUp() throws Exception
	{
		log.debug("POH Tracker started!");
	}

	@Override
	protected void shutDown() throws Exception
	{
		log.debug("POH Tracker stopped!");
	}

	@Provides
	PohTrackerConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(PohTrackerConfig.class);
	}
}
