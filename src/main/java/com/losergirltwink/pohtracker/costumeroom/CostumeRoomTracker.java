package com.losergirltwink.pohtracker.costumeroom;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.MenuAction;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.ObjectID;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.events.WidgetLoaded;
import net.runelite.api.widgets.Widget;

/**
 * All six Costume Room storage furniture pieces (Treasure Chest, Armour Case, Magic Wardrobe,
 * Cape Rack, Fancy Dress Box, Toy Box) open the same shared {@code PohCostumes} widget interface
 * -- the client only shows which container's contents to display based on which piece of
 * furniture was interacted with. Since only Treasure Chest is wired up so far, an attribution
 * guard (tick-based) prevents another container's widget load from being misattributed to
 * Treasure Chest if it's opened without a matching click having just been observed.
 */
@Slf4j
@Singleton
public class CostumeRoomTracker
{
	private static final int COSTUME_ROOM_GROUP_ID = InterfaceID.PohCostumes.UNIVERSE >>> 16;

	private static final Set<Integer> TREASURE_CHEST_OBJECT_IDS = Set.of(
		ObjectID.POH_COS_ROOM_TRESURE_CHEST_OAK,
		ObjectID.POH_COS_ROOM_TRESURE_CHEST_OPEN_OAK,
		ObjectID.POH_COS_ROOM_TRESURE_CHEST_TEAK,
		ObjectID.POH_COS_ROOM_TRESURE_CHEST_OPEN_TEAK,
		ObjectID.POH_COS_ROOM_TRESURE_CHEST_MAHOGANY,
		ObjectID.POH_COS_ROOM_TRESURE_CHEST_OPEN_MAHOGANY,
		ObjectID.POH_COS_ROOM_TRESURE_CHEST_HOTSPOT
	);

	/**
	 * Ticks a click is trusted to still be the cause of a subsequent widget load. Generous because
	 * opening a container plays an animation (observed ~3-5s, i.e. several ticks) before the
	 * browsing widget actually loads.
	 */
	private static final int ATTRIBUTION_WINDOW_TICKS = 15;

	@Inject
	private Client client;

	private final Map<CostumeRoomContainer, List<Integer>> storedItems = new EnumMap<>(CostumeRoomContainer.class);

	private CostumeRoomContainer pendingContainer;
	private int pendingContainerTick = -1;
	private boolean readQueued;

	public void onMenuOptionClicked(MenuOptionClicked event)
	{
		if (!isGameObjectAction(event.getMenuAction()))
		{
			return;
		}

		log.debug("Game object clicked: id={}, action={}, option={}, target={}",
			event.getId(), event.getMenuAction(), event.getMenuOption(), event.getMenuTarget());

		if (TREASURE_CHEST_OBJECT_IDS.contains(event.getId()))
		{
			pendingContainer = CostumeRoomContainer.TREASURE_CHEST;
			pendingContainerTick = client.getTickCount();
		}
	}

	public void onWidgetLoaded(WidgetLoaded event)
	{
		if (event.getGroupId() == COSTUME_ROOM_GROUP_ID)
		{
			readQueued = true;
		}
	}

	/**
	 * @return true if a container's contents were (re)read this tick (i.e. {@link #getStoredItems()}
	 * may have new data)
	 */
	public boolean onGameTick()
	{
		if (!readQueued)
		{
			return false;
		}

		readQueued = false;

		if (pendingContainer == null || client.getTickCount() - pendingContainerTick > ATTRIBUTION_WINDOW_TICKS)
		{
			log.debug("Costume room widget loaded without a recent, known container click -- skipping attribution");
			pendingContainer = null;
			return false;
		}

		CostumeRoomContainer container = pendingContainer;
		pendingContainer = null;

		Widget items = client.getWidget(InterfaceID.PohCostumes.ITEMS);
		if (items == null)
		{
			log.debug("Costume room items widget not found for {}", container);
			return false;
		}

		List<Integer> itemIds = new ArrayList<>();
		for (Widget child : items.getDynamicChildren())
		{
			// The widget renders a slot for every possible item this container could ever hold;
			// unowned slots use the same itemId but are greyed out via opacity instead of being
			// absent. Opacity 0 = fully rendered/owned, ~140 = greyed-out placeholder.
			if (child.getItemId() > 0 && child.getOpacity() == 0)
			{
				itemIds.add(child.getItemId());
			}
		}

		storedItems.put(container, itemIds);
		log.debug("Costume room [{}]: {} items", container, itemIds.size());
		return true;
	}

	public Map<CostumeRoomContainer, List<Integer>> getStoredItems()
	{
		return Map.copyOf(storedItems);
	}

	private static boolean isGameObjectAction(MenuAction menuAction)
	{
		switch (menuAction)
		{
			case GAME_OBJECT_FIRST_OPTION:
			case GAME_OBJECT_SECOND_OPTION:
			case GAME_OBJECT_THIRD_OPTION:
			case GAME_OBJECT_FOURTH_OPTION:
			case GAME_OBJECT_FIFTH_OPTION:
				return true;
			default:
				return false;
		}
	}
}
