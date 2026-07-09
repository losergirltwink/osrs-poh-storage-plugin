package com.losergirltwink.pohtracker.webhook;

import java.util.List;
import java.util.Map;
import lombok.Value;

@Value
public class PohSyncPayload
{
	String player;
	String timestamp;
	String secret;
	Map<String, Boolean> stashUnitsBuilt;
	Map<String, List<String>> costumeRoomItems;
}
