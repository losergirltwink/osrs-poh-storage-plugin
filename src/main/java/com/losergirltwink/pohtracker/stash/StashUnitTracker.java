package com.losergirltwink.pohtracker.stash;

import java.util.EnumMap;
import java.util.Map;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.ScriptID;
import net.runelite.client.plugins.cluescrolls.clues.emote.STASHUnit;

/**
 * Tracks the built/not-built state of every S.T.A.S.H. unit via
 * {@link ScriptID#WATSON_STASH_UNIT_CHECK}. Must only be driven from the client thread
 * (i.e. from within a RuneLite event subscriber).
 */
@Slf4j
@Singleton
public class StashUnitTracker
{
	@Inject
	private Client client;

	private final Map<STASHUnit, Boolean> builtStatus = new EnumMap<>(STASHUnit.class);

	private boolean recheckQueued;

	public void queueRecheck()
	{
		recheckQueued = true;
	}

	/**
	 * @return true if a recheck ran (i.e. {@link #getBuiltStatus()} may have new data)
	 */
	public boolean onGameTick()
	{
		if (!recheckQueued)
		{
			return false;
		}

		recheckQueued = false;
		recheckAll();
		return true;
	}

	private void recheckAll()
	{
		int builtCount = 0;

		for (STASHUnit unit : STASHUnit.values())
		{
			client.runScript(ScriptID.WATSON_STASH_UNIT_CHECK, unit.getObjectId(), 0, 0, 0);
			boolean built = client.getIntStack()[0] == 1;
			builtStatus.put(unit, built);

			if (built)
			{
				builtCount++;
			}
		}

		log.debug("STASH recheck complete: {}/{} units built", builtCount, STASHUnit.values().length);
	}

	public Map<STASHUnit, Boolean> getBuiltStatus()
	{
		return Map.copyOf(builtStatus);
	}
}
