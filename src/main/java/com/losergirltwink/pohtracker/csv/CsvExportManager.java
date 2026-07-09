package com.losergirltwink.pohtracker.csv;

import com.losergirltwink.pohtracker.PohTrackerConfig;
import com.losergirltwink.pohtracker.costumeroom.CostumeRoomContainer;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.ItemComposition;
import net.runelite.api.Player;
import net.runelite.client.RuneLite;
import net.runelite.client.game.ItemManager;
import net.runelite.client.plugins.cluescrolls.clues.emote.STASHUnit;

/**
 * Writes the current POH storage snapshot to CSV files in {@code .runelite/poh-tracker/} whenever
 * it changes. A dependency-free alternative/complement to the webhook sync -- the resulting CSV
 * can be manually imported into a Google Sheet (File &gt; Import) or shared directly with a group
 * without needing a working webhook receiver.
 */
@Slf4j
@Singleton
public class CsvExportManager
{
	private static final Path EXPORT_DIR = RuneLite.RUNELITE_DIR.toPath().resolve("poh-tracker");
	private static final Path STASH_CSV = EXPORT_DIR.resolve("stash-units.csv");
	private static final Path COSTUME_ROOM_CSV = EXPORT_DIR.resolve("costume-room.csv");

	@Inject
	private Client client;

	@Inject
	private ItemManager itemManager;

	@Inject
	private PohTrackerConfig config;

	private final ExecutorService executor = Executors.newSingleThreadExecutor();

	public void export(Map<STASHUnit, Boolean> stashBuiltStatus, Map<CostumeRoomContainer, List<Integer>> costumeRoomItems)
	{
		if (!config.csvExportEnabled())
		{
			return;
		}

		Player localPlayer = client.getLocalPlayer();
		if (localPlayer == null || localPlayer.getName() == null)
		{
			return;
		}

		String player = localPlayer.getName();
		String timestamp = Instant.now().toString();

		StringBuilder stashCsv = new StringBuilder("Player,Last Updated,STASH Unit,Built\n");
		for (Map.Entry<STASHUnit, Boolean> entry : stashBuiltStatus.entrySet())
		{
			appendRow(stashCsv, player, timestamp, entry.getKey().name(), entry.getValue().toString());
		}

		StringBuilder costumeRoomCsv = new StringBuilder("Player,Last Updated,Container,Item\n");
		for (Map.Entry<CostumeRoomContainer, List<Integer>> entry : costumeRoomItems.entrySet())
		{
			List<Integer> itemIds = entry.getValue();
			if (itemIds.isEmpty())
			{
				appendRow(costumeRoomCsv, player, timestamp, entry.getKey().name(), "(empty)");
				continue;
			}

			for (int itemId : itemIds)
			{
				ItemComposition composition = itemManager.getItemComposition(itemId);
				appendRow(costumeRoomCsv, player, timestamp, entry.getKey().name(), composition.getName());
			}
		}

		String stashContent = stashCsv.toString();
		String costumeRoomContent = costumeRoomCsv.toString();

		executor.submit(() -> writeFiles(stashContent, costumeRoomContent));
	}

	public void shutdown()
	{
		executor.shutdownNow();
	}

	private void writeFiles(String stashContent, String costumeRoomContent)
	{
		try
		{
			Files.createDirectories(EXPORT_DIR);
			Files.write(STASH_CSV, stashContent.getBytes(StandardCharsets.UTF_8));
			Files.write(COSTUME_ROOM_CSV, costumeRoomContent.getBytes(StandardCharsets.UTF_8));
			log.debug("Exported POH CSV snapshot to {}", EXPORT_DIR);
		}
		catch (IOException e)
		{
			log.warn("Failed to write POH CSV export", e);
		}
	}

	private static void appendRow(StringBuilder sb, String... fields)
	{
		for (int i = 0; i < fields.length; i++)
		{
			if (i > 0)
			{
				sb.append(',');
			}
			sb.append(csvEscape(fields[i]));
		}
		sb.append('\n');
	}

	private static String csvEscape(String value)
	{
		if (value.contains(",") || value.contains("\"") || value.contains("\n"))
		{
			return '"' + value.replace("\"", "\"\"") + '"';
		}
		return value;
	}
}
