package com.losergirltwink.pohtracker.costumeroom;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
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
 * furniture was interacted with. An attribution guard (tick-based) tracks which container object
 * was last clicked so a subsequent widget load can be attributed to the right one, and clears
 * itself if too much time passes without a widget load (so a stray click doesn't get attributed
 * to whatever container happens to open next).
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

	private static final Set<Integer> ARMOUR_CASE_OBJECT_IDS = Set.of(
		ObjectID.POH_COS_ROOM_ARMOUR_CASE_OAK,
		ObjectID.POH_COS_ROOM_ARMOUR_CASE_OPEN_OAK,
		ObjectID.POH_COS_ROOM_ARMOUR_CASE_TEAK,
		ObjectID.POH_COS_ROOM_ARMOUR_CASE_OPEN_TEAK,
		ObjectID.POH_COS_ROOM_ARMOUR_CASE_MAHOGANY,
		ObjectID.POH_COS_ROOM_ARMOUR_CASE_OPEN_MAHOGANY,
		ObjectID.POH_COS_ROOM_ARMOUR_CASE_HOTSPOT
	);

	private static final Set<Integer> MAGIC_WARDROBE_OBJECT_IDS = Set.of(
		ObjectID.POH_COS_ROOM_MAGIC_WARDROBE_OAK,
		ObjectID.POH_COS_ROOM_MAGIC_WARDROBE_OPEN_OAK,
		ObjectID.POH_COS_ROOM_MAGIC_WARDROBE_CARVED_OAK,
		ObjectID.POH_COS_ROOM_MAGIC_WARDROBE_OPEN_CARVED_OAK,
		ObjectID.POH_COS_ROOM_MAGIC_WARDROBE_TEAK,
		ObjectID.POH_COS_ROOM_MAGIC_WARDROBE_OPEN_TEAK,
		ObjectID.POH_COS_ROOM_MAGIC_WARDROBE_CARVED_TEAK,
		ObjectID.POH_COS_ROOM_MAGIC_WARDROBE_OPEN_CARVED_TEAK,
		ObjectID.POH_COS_ROOM_MAGIC_WARDROBE_MAHOGANY,
		ObjectID.POH_COS_ROOM_MAGIC_WARDROBE_OPEN_MAHOGANY,
		ObjectID.POH_COS_ROOM_MAGIC_WARDROBE_MAHOGANY_GILDED,
		ObjectID.POH_COS_ROOM_MAGIC_WARDROBE_OPEN_MAHOGANY_GILDED,
		ObjectID.POH_COS_ROOM_MAGIC_WARDROBE_MARBLE,
		ObjectID.POH_COS_ROOM_MAGIC_WARDROBE_OPEN_MARBLE,
		ObjectID.POH_COS_ROOM_MAGIC_WARDROBE_HOTSPOT
	);

	private static final Set<Integer> CAPE_RACK_OBJECT_IDS = Set.of(
		ObjectID.POH_COS_ROOM_CAPE_RACK_OAK,
		ObjectID.POH_COS_ROOM_CAPE_RACK_TEAK,
		ObjectID.POH_COS_ROOM_CAPE_RACK_MAHOGANY,
		ObjectID.POH_COS_ROOM_CAPE_RACK_MAHOGANY_GILDED,
		ObjectID.POH_COS_ROOM_CAPE_RACK_MARBLE,
		ObjectID.POH_COS_ROOM_CAPE_RACK_MAGIC_STONE,
		ObjectID.POH_COS_ROOM_CAPE_RACK_HOTSPOT
	);

	private static final Set<Integer> FANCY_DRESS_BOX_OBJECT_IDS = Set.of(
		ObjectID.POH_COS_ROOM_FANCY_DRESS_BOX_OAK,
		ObjectID.POH_COS_ROOM_FANCY_DRESS_BOX_OPEN_OAK,
		ObjectID.POH_COS_ROOM_FANCY_DRESS_BOX_TEAK,
		ObjectID.POH_COS_ROOM_FANCY_DRESS_BOX_OPEN_TEAK,
		ObjectID.POH_COS_ROOM_FANCY_DRESS_BOX_MAHOGANY,
		ObjectID.POH_COS_ROOM_FANCY_DRESS_BOX_OPEN_MAHOGANY,
		ObjectID.POH_COS_ROOM_FANCY_DRESS_BOX_HOTSPOT
	);

	private static final Set<Integer> TOY_BOX_OBJECT_IDS = Set.of(
		ObjectID.POH_COS_ROOM_TOY_BOX_OAK,
		ObjectID.POH_COS_ROOM_TOY_BOX_OPEN_OAK,
		ObjectID.POH_COS_ROOM_TOY_BOX_TEAK,
		ObjectID.POH_COS_ROOM_TOY_BOX_OPEN_TEAK,
		ObjectID.POH_COS_ROOM_TOY_BOX_MAHOGANY,
		ObjectID.POH_COS_ROOM_TOY_BOX_OPEN_MAHOGANY,
		ObjectID.POH_COS_ROOM_TOY_BOX_HOTSPOT
	);

	private static final Map<Integer, CostumeRoomContainer> OBJECT_ID_TO_CONTAINER = buildObjectIdToContainerMap();

	private static Map<Integer, CostumeRoomContainer> buildObjectIdToContainerMap()
	{
		Map<Integer, CostumeRoomContainer> map = new HashMap<>();
		mapContainer(map, CostumeRoomContainer.TREASURE_CHEST, TREASURE_CHEST_OBJECT_IDS);
		mapContainer(map, CostumeRoomContainer.ARMOUR_CASE, ARMOUR_CASE_OBJECT_IDS);
		mapContainer(map, CostumeRoomContainer.MAGIC_WARDROBE, MAGIC_WARDROBE_OBJECT_IDS);
		mapContainer(map, CostumeRoomContainer.CAPE_RACK, CAPE_RACK_OBJECT_IDS);
		mapContainer(map, CostumeRoomContainer.FANCY_DRESS_BOX, FANCY_DRESS_BOX_OBJECT_IDS);
		mapContainer(map, CostumeRoomContainer.TOY_BOX, TOY_BOX_OBJECT_IDS);
		return Map.copyOf(map);
	}

	private static void mapContainer(Map<Integer, CostumeRoomContainer> map, CostumeRoomContainer container, Set<Integer> objectIds)
	{
		for (int objectId : objectIds)
		{
			map.put(objectId, container);
		}
	}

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

		CostumeRoomContainer container = OBJECT_ID_TO_CONTAINER.get(event.getId());
		if (container != null)
		{
			pendingContainer = container;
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
