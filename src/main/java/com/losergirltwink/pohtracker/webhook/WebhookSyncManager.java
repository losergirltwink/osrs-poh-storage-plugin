package com.losergirltwink.pohtracker.webhook;

import com.google.gson.Gson;
import com.losergirltwink.pohtracker.PohTrackerConfig;
import com.losergirltwink.pohtracker.costumeroom.CostumeRoomContainer;
import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.ItemComposition;
import net.runelite.api.Player;
import net.runelite.client.game.ItemManager;
import net.runelite.client.plugins.cluescrolls.clues.emote.STASHUnit;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;

/**
 * POSTs a JSON snapshot of POH storage contents to a user-configured webhook URL whenever it
 * changes. Disabled by default -- see {@link PohTrackerConfig#webhookEnabled()}.
 */
@Slf4j
@Singleton
public class WebhookSyncManager
{
	private static final MediaType JSON = MediaType.parse("application/json; charset=utf-8");

	@Inject
	private Client client;

	@Inject
	private OkHttpClient okHttpClient;

	@Inject
	private Gson gson;

	@Inject
	private ItemManager itemManager;

	@Inject
	private PohTrackerConfig config;

	private String lastPayloadJson;

	public void sync(Map<STASHUnit, Boolean> stashBuiltStatus, Map<CostumeRoomContainer, List<Integer>> costumeRoomItems)
	{
		if (!config.webhookEnabled())
		{
			return;
		}

		String url = config.webhookUrl();
		if (url == null || url.isEmpty())
		{
			return;
		}

		Player localPlayer = client.getLocalPlayer();
		if (localPlayer == null || localPlayer.getName() == null)
		{
			return;
		}

		PohSyncPayload payload = buildPayload(localPlayer.getName(), stashBuiltStatus, costumeRoomItems);
		String json = gson.toJson(payload);

		if (json.equals(lastPayloadJson))
		{
			return;
		}

		lastPayloadJson = json;
		send(url, json);
	}

	private PohSyncPayload buildPayload(String playerName, Map<STASHUnit, Boolean> stashBuiltStatus,
		Map<CostumeRoomContainer, List<Integer>> costumeRoomItems)
	{
		Map<String, Boolean> stashUnitsBuilt = new LinkedHashMap<>();
		for (Map.Entry<STASHUnit, Boolean> entry : stashBuiltStatus.entrySet())
		{
			stashUnitsBuilt.put(entry.getKey().name(), entry.getValue());
		}

		Map<String, List<String>> costumeRoom = new LinkedHashMap<>();
		for (Map.Entry<CostumeRoomContainer, List<Integer>> entry : costumeRoomItems.entrySet())
		{
			List<String> itemNames = new ArrayList<>();
			for (int itemId : entry.getValue())
			{
				ItemComposition composition = itemManager.getItemComposition(itemId);
				itemNames.add(composition.getName());
			}
			costumeRoom.put(entry.getKey().name(), itemNames);
		}

		return new PohSyncPayload(playerName, Instant.now().toString(), config.webhookSecret(), stashUnitsBuilt, costumeRoom);
	}

	private void send(String url, String json)
	{
		RequestBody body = RequestBody.create(JSON, json);
		Request request = new Request.Builder().url(url).post(body).build();

		okHttpClient.newCall(request).enqueue(new Callback()
		{
			@Override
			public void onFailure(Call call, IOException e)
			{
				log.warn("Failed to send POH sync webhook", e);
			}

			@Override
			public void onResponse(Call call, Response response) throws IOException
			{
				try (ResponseBody responseBody = response.body())
				{
					String bodyText = responseBody != null ? responseBody.string() : "";
					if (!response.isSuccessful())
					{
						log.warn("POH sync webhook returned HTTP {}: {}", response.code(), bodyText);
					}
					else
					{
						log.debug("POH sync webhook response: {}", bodyText);
					}
				}
			}
		});
	}
}
