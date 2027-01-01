package com.wildernessrisk;

import com.google.inject.Provides;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import javax.inject.Inject;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Item;
import net.runelite.api.ItemComposition;
import net.runelite.api.ItemContainer;
import net.runelite.api.MenuAction;
import net.runelite.api.ParamID;
import net.runelite.api.Player;
import net.runelite.api.SkullIcon;
import net.runelite.api.WorldType;
import net.runelite.api.WorldView;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.events.ItemDespawned;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.chat.ChatMessageManager;
import net.runelite.client.chat.QueuedMessage;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.SpriteManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.util.QuantityFormatter;

@Slf4j
@PluginDescriptor(
	name = "Wilderness Risk",
	description = "Shows how much GP you would lose on death in the Wilderness",
	tags = {"wilderness", "wildy", "risk", "pk", "pvp", "skull", "deadman"}
)
public class WildernessRiskPlugin extends Plugin
{
	/** Repair costs are highest above level 20, and a teleport can land there, so entry is judged by that level. */
	private static final int ENTRY_WILDERNESS_LEVEL = RepairCosts.LAST_BREAKING_LEVEL + 1;
	private static final String TELEGRAB_NAME = "Telekinetic Grab";
	/** Clicks that don't interrupt what the player is doing. Dialog clicks choose how many items to deposit. */
	private static final Set<MenuAction> PASSIVE_ACTIONS = EnumSet.of(
		MenuAction.CANCEL, MenuAction.WIDGET_CONTINUE, MenuAction.EXAMINE_ITEM_GROUND, MenuAction.EXAMINE_NPC,
		MenuAction.EXAMINE_OBJECT, MenuAction.EXAMINE_WORLD_ENTITY);

	@Inject
	private Client client;

	@Inject
	private WildernessRiskConfig config;

	@Inject
	private ItemManager itemManager;

	@Inject
	private SpriteManager spriteManager;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private ChatMessageManager chatMessageManager;

	@Inject
	private RiskOverlay overlay;

	private final LootingBag lootingBag = new LootingBag();
	private final LootingBagTracker lootingBagTracker = new LootingBagTracker(lootingBag);

	// State read by RiskOverlay; tier == null means nothing is drawn.
	@Getter
	private RiskTier tier;

	@Getter
	private BufferedImage skullImage;

	@Getter
	private long risk;

	@Getter
	private String tooltip;

	@Provides
	WildernessRiskConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(WildernessRiskConfig.class);
	}

	@Override
	protected void startUp()
	{
		overlayManager.add(overlay);
	}

	@Override
	protected void shutDown()
	{
		overlayManager.remove(overlay);
		clear();
		lootingBagTracker.reset();
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		if (event.getGameState() != GameState.LOGGED_IN)
		{
			clear();
		}
		// Not on every state change: LOADING also happens when walking between map regions.
		if (event.getGameState() == GameState.LOGIN_SCREEN)
		{
			lootingBagTracker.reset();
		}
	}

	@Subscribe
	public void onItemContainerChanged(ItemContainerChanged event)
	{
		lootingBagTracker.onContainerChanged(event.getContainerId(), event.getItemContainer());
	}

	@Subscribe
	public void onChatMessage(ChatMessage event)
	{
		if (event.getType() == ChatMessageType.GAMEMESSAGE && LootingBag.isEmptiedMessage(event.getMessage()))
		{
			lootingBagTracker.onBagEmptied();
		}
	}

	@Subscribe
	public void onMenuOptionClicked(MenuOptionClicked event)
	{
		// The game never receives a consumed click, so it can't enter the Wilderness or change the looting bag.
		if (event.isConsumed() || blockRiskyEntry(event))
		{
			return;
		}

		if (LootingBag.isBankingClick(event.getParam1(), event.getMenuOption(), event.getItemId()))
		{
			// If the game sends the new contents, they arrive after this and make the bag known again.
			lootingBag.forget();
		}

		final int tick = client.getTickCount();
		final MenuAction action = event.getMenuAction();
		final boolean telegrab = action == MenuAction.WIDGET_TARGET_ON_GROUND_ITEM
			&& event.getMenuTarget().contains(TELEGRAB_NAME);

		if (telegrab || (action == MenuAction.GROUND_ITEM_THIRD_OPTION && event.getMenuOption().equals("Take")))
		{
			final WorldView worldView = client.getWorldView(event.getMenuEntry().getWorldViewId());
			final WorldPoint location =
				WorldPoint.fromScene(worldView, event.getParam0(), event.getParam1(), worldView.getPlane());
			lootingBagTracker.onTakeClicked(event.getId(), location, telegrab, tick);
			return;
		}

		final Widget selected = client.getSelectedWidget();
		if (action == MenuAction.WIDGET_TARGET_ON_WIDGET && selected != null)
		{
			// Works in either order: the item used on the bag, or the bag used on the item.
			if (LootingBag.isLootingBag(event.getItemId()))
			{
				lootingBagTracker.onUsedOnBag(selected.getItemId(), tick);
				return;
			}
			if (LootingBag.isLootingBag(selected.getItemId()))
			{
				lootingBagTracker.onUsedOnBag(event.getItemId(), tick);
				return;
			}
		}

		if (PASSIVE_ACTIONS.contains(action))
		{
			return;
		}
		// WIDGET_TARGET is choosing "Use", which may be the start of another deposit.
		if (event.getItemId() > 0 && action != MenuAction.WIDGET_TARGET)
		{
			lootingBagTracker.onInventoryItemClicked(event.getItemId());
		}
		lootingBagTracker.onOtherClick(event.getWidget() != null, tick);
	}

	/** Consumes a click that would enter the Wilderness with too much risk. Returns whether it did. */
	private boolean blockRiskyEntry(MenuOptionClicked event)
	{
		final Player local = client.getLocalPlayer();
		if (!config.blockEntry()
			|| local == null
			|| client.getVarbitValue(VarbitID.INSIDE_WILDERNESS) == 1
			|| !WildernessEntries.isEntry(client, event))
		{
			return false;
		}

		final String blockMessage = EntryLimit.getBlockMessage(
			calculateRisk(local, ENTRY_WILDERNESS_LEVEL), config.blockThreshold(), arePricesLoaded());
		if (blockMessage == null)
		{
			return false;
		}

		event.consume();
		chatMessageManager.queue(QueuedMessage.builder()
			.type(ChatMessageType.CONSOLE)
			.runeLiteFormattedMessage(blockMessage)
			.build());
		return true;
	}

	/** Returns whether RuneLite has GE prices yet. Until it does, every price is 0, even for items always traded. */
	private boolean arePricesLoaded()
	{
		return itemManager.getItemPrice(ItemID.NATURERUNE) > 0;
	}

	@Subscribe
	public void onItemDespawned(ItemDespawned event)
	{
		final Player local = client.getLocalPlayer();
		if (local != null)
		{
			lootingBagTracker.onItemDespawned(event.getItem().getId(), event.getItem().getQuantity(),
				event.getTile().getWorldLocation(), local.getWorldLocation());
		}
	}

	@Subscribe
	public void onGameTick(GameTick tick)
	{
		// Before the area check, so checking the bag outside the Wilderness counts too.
		lootingBag.checkForEmptyBag(client);
		lootingBagTracker.onGameTick(client.getItemContainer(InventoryID.INV), client.getTickCount());

		// Recalculating every tick keeps up with skull, prayer, item and price changes;
		// it is only ~40 items so it is cheap.
		if (!inDangerousArea() && !(config.showWithClue() && hasClueScroll()))
		{
			clear();
			return;
		}
		update();
	}

	private boolean hasClueScroll()
	{
		final ItemContainer inventory = client.getItemContainer(InventoryID.INV);
		if (inventory == null)
		{
			return false;
		}

		for (Item item : inventory.getItems())
		{
			if (item.getId() > 0 && isClueScroll(itemManager.getItemComposition(item.getId())))
			{
				return true;
			}
		}
		return false;
	}

	// Same detection the core Clue Scroll plugin uses: the clue param, with a name fallback.
	private static boolean isClueScroll(ItemComposition comp)
	{
		if (comp.getIntValue(ParamID.CLUE_SCROLL) != -1)
		{
			return true;
		}
		final String name = comp.getName();
		return name.startsWith("Clue scroll")
			|| name.startsWith("Challenge scroll")
			|| name.startsWith("Treasure scroll");
	}

	private boolean inDangerousArea()
	{
		if (client.getVarbitValue(VarbitID.INSIDE_WILDERNESS) == 1)
		{
			return true;
		}
		return config.showOnPvpWorlds() && WorldType.isPvpWorld(client.getWorldType());
	}

	private void update()
	{
		final Player local = client.getLocalPlayer();
		if (local == null)
		{
			return;
		}

		final RiskCalculator.Result result = calculateRisk(local, WildernessLevel.get(client));
		final RiskTier newTier = RiskTier.forRisk(result.getRisk(), config);

		if (newTier != tier || skullImage == null)
		{
			// The sprite can be null for a tick while the cache loads; retried next tick.
			skullImage = getSprite(newTier);
		}
		risk = result.getRisk();
		tooltip = buildTooltip(result, isSkulled(local), isProtectItemOn(), isHighRiskWorld(), hasLootingBag());
		tier = newTier;
	}

	/** Works out what the player would lose if they died now at the given Wilderness level. */
	private RiskCalculator.Result calculateRisk(Player local, int wildernessLevel)
	{
		final int keepCount = RiskCalculator.keptItemCount(isSkulled(local), isProtectItemOn(), isHighRiskWorld());
		final List<RiskCalculator.Entry> entries = new ArrayList<>();
		final List<RiskCalculator.Entry> alwaysLost = new ArrayList<>();
		addContainer(entries, alwaysLost, client.getItemContainer(InventoryID.INV), wildernessLevel);
		addContainer(entries, alwaysLost, client.getItemContainer(InventoryID.WORN), wildernessLevel);

		if (hasLootingBag())
		{
			for (Item item : lootingBag.getItems())
			{
				alwaysLost.add(toEntry(item));
			}
		}
		return RiskCalculator.calculate(entries, alwaysLost, keepCount);
	}

	private boolean isSkulled(Player local)
	{
		return config.assumeSkulled() || local.getSkullIcon() != SkullIcon.NONE;
	}

	private boolean isProtectItemOn()
	{
		return client.getVarbitValue(VarbitID.PRAYER_PROTECTITEM) == 1;
	}

	private boolean isHighRiskWorld()
	{
		return client.getWorldType().contains(WorldType.HIGH_RISK);
	}

	private boolean hasLootingBag()
	{
		final ItemContainer inventory = client.getItemContainer(InventoryID.INV);
		return inventory != null && LootingBag.containsLootingBag(inventory);
	}

	/** Adds the container's items to entries, and locked items and the contents of any rune pouch to alwaysLost. */
	private void addContainer(List<RiskCalculator.Entry> entries, List<RiskCalculator.Entry> alwaysLost,
		ItemContainer container, int wildernessLevel)
	{
		if (container == null)
		{
			return;
		}

		for (Item item : container.getItems())
		{
			if (item.getId() <= 0 || item.getQuantity() <= 0)
			{
				continue;
			}

			if (RunePouch.isRunePouch(item.getId()))
			{
				// The pouch itself is left out: it has no GE price, and as an entry it could
				// wrongly take a kept slot from a valuable item.
				for (Item rune : RunePouch.getRunes(client))
				{
					alwaysLost.add(toEntry(rune));
				}
				continue;
			}

			if (LootingBag.isLootingBag(item.getId()))
			{
				// Never kept, so like the pouch it must not take a kept slot. calculateRisk() adds its contents.
				continue;
			}

			final RepairCosts.Repair repair = RepairCosts.forItem(item.getId());
			if (repair == null)
			{
				entries.add(toEntry(item));
				continue;
			}

			// Locked items stay with the player without a kept slot, but always need repairing. "Always lost"
			// here means the repair cost.
			(repair.isLocked() ? alwaysLost : entries).add(toEntry(item, repair, wildernessLevel));
		}
	}

	private RiskCalculator.Entry toEntry(Item item)
	{
		final long gePrice = KeepValues.hasGePrice(item.getId()) ? itemManager.getItemPrice(item.getId()) : 0;
		return toEntry(item, gePrice, 0, false);
	}

	private RiskCalculator.Entry toEntry(Item item, RepairCosts.Repair repair, int wildernessLevel)
	{
		return toEntry(
			item,
			// Not getItemPrice(item): for a locked item that is the price of the parchment and the locking fee,
			// which aren't lost on death.
			repair.getOrnamentKitPrice(itemManager::getItemPrice),
			repair.getCost(wildernessLevel, itemManager::getItemPrice),
			repair.isDestroyedAt(wildernessLevel));
	}

	private RiskCalculator.Entry toEntry(Item item, long gePrice, long repairCost, boolean destroyed)
	{
		final ItemComposition comp = itemManager.getItemComposition(item.getId());
		final long valueWithoutGePrice = KeepValues.withoutGePrice(item.getId(), comp.getPrice());
		return new RiskCalculator.Entry(comp.getMembersName(), item.getQuantity(), valueWithoutGePrice, gePrice,
			repairCost, destroyed);
	}

	private BufferedImage getSprite(RiskTier tier)
	{
		// Called on the client thread, so the cache is available.
		return spriteManager.getSprite(tier.getSpriteId(), 0);
	}

	private String buildTooltip(RiskCalculator.Result result, boolean skulled, boolean protectItem, boolean highRisk,
		boolean hasLootingBag)
	{
		final StringBuilder sb = new StringBuilder();
		sb.append("Risk: ").append(QuantityFormatter.formatNumber(result.getRisk())).append(" gp");
		sb.append("</br>Carried: ").append(QuantityFormatter.formatNumber(result.getTotalValue())).append(" gp");
		if (result.getRepairCost() > 0)
		{
			sb.append("</br>Repairs: ").append(QuantityFormatter.formatNumber(result.getRepairCost())).append(" gp");
		}
		if (!result.getDestroyed().isEmpty())
		{
			sb.append("</br>Lost for good: ").append(String.join(", ", result.getDestroyed()));
		}
		sb.append("</br>Skulled: ");
		if (highRisk)
		{
			sb.append("Always (high risk world)");
		}
		else
		{
			sb.append(skulled ? "Yes" : "No");
		}
		sb.append("</br>Protect Item: ");
		if (highRisk)
		{
			sb.append("Disabled (high risk world)");
		}
		else
		{
			sb.append(protectItem ? "On" : "Off");
		}

		if (hasLootingBag)
		{
			sb.append("</br>Looting bag: ").append(lootingBagStatus());
		}

		if (config.showKeptItems() && !result.getKept().isEmpty())
		{
			sb.append("</br>Kept:");
			for (RiskCalculator.Entry e : result.getKept())
			{
				sb.append("</br>- ").append(e.getName())
					.append(" (").append(QuantityFormatter.quantityToStackSize(e.getLossValue())).append(")");
			}
		}
		return sb.toString();
	}

	private String lootingBagStatus()
	{
		if (!lootingBag.isKnown())
		{
			return "Not counted, check it first";
		}
		return lootingBag.isEstimated() ? "Estimated since last check" : "Counted as last checked";
	}

	private void clear()
	{
		tier = null;
		skullImage = null;
		tooltip = null;
		risk = 0;
	}
}
