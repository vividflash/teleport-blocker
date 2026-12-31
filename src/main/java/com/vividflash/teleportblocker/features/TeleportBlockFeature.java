/*
 * Copyright (c) 2026, vividflash
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice, this
 *    list of conditions and the following disclaimer.
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *    this list of conditions and the following disclaimer in the documentation
 *    and/or other materials provided with the distribution.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDER OR CONTRIBUTORS BE LIABLE FOR
 * ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
 * (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
 * LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND ON
 * ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 * SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */
package com.vividflash.teleportblocker.features;

import com.vividflash.teleportblocker.AncientTeleportSpell;
import com.vividflash.teleportblocker.ArceuusTeleportSpell;
import com.vividflash.teleportblocker.Boat;
import com.vividflash.teleportblocker.CanoeDestination;
import com.vividflash.teleportblocker.CharterShip;
import com.vividflash.teleportblocker.FairyRing;
import com.vividflash.teleportblocker.FossilIsland;
import com.vividflash.teleportblocker.GnomeGlider;
import com.vividflash.teleportblocker.ItemTeleport;
import com.vividflash.teleportblocker.ItemTeleport.Item;
import com.vividflash.teleportblocker.LovakengjMinecart;
import com.vividflash.teleportblocker.LunarTeleportSpell;
import com.vividflash.teleportblocker.Minigame;
import com.vividflash.teleportblocker.MountainGuide;
import com.vividflash.teleportblocker.MountedJewellery;
import com.vividflash.teleportblocker.Mushtree;
import com.vividflash.teleportblocker.QuetzalTransport;
import com.vividflash.teleportblocker.Ship;
import com.vividflash.teleportblocker.SoulWarsPortal;
import com.vividflash.teleportblocker.SpiritTree;
import com.vividflash.teleportblocker.StripAndLowercase;
import com.vividflash.teleportblocker.TeleportBlockerConfig;
import com.vividflash.teleportblocker.TeleportSpell;
import com.vividflash.teleportblocker.WildernessLever;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.IntPredicate;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Menu;
import net.runelite.api.MenuAction;
import net.runelite.api.MenuEntry;
import net.runelite.api.NPC;
import net.runelite.api.NPCComposition;
import net.runelite.api.ObjectComposition;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.MenuEntryAdded;
import net.runelite.api.events.MenuOpened;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.events.WidgetClosed;
import net.runelite.api.events.WidgetLoaded;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.ObjectID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.widgets.Widget;
import net.runelite.api.widgets.WidgetUtil;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.input.KeyListener;
import net.runelite.client.input.KeyManager;
import net.runelite.client.util.Text;

// Removes the menu entries of blocked teleports and transports, and consumes clicks and number-key
// presses on blocked lines of the dialogues, chats and pickers they open, as well as shortcut key
// presses on blocked picker lines. The spell icons themselves are only touched through the
// Minigame Teleport toggles.
@Slf4j
@Singleton
public class TeleportBlockFeature implements KeyListener
{
    private static final String SELECT_OPTION = "Select";
    // The key the plugin stores the release a profile was told about under, which blocks nothing.
    private static final String LAST_SEEN_VERSION_KEY = "lastSeenVersion";
    // The option of a destination button that a map drawn over a list by another plugin adds.
    private static final String TRAVEL_OPTION = "Travel";

    private static final String SPIRIT_TREE_TITLE_KEY = StripAndLowercase.of(SpiritTree.TITLE);
    private static final String SPIRIT_TREE_PREVIOUS_KEY = StripAndLowercase.of(SpiritTree.PREVIOUS_OPTION);
    private static final String SPIRIT_TREE_OBJECT_KEY = StripAndLowercase.of(SpiritTree.OBJECT_NAME);
    private static final String QUETZAL_PREVIOUS_KEY = StripAndLowercase.of(QuetzalTransport.PREVIOUS_OPTION);
    private static final String QUETZAL_SIGNAL_KEY = StripAndLowercase.of(QuetzalTransport.SIGNAL_OPTION);
    private static final String SHIP_TALK_KEY = StripAndLowercase.of(Ship.TALK_OPTION);
    private static final String CHARTER_CONFIRM_KEY = StripAndLowercase.of(CharterShip.CONFIRM_OPTION);

    private static final String MOUNTED_LIST_KEY = StripAndLowercase.of(MountedJewellery.LIST_OPTION);
    private static final String RUB_OPTION = "Rub";
    private static final String EXAMINE_OPTION = "Examine";

    private static final Item[] ITEMS = Item.values();

    // The pickers a key snapshot line belongs to, each logged at most once per key.
    private static final int KEY_DIALOGUE = 0;
    private static final int KEY_SPIRIT_TREE = 1;
    private static final int KEY_MINECART = 2;
    private static final int KEY_CHARTER = 3;
    private static final int KEY_BOAT = 4;
    private static final int KEY_MUSHTREE = 5;
    private static final int KEY_JEWELLERY_BOX = 6;
    private static final int KEY_ITEM = 7;
    // The client ticks a just loaded picker is waited on for its lines, about a second.
    private static final int SNAPSHOT_RETRIES = 50;
    private static final Predicate<String> NOT_EMPTY = text -> !text.isEmpty();

    private static final int CANOE_MAP_LUM = WidgetUtil.componentToInterface(InterfaceID.CanoeMapLum.UNIVERSE);
    private static final int CANOE_MAP_DOUGNE = WidgetUtil.componentToInterface(InterfaceID.CanoeMapDougne.UNIVERSE);
    private static final int GLIDER_MAP = WidgetUtil.componentToInterface(InterfaceID.Glidermap.GRANDTREE_BUTTON);
    private static final int SPELLBOOK = WidgetUtil.componentToInterface(InterfaceID.MagicSpellbook.UNIVERSE);
    private static final int MINIGAMES = WidgetUtil.componentToInterface(InterfaceID.Minigames.MINIGAME_1);

    // Line breaks are dropped by removeTags, so they are converted first.
    private static final Pattern BREAK_TAG = Pattern.compile("(?i)<br\\s*/?>");
    private static final Pattern LINE_BREAK = Pattern.compile("(?i)<br\\s*/?>|[\\r\\n]");

    private static final Set<Integer> MINIGAME_ROWS = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
        InterfaceID.Minigames.MINIGAME_1,
        InterfaceID.Minigames.MINIGAME_2,
        InterfaceID.Minigames.MINIGAME_3,
        InterfaceID.Minigames.MINIGAME_4,
        InterfaceID.Minigames.MINIGAME_5,
        InterfaceID.Minigames.MINIGAME_6,
        InterfaceID.Minigames.MINIGAME_7,
        InterfaceID.Minigames.MINIGAME_8,
        InterfaceID.Minigames.MINIGAME_9,
        InterfaceID.Minigames.MINIGAME_10,
        InterfaceID.Minigames.MINIGAME_11,
        InterfaceID.Minigames.MINIGAME_12,
        InterfaceID.Minigames.MINIGAME_13,
        InterfaceID.Minigames.MINIGAME_14,
        InterfaceID.Minigames.MINIGAME_15,
        InterfaceID.Minigames.MINIGAME_16,
        InterfaceID.Minigames.MINIGAME_17,
        InterfaceID.Minigames.MINIGAME_18,
        InterfaceID.Minigames.MINIGAME_19,
        InterfaceID.Minigames.MINIGAME_20,
        InterfaceID.Minigames.MINIGAME_21)));

    // Every click option on a scene object, which leaves Examine out.
    private static final Set<MenuAction> OBJECT_OPTIONS = EnumSet.of(
        MenuAction.GAME_OBJECT_FIRST_OPTION,
        MenuAction.GAME_OBJECT_SECOND_OPTION,
        MenuAction.GAME_OBJECT_THIRD_OPTION,
        MenuAction.GAME_OBJECT_FOURTH_OPTION,
        MenuAction.GAME_OBJECT_FIFTH_OPTION);

    private static final Pattern FAIRY_RING_CODE = Pattern.compile("(?<![A-Za-z])\\(?([A-D][IJKL][PQRS])\\)?$");
    private static final String FAIRY_RING_ZANARIS = "Zanaris";
    private static final String FAIRY_RING_LAST = "Last: ";
    private static final String FAIRY_RING_FAVOURITES = "Favourites";

    // Every click option on an NPC, which leaves Examine out.
    private static final Set<MenuAction> NPC_OPTIONS = EnumSet.of(
        MenuAction.NPC_FIRST_OPTION,
        MenuAction.NPC_SECOND_OPTION,
        MenuAction.NPC_THIRD_OPTION,
        MenuAction.NPC_FOURTH_OPTION,
        MenuAction.NPC_FIFTH_OPTION);

    @Inject
    private Client client;

    @Inject
    private TeleportBlockerConfig config;

    @Inject
    private ClientThread clientThread;

    @Inject
    private EventBus eventBus;

    @Inject
    private KeyManager keyManager;

    private final Set<Integer> blockedSpellComponents = new HashSet<>();
    private final Set<Minigame> blockedMinigames = EnumSet.noneOf(Minigame.class);
    private final Set<Minigame.RatPit> blockedRatPits = EnumSet.noneOf(Minigame.RatPit.class);
    private final Set<ItemTeleport> blockedItemTeleports = EnumSet.noneOf(ItemTeleport.class);
    private final Set<SoulWarsPortal> blockedPortals = EnumSet.noneOf(SoulWarsPortal.class);
    private final Set<CanoeDestination> blockedCanoes = EnumSet.noneOf(CanoeDestination.class);
    private final Set<SoulWarsPortal.Entry> blockedEntryPortals = EnumSet.noneOf(SoulWarsPortal.Entry.class);
    private final Set<WildernessLever.Entry> blockedLeverEntries = EnumSet.noneOf(WildernessLever.Entry.class);
    private final Set<WildernessLever.Destination> blockedLeverDestinations = EnumSet.noneOf(WildernessLever.Destination.class);
    private final Set<SpiritTree.Destination> blockedSpiritTrees = EnumSet.noneOf(SpiritTree.Destination.class);
    private boolean blockSpiritTreePrevious;
    private final Set<GnomeGlider.Destination> blockedGliders = EnumSet.noneOf(GnomeGlider.Destination.class);
    private boolean blockGliderPrevious;
    private final Set<QuetzalTransport.Destination> blockedQuetzalDestinations = EnumSet.noneOf(QuetzalTransport.Destination.class);
    private final Set<QuetzalTransport.Route> blockedQuetzalRoutes = EnumSet.noneOf(QuetzalTransport.Route.class);
    private boolean blockQuetzalPrevious;
    private final Set<LovakengjMinecart.Station> blockedMinecartStations = EnumSet.noneOf(LovakengjMinecart.Station.class);
    private final Set<CharterShip.Port> blockedCharterPorts = EnumSet.noneOf(CharterShip.Port.class);
    private boolean blockCharterPrevious;
    private final Set<Ship.Leg> blockedShipLegs = EnumSet.noneOf(Ship.Leg.class);
    private final Set<Boat.Destination> blockedBoats = EnumSet.noneOf(Boat.Destination.class);
    private final Set<FossilIsland.Destination> blockedFossilIsland = EnumSet.noneOf(FossilIsland.Destination.class);
    private final Set<Mushtree.Destination> blockedMushtrees = EnumSet.noneOf(Mushtree.Destination.class);
    private final Set<MountainGuide.Destination> blockedMountainGuides = EnumSet.noneOf(MountainGuide.Destination.class);
    private final Set<FairyRing> blockedFairyRings = EnumSet.noneOf(FairyRing.class);
    private boolean blockFairyRingPrevious;
    // True with Checked Means on Allow, where a checked Previous Destination allows the option
    // whatever place it names.
    private boolean allowMode;
    // Derived from the sets above on every rebuild: the blocked item teleports by option key, the
    // equipment slots a blocked item teleport sits on, the boats with a blocked destination, whether
    // a blocked boat trip is a click option, and whether anything is blocked at all.
    private final Map<String, List<ItemTeleport>> blockedTeleportsByOption = new HashMap<>();
    private int[] blockedWornComponents = new int[0];
    private final Set<Boat.Network> blockedBoatNetworks = EnumSet.noneOf(Boat.Network.class);
    private boolean blockBoatOptions;
    private boolean filtering;

    // The boat, ship NPC or guide clicked last.
    private final RememberedTransport remembered = new RememberedTransport();

    // The variant id of the entry being checked, computed at most once per entry.
    private boolean variantKnown;
    private int entryVariantId;
    // The plain option text of the entry being checked, or null until a matcher needs it.
    private String entryOption;
    // True while the chartering menu is loaded, so its widget is only read then.
    private boolean charterMenuLoaded;
    // Debug only: [menu] removed entries of this and the previous menu build.
    private int removedLogCycle = -1;
    private Set<String> removedThisBuild = new HashSet<>();
    private Set<String> removedLastBuild = new HashSet<>();
    // The list and group logged as recognised last, so each is logged once per opening.
    private String loggedList;
    private int loggedListGroup;
    // The map button logged as removed last.
    private String loggedMapButton;
    // The mushtree line and label logged last.
    private int loggedMushtreeLine = -1;
    private String loggedMushtreeLabel;

    // The key listener runs on the AWT thread, which must not read widgets, so the blocked lines
    // of the open pickers are read on the client thread into this snapshot whenever a picker
    // loads or closes or the blocked sets change, and the listener only reads the snapshot.
    private volatile KeySnapshot keySnapshot = KeySnapshot.EMPTY;
    // Debug only, AWT thread only: the snapshot whose consumed lines were logged and those lines,
    // so a key is logged once per picker opening instead of per pressed, typed and repeated event.
    private KeySnapshot loggedKeySnapshot;
    private final Set<KeyLine> loggedKeyLines = new HashSet<>();
    // The picker interfaces open now, which the snapshot is read from. The chartering menu uses
    // charterMenuLoaded.
    private boolean chatMenuOpen;
    private boolean menuOpen;
    private boolean menuNewOpen;
    private boolean mushtreeOpen;
    private boolean jewelleryBoxOpen;
    // The client ticks a just loaded picker has been waited on for its lines.
    private int snapshotRetries;

    public void startUp()
    {
        if (log.isDebugEnabled())
        {
            log.debug("[state] startUp");
        }
        rebuildBlocked();
        eventBus.register(this);
        keyManager.registerKeyListener(this);
    }

    public void shutDown()
    {
        if (log.isDebugEnabled())
        {
            log.debug("[state] shutDown");
        }
        keyManager.unregisterKeyListener(this);
        eventBus.unregister(this);
        blockedSpellComponents.clear();
        blockedMinigames.clear();
        blockedRatPits.clear();
        blockedItemTeleports.clear();
        blockedPortals.clear();
        blockedCanoes.clear();
        blockedEntryPortals.clear();
        blockedLeverEntries.clear();
        blockedLeverDestinations.clear();
        blockedSpiritTrees.clear();
        blockSpiritTreePrevious = false;
        blockedGliders.clear();
        blockGliderPrevious = false;
        blockedQuetzalDestinations.clear();
        blockedQuetzalRoutes.clear();
        blockQuetzalPrevious = false;
        blockedMinecartStations.clear();
        blockedCharterPorts.clear();
        blockCharterPrevious = false;
        blockedShipLegs.clear();
        blockedBoats.clear();
        blockedFossilIsland.clear();
        blockedMushtrees.clear();
        blockedMountainGuides.clear();
        blockedFairyRings.clear();
        blockFairyRingPrevious = false;
        allowMode = false;
        blockedTeleportsByOption.clear();
        blockedWornComponents = new int[0];
        blockedBoatNetworks.clear();
        blockBoatOptions = false;
        filtering = false;
        remembered.reset();
        charterMenuLoaded = false;
        chatMenuOpen = false;
        menuOpen = false;
        menuNewOpen = false;
        mushtreeOpen = false;
        jewelleryBoxOpen = false;
        keySnapshot = KeySnapshot.EMPTY;
    }

    // The config panel posts its changes on the Swing thread, so the rebuild is handed to the
    // client thread, which builds the menus that read the blocked sets.
    @Subscribe
    public void onConfigChanged(ConfigChanged event)
    {
        if ("teleportblocker".equals(event.getGroup()) && !LAST_SEEN_VERSION_KEY.equals(event.getKey()))
        {
            clientThread.invoke(() ->
            {
                rebuildBlocked();
                refreshKeySnapshot();
            });
        }
    }

    @Subscribe
    public void onMenuEntryAdded(MenuEntryAdded event)
    {
        if (!isFiltering())
        {
            return;
        }

        MenuEntry entry = event.getMenuEntry();
        if (isBlocked(entry))
        {
            if (log.isDebugEnabled())
            {
                logRemovedEntry(entry);
            }
            Menu owner = owningMenu(entry);
            if (owner != null)
            {
                owner.removeMenuEntry(entry);
            }
        }
    }

    // The event also fires for a line added to a submenu, which the root menu refuses to remove,
    // so the menu holding it gets it: the root, else the submenu whose newest line it is. Null when
    // none is found, and the full pass on MenuOpened filters the submenu instead.
    private Menu owningMenu(MenuEntry entry)
    {
        Menu root = client.getMenu();
        MenuEntry[] entries = root.getMenuEntries();
        // Newest first, as another plugin's handler may have appended an entry after it.
        for (int i = entries.length - 1; i >= 0; i--)
        {
            if (entries[i] == entry)
            {
                return root;
            }
        }
        for (MenuEntry parent : entries)
        {
            Menu sub = parent.getSubMenu();
            if (sub != null)
            {
                MenuEntry[] lines = sub.getMenuEntries();
                if (lines.length > 0 && lines[lines.length - 1] == entry)
                {
                    return sub;
                }
            }
        }
        return null;
    }

    // Debug only: the hover menu is rebuilt every client tick, so an entry is logged only when
    // the previous build did not remove it too.
    private void logRemovedEntry(MenuEntry entry)
    {
        int cycle = client.getGameCycle();
        if (cycle != removedLogCycle)
        {
            removedLogCycle = cycle;
            Set<String> swap = removedLastBuild;
            removedLastBuild = removedThisBuild;
            removedThisBuild = swap;
            removedThisBuild.clear();
        }
        String key = entry.getOption() + '|' + entry.getTarget() + '|' + entry.getType();
        if (removedThisBuild.add(key) && !removedLastBuild.contains(key))
        {
            log.debug("[menu] removed option={} target={} type={}", entry.getOption(), entry.getTarget(), entry.getType());
        }
    }

    // An opened menu is filtered again, for a ring's Last option and
    // Favourites rows.
    @Subscribe
    public void onMenuOpened(MenuOpened event)
    {
        filterMenu();
        if (log.isDebugEnabled())
        {
            logMountainGuideMenu();
        }
    }

    private void logMountainGuideMenu()
    {
        StringBuilder options = null;
        for (MenuEntry entry : client.getMenu().getMenuEntries())
        {
            if (npcMatches(entry, MountainGuide::isQuidamortemGuide))
            {
                options = options == null ? new StringBuilder() : options.append(", ");
                options.append(plainText(entry.getOption()));
            }
        }
        if (options != null)
        {
            log.debug("[transport] mountain guide menu options=[{}]", options);
        }
    }

    private boolean isFiltering()
    {
        return filtering;
    }

    // Submenus are walked on this full pass only, which runs before the menu
    // shows.
    private void filterMenu()
    {
        if (!isFiltering())
        {
            return;
        }

        Menu menu = client.getMenu();
        MenuEntry[] entries = menu.getMenuEntries();

        Set<MenuEntry> emptiedFavourites = null;
        if (!blockedItemTeleports.isEmpty() || !blockedFairyRings.isEmpty())
        {
            for (MenuEntry entry : entries)
            {
                if (!blockedItemTeleports.isEmpty())
                {
                    filterSubMenu(entry);
                }
                if (filterFairyRingFavourites(entry))
                {
                    if (emptiedFavourites == null)
                    {
                        emptiedFavourites = new HashSet<>();
                    }
                    emptiedFavourites.add(entry);
                }
            }
        }

        MenuEntry[] filtered = null;
        int kept = 0;
        for (int i = 0; i < entries.length; i++)
        {
            MenuEntry entry = entries[i];
            if (isBlocked(entry) || (emptiedFavourites != null && emptiedFavourites.contains(entry)))
            {
                if (filtered == null)
                {
                    filtered = new MenuEntry[entries.length - 1];
                    System.arraycopy(entries, 0, filtered, 0, i);
                    kept = i;
                }
            }
            else if (filtered != null)
            {
                filtered[kept++] = entry;
            }
        }

        if (filtered != null)
        {
            if (log.isDebugEnabled())
            {
                log.debug("[menu] opened menu filtered, {} of {} entries kept", kept, entries.length);
            }
            menu.setMenuEntries(kept == filtered.length ? filtered : Arrays.copyOf(filtered, kept));
        }
    }

    private boolean isBlocked(MenuEntry entry)
    {
        variantKnown = false;
        entryOption = null;
        return isBlockedSpell(entry) || isBlockedMinigame(entry) || isBlockedItemTeleport(entry)
            || isBlockedMountedJewellery(entry) || isBlockedJewelleryBox(entry) || isBlockedItemList(entry)
            || isBlockedCanoe(entry) || isBlockedEntryPortal(entry) || isBlockedLeverEntry(entry)
            || isBlockedLeverDestination(entry) || isBlockedSpiritTree(entry)
            || isBlockedSpiritTreePrevious(entry) || isBlockedGlider(entry) || isBlockedGliderPrevious(entry)
            || isBlockedQuetzalMap(entry) || isBlockedQuetzalRoute(entry) || isBlockedQuetzalPrevious(entry)
            || isBlockedWhistleSignal(entry) || isBlockedMinecart(entry) || isBlockedCharter(entry)
            || isBlockedCharterPrevious(entry) || isBlockedShip(entry) || isBlockedBoat(entry)
            || isBlockedBoatList(entry) || isBlockedFossilIsland(entry) || isBlockedMushtree(entry) || isBlockedMountainGuide(entry)
            || isBlockedFairyRingConfirm(entry) || isBlockedFairyRingOption(entry);
    }

    private int entryVariantId(MenuEntry entry)
    {
        if (!variantKnown)
        {
            entryVariantId = variantId(entry.getIdentifier());
            variantKnown = true;
        }
        return entryVariantId;
    }

    // Only for the matchers that isBlocked alone calls, as only isBlocked resets it.
    private String entryOption(MenuEntry entry)
    {
        if (entryOption == null)
        {
            entryOption = plainText(entry.getOption());
        }
        return entryOption;
    }

    // The Favourites rows sit on a submenu of the ring's Favourites option.
    // Returns true when every row was removed, so the parent goes with them.
    private boolean filterFairyRingFavourites(MenuEntry entry)
    {
        Menu sub = entry.getSubMenu();
        if (sub == null || blockedFairyRings.isEmpty() || !isFairyRingObject(entry)
            || !FAIRY_RING_FAVOURITES.equals(plainText(entry.getOption())))
        {
            return false;
        }

        MenuEntry[] subEntries = sub.getMenuEntries();
        int kept = keepRows(sub, subEntries, this::isBlockedFairyRingOption);
        if (kept < 0)
        {
            return false;
        }
        if (log.isDebugEnabled())
        {
            log.debug("[menu] favourites submenu filtered, {} of {} rows kept", kept, subEntries.length);
        }
        return kept == 0;
    }

    // Sets the submenu to the rows the predicate does not block, allocating only once a row is
    // blocked. Returns the number of rows kept, or -1 when none was blocked.
    private static int keepRows(Menu sub, MenuEntry[] rows, Predicate<MenuEntry> blocked)
    {
        MenuEntry[] kept = null;
        int count = 0;
        for (int i = 0; i < rows.length; i++)
        {
            if (blocked.test(rows[i]))
            {
                if (kept == null)
                {
                    kept = new MenuEntry[rows.length - 1];
                    System.arraycopy(rows, 0, kept, 0, i);
                    count = i;
                }
            }
            else if (kept != null)
            {
                kept[count++] = rows[i];
            }
        }

        if (kept == null)
        {
            return -1;
        }
        sub.setMenuEntries(count == kept.length ? kept : Arrays.copyOf(kept, count));
        return count;
    }

    // Rub carries its destinations on a submenu rather than in the top level
    // array, so it is walked separately. Rub itself is never a destination and
    // is left alone even if every destination beneath it is blocked.
    // A submenu line carries only its destination text, the item name sits on
    // the parent, so the item is resolved there and the lines are matched by
    // option alone. Rub and the other parent options never match a destination.
    private void filterSubMenu(MenuEntry entry)
    {
        Menu sub = entry.getSubMenu();
        if (sub == null)
        {
            return;
        }

        String target = entry.getTarget();
        Item parent = target == null ? null : Item.forTarget(Text.removeTags(target));

        MenuEntry[] subEntries = sub.getMenuEntries();
        int kept = keepRows(sub, subEntries, subEntry -> isBlockedSubMenuLine(parent, subEntry) || isBlockedItemTeleport(subEntry));
        if (kept >= 0 && log.isDebugEnabled())
        {
            log.debug("[menu] submenu of {} filtered, {} of {} lines kept", target, kept, subEntries.length);
        }
    }

    private boolean isBlockedSubMenuLine(Item parent, MenuEntry subEntry)
    {
        if (parent == null)
        {
            return false;
        }

        String option = subEntry.getOption();
        if (option == null)
        {
            return false;
        }

        return isBlockedTeleportOf(parent, keyOf(option));
    }

    // True when the option key names a blocked destination of the item.
    private boolean isBlockedTeleportOf(Item item, String key)
    {
        List<ItemTeleport> named = blockedTeleportsByOption.get(key);
        if (named == null)
        {
            return false;
        }

        for (ItemTeleport teleport : named)
        {
            if (teleport.getItem() == item)
            {
                return true;
            }
        }
        return false;
    }

    @Subscribe
    public void onMenuOptionClicked(MenuOptionClicked event)
    {
        if (log.isDebugEnabled())
        {
            int clickedGroup = WidgetUtil.componentToInterface(event.getMenuEntry().getParam1());
            if (clickedGroup == InterfaceID.MENU || clickedGroup == InterfaceID.MENU_NEW)
            {
                logListClick(event.getMenuEntry());
            }
        }
        if (isDialogueBlocking() && isBlockedDialogueClick(event))
        {
            if (log.isDebugEnabled())
            {
                log.debug("[click] consumed dialogue click option={} target={}", event.getMenuOption(), event.getMenuTarget());
            }
            event.consume();
        }
        // A click that does nothing, also one another plugin consumed, keeps the
        // remembered transport for the open chat.
        if (event.isConsumed())
        {
            return;
        }
        // Menu Entry Swapper copies a submenu line to the top after the menu is
        // filtered, so a left-click on a blocked entry is stopped here.
        if (isFiltering() && isBlocked(event.getMenuEntry()))
        {
            if (log.isDebugEnabled())
            {
                log.debug("[click] consumed blocked click option={} target={}", event.getMenuOption(), event.getMenuTarget());
            }
            event.consume();
            return;
        }
        rememberTransport(event.getMenuEntry());
    }

    // The chat of a ship NPC and the picker of a boat do not say who opened
    // them, so the NPC or boat clicked last is remembered until the next click
    // outside a dialogue, and a boat also until its picker closes.
    private void rememberTransport(MenuEntry entry)
    {
        // These close no dialogue, so the chat in progress is still the remembered one.
        if (isDialogueAction(entry) || entry.getType() == MenuAction.CANCEL
            || EXAMINE_OPTION.equals(entry.getOption()) || isSideTab(entry))
        {
            return;
        }

        if (log.isDebugEnabled() && (remembered.pickerNetwork != null || !remembered.talkLegs.isEmpty()))
        {
            log.debug("[transport] forgot network={} legs={} on click type={} option={} param1={}",
                remembered.pickerNetwork, remembered.talkLegs, entry.getType(), entry.getOption(), entry.getParam1());
        }
        remembered.reset();
        if (!blockedItemTeleports.isEmpty())
        {
            remembered.listItem = listItemOf(entry);
        }

        MenuAction action = entry.getType();
        if (NPC_OPTIONS.contains(action))
        {
            if (!blockedShipLegs.isEmpty())
            {
                for (Ship.Leg leg : Ship.Leg.values())
                {
                    if (npcMatches(entry, leg::isLegNpc))
                    {
                        if (log.isDebugEnabled())
                        {
                            log.debug("[transport] ship npc clicked, remembered leg={}", leg);
                        }
                        remembered.talkLegs.add(leg);
                    }
                }
            }
            if (!blockedBoats.isEmpty())
            {
                for (Boat.Network network : Boat.Network.values())
                {
                    if (npcMatches(entry, network::isTalkNpc))
                    {
                        if (log.isDebugEnabled())
                        {
                            log.debug("[transport] boat npc clicked, remembered network={}", network);
                        }
                        remembered.pickerNetwork = network;
                    }
                }
            }
            remembered.mountainGuideChat = !blockedMountainGuides.isEmpty() && npcMatches(entry, MountainGuide::isQuidamortemGuide);
            if (remembered.mountainGuideChat)
            {
                if (log.isDebugEnabled())
                {
                    NPC npc = entry.getNpc();
                    NPCComposition variant = npc.getTransformedComposition();
                    log.debug("[transport] mountain guide clicked id={} variant={}, chat lines watched",
                        npc.getId(), variant == null ? null : variant.getId());
                }
            }
            else if (!blockedMountainGuides.isEmpty() && npcMatches(entry, MountainGuide::isVarlamoreGuide))
            {
                remembered.varlamoreGuideChat = isFollowBlockedFrom(entry.getNpc());
                if (log.isDebugEnabled())
                {
                    log.debug("[transport] varlamore guide clicked x={}, follow yes blocked={}",
                        entry.getNpc().getWorldLocation().getX(), remembered.varlamoreGuideChat);
                }
            }
        }
        else if (OBJECT_OPTIONS.contains(action) && (!blockedBoats.isEmpty() || !blockedFossilIsland.isEmpty()))
        {
            int objectId = entry.getIdentifier();
            int variantId = variantId(objectId);
            String option = plainText(entry.getOption());
            for (Boat.Network network : Boat.Network.values())
            {
                if (network.opensPicker(objectId, option) || network.opensPicker(variantId, option))
                {
                    if (log.isDebugEnabled())
                    {
                        log.debug("[transport] boat object clicked, remembered network={} option={}", network, option);
                    }
                    remembered.pickerNetwork = network;
                }
            }
            remembered.fossilPicker = FossilIsland.opensPicker(objectId, option) || FossilIsland.opensPicker(variantId, option);
            if (remembered.fossilPicker)
            {
                if (log.isDebugEnabled())
                {
                    log.debug("[transport] fossil island rowboat clicked, option={}", option);
                }
            }
        }
    }

    // The item whose destination list the click opens: a mounted pendant or talisman, or an item
    // that is rubbed. Null for any other click.
    private static Item listItemOf(MenuEntry entry)
    {
        MenuAction action = entry.getType();
        if (OBJECT_OPTIONS.contains(action))
        {
            List<Item> items = MountedJewellery.itemsOf(entry.getIdentifier());
            return items.size() == 1 && MOUNTED_LIST_KEY.equals(keyOf(entry.getOption())) ? items.get(0) : null;
        }
        if ((action == MenuAction.CC_OP || action == MenuAction.CC_OP_LOW_PRIORITY)
            && RUB_OPTION.equals(entry.getOption()) && entry.getTarget() != null)
        {
            return Item.forTarget(Text.removeTags(entry.getTarget()));
        }
        return null;
    }

    private static boolean isDialogueAction(MenuEntry entry)
    {
        return entry.getType() == MenuAction.WIDGET_CONTINUE
            || entry.getParam1() == InterfaceID.Chatmenu.OPTIONS
            || isListLineEntry(entry);
    }

    // The side tabs sit on the frame around the game, which has its own interface per layout.
    private static boolean isSideTab(MenuEntry entry)
    {
        if (entry.getType() != MenuAction.CC_OP)
        {
            return false;
        }
        int group = WidgetUtil.componentToInterface(entry.getParam1());
        return group == InterfaceID.TOPLEVEL || group == InterfaceID.TOPLEVEL_OSRS_STRETCH || group == InterfaceID.TOPLEVEL_PRE_EOC;
    }

    // A click on the boat can close an older dialogue before the picker opens,
    // so only a close that follows the picker's opening forgets the boat.
    @Subscribe
    public void onWidgetLoaded(WidgetLoaded event)
    {
        if (event.getGroupId() == InterfaceID.CHARTERING_MENU_SIDE)
        {
            if (log.isDebugEnabled())
            {
                log.debug("[charter] chartering menu loaded");
            }
            charterMenuLoaded = true;
        }
        if (remembersPicker() && isPickerGroup(event.getGroupId()))
        {
            remembered.pickerOpened = true;
        }
        // A script fills the chat options after the group loads, so the lines
        // are logged on the first client tick that has them.
        if (remembered.mountainGuideChat && event.getGroupId() == InterfaceID.CHATMENU && log.isDebugEnabled()
            && !logMountainGuidePickerLines())
        {
            clientThread.invokeLater((BooleanSupplier) this::logMountainGuidePickerLines);
        }
        if (event.getGroupId() == InterfaceID.CHATMENU && log.isDebugEnabled() && !logChatMenuLines())
        {
            clientThread.invokeLater((BooleanSupplier) this::logChatMenuLines);
        }
        // Scripts fill a picker's lines after its group loads, so the key snapshot is read on the
        // client ticks after the load until the open pickers carry their lines.
        if (setPickerOpen(event.getGroupId(), true) && isKeyBlocking())
        {
            snapshotRetries = 0;
            clientThread.invokeLater((BooleanSupplier) this::refreshLoadedPickers);
        }
    }

    // True once the open pickers' lines are in the key snapshot, or after about a second of
    // client ticks for a picker that never fills.
    private boolean refreshLoadedPickers()
    {
        refreshKeySnapshot();
        return openPickersFilled() || ++snapshotRetries >= SNAPSHOT_RETRIES;
    }

    // Marks a picker group open or closed, and returns false for any other group.
    private boolean setPickerOpen(int groupId, boolean open)
    {
        switch (groupId)
        {
            case InterfaceID.CHATMENU:
                chatMenuOpen = open;
                return true;
            case InterfaceID.MENU:
                menuOpen = open;
                return true;
            case InterfaceID.MENU_NEW:
                menuNewOpen = open;
                return true;
            case InterfaceID.FOSSIL_MUSHTREES:
                mushtreeOpen = open;
                return true;
            case InterfaceID.POH_JEWELLERY_BOX:
                jewelleryBoxOpen = open;
                return true;
            case InterfaceID.CHARTERING_MENU_SIDE:
                return true;
            default:
                return false;
        }
    }

    @Subscribe
    public void onGameStateChanged(GameStateChanged event)
    {
        GameState state = event.getGameState();
        if (state == GameState.LOGIN_SCREEN || state == GameState.HOPPING)
        {
            chatMenuOpen = false;
            menuOpen = false;
            menuNewOpen = false;
            mushtreeOpen = false;
            jewelleryBoxOpen = false;
            charterMenuLoaded = false;
            keySnapshot = KeySnapshot.EMPTY;
        }
    }

    // True once the chat menu lines are logged or the chat is gone.
    private boolean logChatMenuLines()
    {
        Widget options = client.getWidget(InterfaceID.Chatmenu.OPTIONS);
        if (options == null)
        {
            return true;
        }
        Widget[] lines = options.getDynamicChildren();
        if (lines == null || lines.length == 0)
        {
            return false;
        }
        String[] texts = new String[lines.length];
        for (int i = 0; i < lines.length; i++)
        {
            texts[i] = lines[i] == null ? "" : plainText(lines[i].getText());
        }
        log.debug("[dialog] chat menu lines={} rubItem={} network={} legs={}", Arrays.toString(texts),
            dialogueItem(lineKeys(lines)), remembered.pickerNetwork, remembered.talkLegs);
        return true;
    }

    // True once the Mountain Guide picker lines are logged or the chat is gone,
    // false while its options are not filled yet.
    private boolean logMountainGuidePickerLines()
    {
        Widget options = client.getWidget(InterfaceID.Chatmenu.OPTIONS);
        if (!remembered.mountainGuideChat || options == null)
        {
            return true;
        }
        Widget[] lines = options.getDynamicChildren();
        if (lines == null || lines.length == 0)
        {
            return false;
        }
        String[] texts = new String[lines.length];
        for (int i = 0; i < lines.length; i++)
        {
            texts[i] = lines[i] == null ? "" : plainText(lines[i].getText());
        }
        log.debug("[transport] mountain guide picker lines={}", Arrays.toString(texts));
        return true;
    }

    @Subscribe
    public void onWidgetClosed(WidgetClosed event)
    {
        if (event.getGroupId() == InterfaceID.CHARTERING_MENU_SIDE)
        {
            charterMenuLoaded = false;
        }
        if (event.getGroupId() == InterfaceID.MENU || event.getGroupId() == InterfaceID.MENU_NEW
            || event.getGroupId() == InterfaceID.FOSSIL_MUSHTREES)
        {
            loggedList = null;
            loggedMapButton = null;
            loggedMushtreeLine = -1;
            loggedMushtreeLabel = null;
        }
        // The closed picker's lines leave the snapshot before the next key press.
        if (setPickerOpen(event.getGroupId(), false))
        {
            refreshKeySnapshot();
        }
        if (remembered.pickerOpened && isPickerGroup(event.getGroupId()))
        {
            if (log.isDebugEnabled())
            {
                log.debug("[picker] closed, remembered boat or item forgotten");
            }
            remembered.resetPicker();
        }
    }

    private boolean remembersPicker()
    {
        return remembered.listItem != null || remembersBoatPicker();
    }

    // True when the boat clicked last opens a picker, which may be on the shared list interface.
    private boolean remembersBoatPicker()
    {
        Boat.Network network = remembered.pickerNetwork;
        return remembered.fossilPicker || (network != null && network.hasPicker());
    }

    private static boolean isPickerGroup(int groupId)
    {
        return groupId == InterfaceID.CHATMENU || groupId == InterfaceID.MENU || groupId == InterfaceID.MENU_NEW;
    }

    // The number keys pick a dialogue line, and the number and letter keys a
    // spirit tree, minecart, charter, boat, mushtree, item or jewellery box line,
    // without going through MenuOptionClicked. The pressed key and the typed key arrive as separate
    // events, so consuming one does not suppress the other and both are taken.
    // Both run on the AWT thread and only read the key snapshot.
    @Override
    public void keyPressed(KeyEvent e)
    {
        consumeIfBlockedKey(e);
    }

    @Override
    public void keyTyped(KeyEvent e)
    {
        consumeIfBlockedKey(e);
    }

    @Override
    public void keyReleased(KeyEvent e)
    {
    }

    // Consumes a number key that picks a blocked dialogue or mushtree line, and a shortcut key
    // that picks a blocked list line, from the snapshot alone. Each picker logs its first match.
    private void consumeIfBlockedKey(KeyEvent e)
    {
        KeySnapshot snapshot = keySnapshot;
        KeyLine[] lines = snapshot.lines;
        if (lines.length == 0)
        {
            return;
        }

        int digit = digitOf(e);
        String digitKey = digit > 0 ? String.valueOf(digit) : null;
        String label = keyLabel(e);
        int matched = 0;
        for (KeyLine line : lines)
        {
            boolean byDigit = line.source == KEY_DIALOGUE || line.source == KEY_MUSHTREE;
            boolean hit = byDigit ? line.key.equals(digitKey) : line.key.equalsIgnoreCase(label);
            int bit = 1 << line.source;
            if (!hit || (matched & bit) != 0)
            {
                continue;
            }

            matched |= bit;
            if (log.isDebugEnabled() && isFirstKeyLog(snapshot, line))
            {
                if (line.source == KEY_DIALOGUE)
                {
                    log.debug("[key] consumed dialogue digit {}", digit);
                }
                else if (line.source == KEY_MUSHTREE)
                {
                    log.debug("[key] consumed mushtree key {} on label {}", digit, line.text);
                }
                else
                {
                    log.debug("[key] consumed list key {} on line {}", label, line.text);
                }
            }
            e.consume();
        }
    }

    // True the first time a line of this snapshot is consumed; the snapshot is replaced when a
    // picker opens or closes, which starts the log afresh.
    private boolean isFirstKeyLog(KeySnapshot snapshot, KeyLine line)
    {
        if (snapshot != loggedKeySnapshot)
        {
            loggedKeySnapshot = snapshot;
            loggedKeyLines.clear();
        }
        return loggedKeyLines.add(line);
    }

    // True when any picker's keys can be blocked, so its snapshot is worth reading.
    private boolean isKeyBlocking()
    {
        return isDialogueBlocking() || !blockedSpiritTrees.isEmpty() || !blockedMinecartStations.isEmpty()
            || !blockedCharterPorts.isEmpty() || remembersPicker() || !blockedMushtrees.isEmpty();
    }

    // Reads the blocked lines of the open pickers, with their shortcut keys, into the snapshot the
    // key listener reads. Runs on the client thread.
    private void refreshKeySnapshot()
    {
        if (!chatMenuOpen && !menuOpen && !menuNewOpen && !charterMenuLoaded && !mushtreeOpen
            && !jewelleryBoxOpen)
        {
            keySnapshot = KeySnapshot.EMPTY;
            return;
        }

        List<KeyLine> blocked = new ArrayList<>();
        if (chatMenuOpen && isDialogueBlocking())
        {
            addBlockedDialogueDigits(blocked);
        }
        boolean list = menuOpen || menuNewOpen;
        if (list && !blockedSpiritTrees.isEmpty())
        {
            addBlockedListLines(blocked, KEY_SPIRIT_TREE, spiritTreeLines(), this::isBlockedSpiritTreeLine);
        }
        if (list && !blockedMinecartStations.isEmpty())
        {
            addBlockedListLines(blocked, KEY_MINECART, minecartLines(), this::isBlockedMinecartLine);
        }
        if (charterMenuLoaded && !blockedCharterPorts.isEmpty())
        {
            addBlockedListLines(blocked, KEY_CHARTER, charterLines(), line -> isBlockedCharterPort(listText(line)));
        }
        if (list && remembersBoatPicker())
        {
            addBlockedListLines(blocked, KEY_BOAT, boatPickerLines(), line -> isBlockedBoatLine(listText(line)));
        }
        if (mushtreeOpen && !blockedMushtrees.isEmpty())
        {
            addBlockedMushtreeLines(blocked);
        }
        if (list && remembered.listItem != null)
        {
            Item item = remembered.listItem;
            addBlockedListLines(blocked, KEY_ITEM, itemListLines(), line -> isBlockedItemLine(item, line));
        }
        if (jewelleryBoxOpen && !blockedItemTeleports.isEmpty())
        {
            addBlockedJewelleryBoxLines(blocked);
        }
        keySnapshot = blocked.isEmpty() ? KeySnapshot.EMPTY : new KeySnapshot(blocked.toArray(new KeyLine[0]));
    }

    // True when every open picker carries its lines, and a list its title as well.
    private boolean openPickersFilled()
    {
        // The first child is the title, so the chat counts as filled once the line after it has text.
        if (chatMenuOpen && !hasChatOptionText(client.getWidget(InterfaceID.Chatmenu.OPTIONS)))
        {
            return false;
        }
        // Teleport Maps hides each picker's root while it builds its map and shows it a tick
        // later, and no lines are read while the root is hidden.
        Widget frame = menuOpen ? client.getWidget(InterfaceID.Menu.LJ_LAYER2) : null;
        if (menuOpen && (frame == null || frame.isHidden()
            || !hasChildren(client.getWidget(InterfaceID.Menu.LJ_LAYER1))
            || !hasTitle(frame, NOT_EMPTY)))
        {
            return false;
        }
        Widget universe = menuNewOpen ? client.getWidget(InterfaceID.MenuNew.UNIVERSE) : null;
        if (menuNewOpen && (universe == null || universe.isHidden()
            || !hasChildren(client.getWidget(InterfaceID.MenuNew.TEXT))
            || !hasTitle(client.getWidget(InterfaceID.MenuNew.TITLE), NOT_EMPTY)))
        {
            return false;
        }
        if (charterMenuLoaded && !hasChildren(client.getWidget(InterfaceID.CharteringMenuSide.LIST_CONTENT)))
        {
            return false;
        }
        // The amulet of glory's part is filled last.
        if (jewelleryBoxOpen && !hasChildren(client.getWidget(InterfaceID.PohJewelleryBox.GLORY)))
        {
            return false;
        }
        if (mushtreeOpen)
        {
            Widget picker = client.getWidget(InterfaceID.FossilMushtrees.UNIVERSE);
            if (picker == null || picker.isHidden())
            {
                return false;
            }
            String label = mushtreeLabel(0);
            return label != null && !label.isEmpty();
        }
        return true;
    }

    private static boolean hasChildren(Widget widget)
    {
        Widget[] children = widget == null ? null : widget.getDynamicChildren();
        return children != null && children.length > 0;
    }

    private boolean isDialogueBlocking()
    {
        return isDestinationDialogueBlocking() || isTransportDialogueBlocking();
    }

    // The rat pit, jewellery and Soul Wars portal dialogues.
    private boolean isDestinationDialogueBlocking()
    {
        return !blockedRatPits.isEmpty() || !blockedItemTeleports.isEmpty() || !blockedPortals.isEmpty();
    }

    // The charter confirm dialogue, ship and Mountain Guide chats and boat pickers.
    private boolean isTransportDialogueBlocking()
    {
        return !blockedCharterPorts.isEmpty() || !blockedShipLegs.isEmpty() || !blockedBoats.isEmpty()
            || !blockedFossilIsland.isEmpty() || !blockedMountainGuides.isEmpty();
    }

    private static int digitOf(KeyEvent e)
    {
        char ch = e.getKeyChar();
        if (ch >= '1' && ch <= '9')
        {
            return ch - '0';
        }

        int code = e.getKeyCode();
        if (code >= KeyEvent.VK_1 && code <= KeyEvent.VK_9)
        {
            return code - KeyEvent.VK_0;
        }
        if (code >= KeyEvent.VK_NUMPAD1 && code <= KeyEvent.VK_NUMPAD9)
        {
            return code - KeyEvent.VK_NUMPAD0;
        }
        return -1;
    }

    // Adds the digits that pick a blocked line of the open chat options. A rat pit, jewellery or
    // portal dialogue's title takes a child slot of its own, so its digits count from the first
    // child whose text matches a known destination line rather than from a fixed index. The charter
    // confirm dialogue, ship and Mountain Guide chats and boat pickers count only the children that
    // carry a click option, which leaves the title out.
    private void addBlockedDialogueDigits(List<KeyLine> out)
    {
        Widget options = client.getWidget(InterfaceID.Chatmenu.OPTIONS);
        Widget[] lines = options == null ? null : options.getDynamicChildren();
        if (lines == null || lines.length == 0)
        {
            return;
        }

        if (isDestinationDialogueBlocking())
        {
            String[] keys = lineKeys(lines);
            Item item = dialogueItem(keys);
            boolean portal = isPortalDialogue(keys);
            int firstOptionIndex = -1;
            for (int i = 0; i < keys.length; i++)
            {
                if (matchesAnyDialogueLine(item, portal, keys[i]))
                {
                    firstOptionIndex = i;
                    break;
                }
            }
            for (int digit = 1; firstOptionIndex >= 0 && digit <= 9 && firstOptionIndex + digit - 1 < keys.length; digit++)
            {
                String key = keys[firstOptionIndex + digit - 1];
                if (isBlockedDialogueLine(item, portal, key))
                {
                    out.add(new KeyLine(KEY_DIALOGUE, String.valueOf(digit), key));
                }
            }
        }

        if (isTransportDialogueBlocking())
        {
            // The first child is the title, so the digits count the lines after it that carry text.
            int count = 0;
            for (int i = 1; i < lines.length && count < 9; i++)
            {
                Widget line = lines[i];
                if (line == null || plainText(line.getText()).isEmpty())
                {
                    continue;
                }
                count++;
                if (isBlockedTransportLine(lines, line.getText()))
                {
                    out.add(new KeyLine(KEY_DIALOGUE, String.valueOf(count), plainText(line.getText())));
                }
            }
        }
    }

    // The comparison key of each line's text, empty for a missing line.
    private static String[] lineKeys(Widget[] lines)
    {
        String[] keys = new String[lines.length];
        for (int i = 0; i < lines.length; i++)
        {
            keys[i] = lines[i] == null ? "" : keyOf(lines[i].getText());
        }
        return keys;
    }

    // The item whose rub dialogue the lines belong to, or null when they belong to none. The
    // dialogue carries no marker of the item that opened it, and a portal or an NPC can offer a
    // place a piece of jewellery also travels to, so the lines are read as a rub dialogue only when
    // one item accounts for more of them than any other item and for more than one of them. Every
    // item offers at least two destinations, while a dialogue that only shares a place name offers
    // one.
    private static Item dialogueItem(String[] keys)
    {
        Item item = null;
        int most = 0;
        boolean tied = false;

        for (Item candidate : ITEMS)
        {
            if (!candidate.hasRubDialogue())
            {
                continue;
            }

            int count = 0;
            for (String key : keys)
            {
                if (ItemTeleport.matchesDialogueKey(candidate, key))
                {
                    count++;
                }
            }

            if (count > most)
            {
                item = candidate;
                most = count;
                tied = false;
            }
            else if (count == most && count > 0)
            {
                tied = true;
            }
        }

        return most > 1 && !tied ? item : null;
    }

    // True when the lines are the Soul Wars portal dialogue. That dialogue carries no marker of its
    // own either, and one of the two places it offers is a jewellery destination as well, so it is
    // only recognised when both of them are present.
    private static boolean isPortalDialogue(String[] keys)
    {
        for (SoulWarsPortal destination : SoulWarsPortal.values())
        {
            boolean present = false;
            for (String key : keys)
            {
                if (destination.getOptionKey().equals(key))
                {
                    present = true;
                    break;
                }
            }
            if (!present)
            {
                return false;
            }
        }
        return true;
    }

    // The key is the line's text as made by keyOf.
    private static boolean matchesAnyDialogueLine(Item item, boolean portal, String key)
    {
        if (key.isEmpty())
        {
            return false;
        }

        for (Minigame.RatPit pit : Minigame.RatPit.values())
        {
            if (pit.getOptionKey().equals(key))
            {
                return true;
            }
        }
        if (portal)
        {
            for (SoulWarsPortal destination : SoulWarsPortal.values())
            {
                if (destination.getOptionKey().equals(key))
                {
                    return true;
                }
            }
        }
        return item != null && ItemTeleport.matchesDialogueKey(item, key);
    }

    // True when the key, the line's text as made by keyOf, is a blocked line of the dialogue it
    // was read from.
    private boolean isBlockedDialogueLine(Item item, boolean portal, String key)
    {
        if (key.isEmpty())
        {
            return false;
        }

        for (Minigame.RatPit pit : blockedRatPits)
        {
            if (pit.getOptionKey().equals(key))
            {
                return true;
            }
        }
        if (portal)
        {
            for (SoulWarsPortal destination : blockedPortals)
            {
                if (destination.getOptionKey().equals(key))
                {
                    return true;
                }
            }
        }
        return isBlockedTeleportOf(item, key);
    }

    private static boolean matchesKey(String key, String line)
    {
        return !line.isEmpty() && key.equals(StripAndLowercase.of(line));
    }

    private static String plainText(String text)
    {
        return text == null ? "" : Text.removeTags(text).trim();
    }

    // The comparison key of a widget or menu text, with its tags removed.
    private static String keyOf(String text)
    {
        return text == null ? "" : StripAndLowercase.of(Text.removeTags(text));
    }

    private boolean isBlockedFairyRingConfirm(MenuEntry entry)
    {
        if (blockedFairyRings.isEmpty())
        {
            return false;
        }

        MenuAction action = entry.getType();
        if (action != MenuAction.CC_OP && action != MenuAction.CC_OP_LOW_PRIORITY)
        {
            return false;
        }
        if (entry.getParam1() != InterfaceID.Fairyrings.CONFIRM)
        {
            return false;
        }

        FairyRing ring = FairyRing.fromDials(
            client.getVarbitValue(VarbitID.FAIRYRING_1),
            client.getVarbitValue(VarbitID.FAIRYRING_2),
            client.getVarbitValue(VarbitID.FAIRYRING_3));
        return ring != null && blockedFairyRings.contains(ring);
    }

    // True for a click option on a fairy ring object whose menu carries Zanaris, Last and Favourites.
    private static boolean isFairyRingObject(MenuEntry entry)
    {
        int objectId = entry.getIdentifier() & 0xFFFF;
        return (objectId == ObjectID.FAIRYRING_MINORHUB || objectId == ObjectID.FAIRYRING_HOMEHUB)
            && OBJECT_OPTIONS.contains(entry.getType());
    }

    // The text before the code is a name the player chose, so only the
    // trailing code is read, bracketed or bare.
    private static FairyRing fairyRingOf(String option)
    {
        Matcher matcher = FAIRY_RING_CODE.matcher(option);
        return matcher.find() ? FairyRing.valueOf(matcher.group(1)) : null;
    }

    // The ring object's Zanaris, Last and Favourites rows. A submenu row
    // carries the object id in its low 16 bits.
    private boolean isBlockedFairyRingOption(MenuEntry entry)
    {
        if ((blockedFairyRings.isEmpty() && !blockFairyRingPrevious) || !isFairyRingObject(entry))
        {
            return false;
        }

        String option = plainText(entry.getOption());
        if (FAIRY_RING_ZANARIS.equals(option))
        {
            return blockedFairyRings.contains(FairyRing.BKS);
        }

        // Only the ring's own Last option, not a favourite labelled that way.
        if ((blockFairyRingPrevious || allowMode) && option.startsWith(FAIRY_RING_LAST)
            && entry.getIdentifier() <= 0xFFFF)
        {
            return blockFairyRingPrevious;
        }
        FairyRing ring = fairyRingOf(option);
        return ring != null && blockedFairyRings.contains(ring);
    }

    // CC_OP_LOW_PRIORITY carries op index 6 and above, where the alternate
    // destinations sit (Varrock Configure, house Group entries, Camelot
    // Toggle-location), so matching CC_OP alone would leave them clickable.
    private boolean isBlockedSpell(MenuEntry entry)
    {
        if (blockedSpellComponents.isEmpty())
        {
            return false;
        }

        MenuAction action = entry.getType();
        if (action != MenuAction.CC_OP && action != MenuAction.CC_OP_LOW_PRIORITY)
        {
            return false;
        }

        int component = entry.getParam1();
        return WidgetUtil.componentToInterface(component) == SPELLBOOK && blockedSpellComponents.contains(component);
    }

    // The canoe map carries its Travel to option on the destination frame
    // rather than on the map pin, and the two maps frame their destinations in
    // a different order, so the place is read from the option text. The
    // interface check keeps those words off anything outside the map.
    private boolean isBlockedCanoe(MenuEntry entry)
    {
        if (blockedCanoes.isEmpty())
        {
            return false;
        }

        MenuAction action = entry.getType();
        if (action != MenuAction.CC_OP && action != MenuAction.CC_OP_LOW_PRIORITY)
        {
            return false;
        }

        int group = WidgetUtil.componentToInterface(entry.getParam1());
        if (group != CANOE_MAP_LUM && group != CANOE_MAP_DOUGNE)
        {
            return false;
        }

        String option = StripAndLowercase.of(entryOption(entry));
        if (option.isEmpty())
        {
            return false;
        }

        for (CanoeDestination destination : blockedCanoes)
        {
            if (option.contains(destination.getDestinationKey()))
            {
                return true;
            }
        }
        return false;
    }

    // Every spirit tree opens the same destination list on an interface that
    // other lists share, so the title is checked before a line is read. The
    // lines are made by script, so the destination is read from the line the
    // entry sits on rather than from a fixed position. A map button another
    // plugin draws over the list names its destination in the entry's target.
    private boolean isBlockedSpiritTree(MenuEntry entry)
    {
        if (blockedSpiritTrees.isEmpty())
        {
            return false;
        }

        if (isListLineEntry(entry))
        {
            String line = entryLine(entry, spiritTreeLines());
            return line != null && isBlockedSpiritTreeLine(line);
        }
        return isMapButtonEntry(entry) && spiritTreeLines() != null && isBlockedMapButton(entry, this::isBlockedSpiritTreeLine);
    }

    // Every conductor and minecart opens the same station list, drawn on the
    // interface the spirit tree list uses, so it is read the same way under a
    // title of its own.
    private boolean isBlockedMinecart(MenuEntry entry)
    {
        if (blockedMinecartStations.isEmpty())
        {
            return false;
        }

        if (isListLineEntry(entry))
        {
            String line = entryLine(entry, minecartLines());
            return line != null && isBlockedMinecartLine(line);
        }
        return isMapButtonEntry(entry) && minecartLines() != null && isBlockedMapButton(entry, this::isBlockedMinecartLine);
    }

    // True when an entry sits on a line of the classic or the modern list.
    private static boolean isListLineEntry(MenuEntry entry)
    {
        return entry.getParam1() == InterfaceID.Menu.LJ_LAYER1 || entry.getParam1() == InterfaceID.MenuNew.TEXT;
    }

    // True when an entry is the Travel option of a button that a map drawn over the classic or the
    // modern list adds to the list's root layer.
    private static boolean isMapButtonEntry(MenuEntry entry)
    {
        return (entry.getParam1() == InterfaceID.Menu.LJ_LAYER2 || entry.getParam1() == InterfaceID.MenuNew.INFINITE)
            && TRAVEL_OPTION.equals(entry.getOption());
    }

    // A map button's target is the destination's name.
    private boolean isBlockedMapButton(MenuEntry entry, Predicate<String> blocked)
    {
        String destination = plainText(entry.getTarget());
        if (!blocked.test(destination))
        {
            return false;
        }
        logMapButton(destination, WidgetUtil.componentToInterface(entry.getParam1()));
        return true;
    }

    // The menu is rebuilt while the mouse rests on a button, so a removal is logged once per button.
    private void logMapButton(String destination, int group)
    {
        if (log.isDebugEnabled() && !destination.equals(loggedMapButton))
        {
            loggedMapButton = destination;
            log.debug("[teleportmaps] removed map button {} on group {}", destination, group);
        }
    }

    // The text of the list line an entry sits on, or null when it sits on none.
    private static String entryLine(MenuEntry entry, Widget[] lines)
    {
        int index = entry.getParam0();
        if (lines == null || index < 0 || index >= lines.length || lines[index] == null)
        {
            return null;
        }
        return plainText(lines[index].getText());
    }

    // Each line prints its own shortcut, 1 to 9 and then letters, so a blocked line is kept with
    // the shortcut it prints. A list opened without shortcuts prints none and no key is taken.
    private static void addBlockedListLines(List<KeyLine> out, int source, Widget[] lines, Predicate<String> blocked)
    {
        if (lines == null)
        {
            return;
        }

        for (Widget line : lines)
        {
            if (line == null)
            {
                continue;
            }

            String text = plainText(line.getText());
            String label = listLabel(text);
            if (label != null && blocked.test(text))
            {
                out.add(new KeyLine(source, label, text));
            }
        }
    }

    // The letter or digit a key press stands for, or null when it stands for none.
    private static String keyLabel(KeyEvent e)
    {
        char ch = e.getKeyChar();
        if (Character.isLetterOrDigit(ch))
        {
            return String.valueOf(ch);
        }

        int digit = digitOf(e);
        return digit > 0 ? String.valueOf(digit) : null;
    }

    // The lines of the spirit tree list, or null when that list is not open.
    private Widget[] spiritTreeLines()
    {
        return listLines("spirit tree", title -> matchesKey(SPIRIT_TREE_TITLE_KEY, title));
    }

    // The lines of the minecart station list, or null when that list is not open.
    private Widget[] minecartLines()
    {
        return listLines("minecart", LovakengjMinecart::isTitle);
    }

    // The lines of the shared list interface, classic (187) or modern (947), or null when no list
    // with a matching title is open. A map drawn over the list by another plugin hides the lines
    // and the title but keeps their text, so only the list's root is checked for being shown.
    private Widget[] listLines(String name, Predicate<String> isTitle)
    {
        int group;
        Widget list;
        Widget frame = client.getWidget(InterfaceID.Menu.LJ_LAYER2);
        if (frame != null && !frame.isHidden())
        {
            group = InterfaceID.MENU;
            list = hasTitle(frame, isTitle) ? client.getWidget(InterfaceID.Menu.LJ_LAYER1) : null;
        }
        else
        {
            Widget universe = client.getWidget(InterfaceID.MenuNew.UNIVERSE);
            group = InterfaceID.MENU_NEW;
            list = universe != null && !universe.isHidden() && hasTitle(client.getWidget(InterfaceID.MenuNew.TITLE), isTitle)
                ? client.getWidget(InterfaceID.MenuNew.TEXT) : null;
        }
        if (list == null)
        {
            return null;
        }

        if (log.isDebugEnabled() && (!name.equals(loggedList) || group != loggedListGroup))
        {
            loggedList = name;
            loggedListGroup = group;
            log.debug("[list] {} list recognised on group {}, lines hidden={}", name, group, list.isHidden());
        }
        return list.getDynamicChildren();
    }

    // True when a title widget's own text or one of its dynamic children's matches.
    private static boolean hasTitle(Widget frame, Predicate<String> isTitle)
    {
        if (frame == null)
        {
            return false;
        }
        if (isTitle.test(plainText(frame.getText())))
        {
            return true;
        }

        Widget[] titles = frame.getDynamicChildren();
        if (titles == null)
        {
            return false;
        }

        for (Widget title : titles)
        {
            if (title != null && isTitle.test(plainText(title.getText())))
            {
                return true;
            }
        }
        return false;
    }

    // Logs what a click on the shared list interface landed on, so a list the
    // plugin does not recognise shows its title and line in the log.
    private void logListClick(MenuEntry entry)
    {
        boolean modern = WidgetUtil.componentToInterface(entry.getParam1()) == InterfaceID.MENU_NEW;
        Widget frame = client.getWidget(modern ? InterfaceID.MenuNew.TITLE : InterfaceID.Menu.LJ_LAYER2);
        Widget[] titles = frame == null ? null : frame.getDynamicChildren();
        StringBuilder titleText = new StringBuilder();
        String frameText = frame == null ? "" : plainText(frame.getText());
        if (!frameText.isEmpty())
        {
            titleText.append('[').append(frameText).append(']');
        }
        if (titles != null)
        {
            for (Widget title : titles)
            {
                String text = title == null ? "" : plainText(title.getText());
                if (!text.isEmpty())
                {
                    titleText.append('[').append(text).append(']');
                }
            }
        }
        Widget list = client.getWidget(modern ? InterfaceID.MenuNew.TEXT : InterfaceID.Menu.LJ_LAYER1);
        Widget[] lines = list == null || !isListLineEntry(entry) ? null : list.getDynamicChildren();
        log.debug("[list] click group={} option={} target={} type={} param0={} param1={} line={} titles={} "
                + "mapButton={} spiritTreeList={} minecartList={}",
            modern ? InterfaceID.MENU_NEW : InterfaceID.MENU, entry.getOption(), entry.getTarget(), entry.getType(),
            entry.getParam0(), entry.getParam1(), entryLine(entry, lines), titleText, isMapButtonEntry(entry),
            spiritTreeLines() != null, minecartLines() != null);
    }

    // The shortcut a list line prints before its text, or null when it prints none.
    private static String listLabel(String line)
    {
        int colon = line.indexOf(": ");
        return colon > 0 ? line.substring(0, colon).trim() : null;
    }

    // The text a list line prints after its shortcut.
    private static String listText(String line)
    {
        int colon = line.indexOf(": ");
        return colon > 0 ? line.substring(colon + 2) : line;
    }

    private boolean isBlockedSpiritTreeLine(String line)
    {
        SpiritTree.Destination tree = SpiritTree.Destination.forLine(listText(line));
        return tree != null && blockedSpiritTrees.contains(tree);
    }

    private boolean isBlockedMinecartLine(String line)
    {
        String station = StripAndLowercase.of(listText(line));
        if (station.isEmpty())
        {
            return false;
        }

        for (LovakengjMinecart.Station blocked : blockedMinecartStations)
        {
            if (blocked.getStationKey().equals(station))
            {
                return true;
            }
        }
        return false;
    }

    // Last-destination travels straight to the tree used last. Its entry reads
    // either Last-destination or the name of that tree. Previous Destination
    // removes it whatever it points at; a named tree is also removed by that
    // tree's own toggle in Block mode.
    // The object's name is checked so the same option elsewhere is left alone.
    private boolean isBlockedSpiritTreePrevious(MenuEntry entry)
    {
        if ((!blockSpiritTreePrevious && blockedSpiritTrees.isEmpty()) || !OBJECT_OPTIONS.contains(entry.getType()))
        {
            return false;
        }

        String option = entryOption(entry);
        boolean blocked;
        if (matchesKey(SPIRIT_TREE_PREVIOUS_KEY, option))
        {
            blocked = blockSpiritTreePrevious;
        }
        else
        {
            SpiritTree.Destination named = SpiritTree.Destination.forOption(option);
            blocked = named != null && (blockSpiritTreePrevious || (!allowMode && blockedSpiritTrees.contains(named)));
        }
        if (!blocked)
        {
            return false;
        }

        ObjectComposition composition = client.getObjectDefinition(entry.getIdentifier());
        if (composition != null && composition.getImpostorIds() != null)
        {
            composition = composition.getImpostor();
        }
        return composition != null && matchesKey(SPIRIT_TREE_OBJECT_KEY, plainText(composition.getName()));
    }

    // An object whose look depends on the player's progress reaches the menu
    // under its base id, so the id of the variant on screen is checked too.
    // Only the known base ids are looked up.
    private int variantId(int objectId)
    {
        if (objectId != WildernessLever.Destination.VARIANT_BASE_OBJECT_ID && objectId != Boat.VARIANT_BASE_OBJECT_ID
            && objectId != FossilIsland.VARIANT_BASE_OBJECT_ID)
        {
            return objectId;
        }

        ObjectComposition composition = client.getObjectDefinition(objectId);
        if (composition == null || composition.getImpostorIds() == null)
        {
            return objectId;
        }
        ObjectComposition variant = composition.getImpostor();
        return variant == null ? objectId : variant.getId();
    }

    // Every pilot opens the same map, which carries one button per
    // destination, so the button the entry sits on names the place. The
    // button ids belong to the glider map alone, so the entry type is not
    // checked.
    private boolean isBlockedGlider(MenuEntry entry)
    {
        if (blockedGliders.isEmpty())
        {
            return false;
        }

        int component = entry.getParam1();
        if (WidgetUtil.componentToInterface(component) != GLIDER_MAP)
        {
            return false;
        }

        for (GnomeGlider.Destination destination : blockedGliders)
        {
            if (destination.getComponentId() == component)
            {
                return true;
            }
        }
        return false;
    }

    // "Glider-to <place>" flies straight to the pilot's last destination.
    // Previous Destination removes it whatever it points at; a named place is
    // also removed by that place's own toggle in Block mode. The bare Glider
    // option opens the map and stays. The pilot's name is checked so the same
    // option elsewhere is left alone.
    private boolean isBlockedGliderPrevious(MenuEntry entry)
    {
        if ((!blockGliderPrevious && blockedGliders.isEmpty()) || !NPC_OPTIONS.contains(entry.getType()))
        {
            return false;
        }

        String option = entryOption(entry);
        if (!option.startsWith(GnomeGlider.PREVIOUS_PREFIX))
        {
            return false;
        }

        GnomeGlider.Destination named = GnomeGlider.Destination.forPlace(option.substring(GnomeGlider.PREVIOUS_PREFIX.length()));
        boolean blocked = blockGliderPrevious || (!allowMode && named != null && blockedGliders.contains(named));
        return blocked && GnomeGlider.isPilot(plainText(entry.getTarget()));
    }

    // A quetzal map icon carries one option, whose text is the name of its
    // landing site, and one click on it flies. The quetzals' map and the
    // whistle's map build their icons the same way, and the icon component
    // belongs to those maps alone, so the entry type is not checked.
    private boolean isBlockedQuetzalMap(MenuEntry entry)
    {
        if (blockedQuetzalDestinations.isEmpty() || !QuetzalTransport.isMapIcon(entry.getParam1()))
        {
            return false;
        }

        QuetzalTransport.Destination destination = QuetzalTransport.Destination.forOption(entryOption(entry));
        return destination != null && blockedQuetzalDestinations.contains(destination);
    }

    // The Varrock quetzal flies one fixed leg from each end, from the quetzal
    // and from its keeper, whose chat leads to the same flight, so every
    // option on them at a blocked end is removed, which leaves Examine.
    private boolean isBlockedQuetzalRoute(MenuEntry entry)
    {
        if (blockedQuetzalRoutes.isEmpty() || !NPC_OPTIONS.contains(entry.getType()))
        {
            return false;
        }

        NPC npc = entry.getNpc();
        if (npc == null)
        {
            return false;
        }

        if (isBlockedRouteNpc(npc.getId()))
        {
            return true;
        }
        NPCComposition variant = npc.getTransformedComposition();
        return variant != null && isBlockedRouteNpc(variant.getId());
    }

    private boolean isBlockedRouteNpc(int npcId)
    {
        for (QuetzalTransport.Route route : blockedQuetzalRoutes)
        {
            if (route.isRouteNpc(npcId))
            {
                return true;
            }
        }
        return false;
    }

    // Last-destination flies straight to the landing site used last, from a
    // network quetzal and from a whistle. Its entry reads either
    // Last-destination or the name of that site. Previous Destination removes
    // it whatever it points at; a named site is also removed by that site's
    // own toggle in Block mode.
    private boolean isBlockedQuetzalPrevious(MenuEntry entry)
    {
        if (!blockQuetzalPrevious && blockedQuetzalDestinations.isEmpty())
        {
            return false;
        }

        // Only a quetzal or a whistle carries it, so other entries skip the text.
        boolean carriesIt = NPC_OPTIONS.contains(entry.getType())
            ? npcMatches(entry, QuetzalTransport::isNetworkQuetzal)
            : isWhistleOption(entry);
        if (!carriesIt)
        {
            return false;
        }

        String option = entryOption(entry);
        if (matchesKey(QUETZAL_PREVIOUS_KEY, option))
        {
            return blockQuetzalPrevious;
        }
        QuetzalTransport.Destination named = QuetzalTransport.Destination.forOption(option);
        return named != null && (blockQuetzalPrevious || (!allowMode && blockedQuetzalDestinations.contains(named)));
    }

    // A whistle set to fly straight to the Hunter Guild does so from Signal
    // without opening the map, so Signal is removed while that site is
    // blocked and the whistle is set that way.
    private boolean isBlockedWhistleSignal(MenuEntry entry)
    {
        if (!blockedQuetzalDestinations.contains(QuetzalTransport.Destination.HUNTER_GUILD)
            || !isWhistleOption(entry)
            || !matchesKey(QUETZAL_SIGNAL_KEY, entryOption(entry)))
        {
            return false;
        }

        return client.getVarbitValue(VarbitID.SETTINGS_QUETZALWHISTLE_DEFAULT_TP) != 0;
    }

    private static boolean isWhistleOption(MenuEntry entry)
    {
        MenuAction action = entry.getType();
        return (action == MenuAction.CC_OP || action == MenuAction.CC_OP_LOW_PRIORITY)
            && QuetzalTransport.isWhistle(entry.getItemId());
    }

    // An NPC whose look depends on the player's progress reaches the menu
    // under its base id, so the id of the variant on screen is checked too.
    private static boolean npcMatches(MenuEntry entry, IntPredicate ids)
    {
        NPC npc = entry.getNpc();
        if (npc == null)
        {
            return false;
        }

        if (ids.test(npc.getId()))
        {
            return true;
        }
        NPCComposition variant = npc.getTransformedComposition();
        return variant != null && ids.test(variant.getId());
    }

    // The portals into Soul Wars travel straight from Enter with no dialogue
    // in between, so their options are removed from the menu.
    private boolean isBlockedEntryPortal(MenuEntry entry)
    {
        if (blockedEntryPortals.isEmpty() || !OBJECT_OPTIONS.contains(entry.getType()))
        {
            return false;
        }

        int objectId = entry.getIdentifier();
        for (SoulWarsPortal.Entry portal : blockedEntryPortals)
        {
            if (portal.getObjectId() == objectId || portal.getObjectId() == entryVariantId(entry))
            {
                return true;
            }
        }
        return false;
    }

    // The Edgeville and Ardougne levers travel straight from Pull with no
    // dialogue in between, so their option is removed from the menu.
    private boolean isBlockedLeverEntry(MenuEntry entry)
    {
        if (blockedLeverEntries.isEmpty() || !OBJECT_OPTIONS.contains(entry.getType()))
        {
            return false;
        }

        int objectId = entry.getIdentifier();
        for (WildernessLever.Entry lever : blockedLeverEntries)
        {
            if (lever.getObjectId() == objectId || lever.getObjectId() == entryVariantId(entry))
            {
                return true;
            }
        }
        return false;
    }

    // The Deserted Keep lever offers its return destinations as click options
    // rather than a chat dialogue. Before the Wilderness Easy Diary its only
    // option is Pull, which goes to Ardougne.
    private boolean isBlockedLeverDestination(MenuEntry entry)
    {
        if (blockedLeverDestinations.isEmpty() || !OBJECT_OPTIONS.contains(entry.getType()))
        {
            return false;
        }

        int objectId = entry.getIdentifier();
        if (objectId == WildernessLever.Destination.PRE_DIARY_OBJECT_ID
            || entryVariantId(entry) == WildernessLever.Destination.PRE_DIARY_OBJECT_ID)
        {
            return blockedLeverDestinations.contains(WildernessLever.Destination.ARDOUGNE);
        }
        if (!WildernessLever.Destination.isLeverObject(objectId) && !WildernessLever.Destination.isLeverObject(entryVariantId(entry)))
        {
            return false;
        }

        String option = StripAndLowercase.of(entryOption(entry));
        if (option.isEmpty())
        {
            return false;
        }

        for (WildernessLever.Destination destination : blockedLeverDestinations)
        {
            if (destination.getOptionKey().equals(option))
            {
                return true;
            }
        }
        return false;
    }

    private boolean isBlockedMinigame(MenuEntry entry)
    {
        if (blockedMinigames.isEmpty())
        {
            return false;
        }

        MenuAction action = entry.getType();
        if (action != MenuAction.CC_OP && action != MenuAction.CC_OP_LOW_PRIORITY)
        {
            return false;
        }

        int component = entry.getParam1();
        if (WidgetUtil.componentToInterface(component) != MINIGAMES || !MINIGAME_ROWS.contains(component))
        {
            return false;
        }

        if (!SELECT_OPTION.equalsIgnoreCase(entryOption(entry)))
        {
            return false;
        }

        Minigame minigame = Minigame.forName(rowName(client.getWidget(component)));
        return minigame != null && blockedMinigames.contains(minigame);
    }

    // The name a row prints, which is its first line. The location sits either below the name in
    // the same widget or on a child of it, so both are tried. A row whose name cannot be read
    // returns null and is left alone.
    private static String rowName(Widget row)
    {
        if (row == null)
        {
            return null;
        }

        String name = firstLine(row.getText());
        if (name != null)
        {
            return name;
        }

        name = childName(row.getStaticChildren());
        if (name == null)
        {
            name = childName(row.getDynamicChildren());
        }
        return name != null ? name : childName(row.getNestedChildren());
    }

    // The first line of the first child that carries text, or null when none does.
    private static String childName(Widget[] children)
    {
        if (children == null)
        {
            return null;
        }

        for (Widget child : children)
        {
            String name = child == null ? null : firstLine(child.getText());
            if (name != null)
            {
                return name;
            }
        }
        return null;
    }

    private static String firstLine(String text)
    {
        if (text == null)
        {
            return null;
        }

        // Later lines are dropped before the tags are read, unless the break sits inside a tag.
        Matcher breaks = LINE_BREAK.matcher(text);
        String first = breaks.find() ? text.substring(0, breaks.start()) : text;
        String plain;
        if (first.length() == text.length() || first.lastIndexOf('<') <= first.lastIndexOf('>'))
        {
            plain = Text.removeTags(first);
        }
        else
        {
            plain = Text.removeTags(BREAK_TAG.matcher(text).replaceAll("\n")).replace('\r', '\n');
            int end = plain.indexOf('\n');
            if (end >= 0)
            {
                plain = plain.substring(0, end);
            }
        }
        plain = plain.trim();
        return plain.isEmpty() ? null : plain;
    }

    // Every destination of one item shares its equipment slot component, so the
    // option text tells them apart, and the target carries the item name so a
    // destination word cannot be read off an unrelated widget. Charge variants
    // print the same option text, so no item ids are needed. The item's default
    // op in the inventory carries no target at all, so that one entry is
    // matched on its option text alone.
    private boolean isBlockedItemTeleport(MenuEntry entry)
    {
        if (blockedItemTeleports.isEmpty())
        {
            return false;
        }

        MenuAction action = entry.getType();
        if (action != MenuAction.CC_OP && action != MenuAction.CC_OP_LOW_PRIORITY)
        {
            return false;
        }

        String option = entry.getOption();
        if (option == null)
        {
            return false;
        }

        int component = entry.getParam1();
        boolean onInventory = WidgetUtil.componentToInterface(component) == InterfaceID.INVENTORY;
        if (!onInventory && !isBlockedWornComponent(component))
        {
            return false;
        }

        List<ItemTeleport> named = blockedTeleportsByOption.get(keyOf(option));
        if (named == null)
        {
            return false;
        }

        String target = entry.getTarget();
        String itemName = target == null ? "" : Text.removeTags(target).trim();
        boolean bareOnInventory = itemName.isEmpty() && onInventory;

        for (ItemTeleport teleport : named)
        {
            Item item = teleport.getItem();
            if ((bareOnInventory && item.hasRubDialogue()) || (onItemMenu(item, component) && item.matchesTarget(itemName)))
            {
                return true;
            }
        }
        return false;
    }

    // Mounted jewellery and the jewellery boxes in a player-owned house carry a destination as an
    // option on the object. The options that open a menu, configure or remove never match one.
    private boolean isBlockedMountedJewellery(MenuEntry entry)
    {
        if (blockedItemTeleports.isEmpty() || !OBJECT_OPTIONS.contains(entry.getType()))
        {
            return false;
        }

        List<Item> items = MountedJewellery.itemsOf(entry.getIdentifier());
        if (items.isEmpty())
        {
            return false;
        }

        String key = StripAndLowercase.of(entryOption(entry));
        for (Item item : items)
        {
            if (isBlockedTeleportOf(item, key))
            {
                return true;
            }
        }
        return false;
    }

    // Each line of the jewellery box menu carries one option, named after its destination, and sits
    // on the part of the menu that belongs to its item.
    private boolean isBlockedJewelleryBox(MenuEntry entry)
    {
        if (blockedItemTeleports.isEmpty()
            || WidgetUtil.componentToInterface(entry.getParam1()) != InterfaceID.POH_JEWELLERY_BOX)
        {
            return false;
        }

        Item item = MountedJewellery.boxItemOf(entry.getParam1());
        return item != null && isBlockedTeleportOf(item, StripAndLowercase.of(entryOption(entry)));
    }

    private void addBlockedJewelleryBoxLines(List<KeyLine> out)
    {
        for (int part = 0; part < MountedJewellery.boxPartCount(); part++)
        {
            Widget lines = client.getWidget(MountedJewellery.boxComponent(part));
            if (lines != null)
            {
                Item item = MountedJewellery.boxItem(part);
                addBlockedListLines(out, KEY_JEWELLERY_BOX, lines.getDynamicChildren(), line -> isBlockedItemLine(item, line));
            }
        }
    }

    // An item's destination list on the shared list interface is only read while the item clicked
    // last may have opened it, since its title is not known.
    private boolean isBlockedItemList(MenuEntry entry)
    {
        if (remembered.listItem == null || !isListLineEntry(entry))
        {
            return false;
        }

        String line = entryLine(entry, itemListLines());
        return line != null && isBlockedItemLine(remembered.listItem, line);
    }

    private Widget[] itemListLines()
    {
        return listLines("item", title -> true);
    }

    private boolean isBlockedItemLine(Item item, String line)
    {
        return isBlockedTeleportOf(item, StripAndLowercase.of(listText(line)));
    }

    private boolean isBlockedWornComponent(int component)
    {
        for (int worn : blockedWornComponents)
        {
            if (worn == component)
            {
                return true;
            }
        }
        return false;
    }

    // The destinations sit on the equipment slot while the item is worn and on
    // the inventory interface while it is not, so both are matched. The target
    // check keeps the option words off any other item in the bag.
    private static boolean onItemMenu(Item item, int component)
    {
        return component == item.getWornComponentId()
            || WidgetUtil.componentToInterface(component) == InterfaceID.INVENTORY;
    }

    // True when the click landed on a blocked line of a destination dialogue.
    private boolean isBlockedDialogueClick(MenuOptionClicked event)
    {
        if (event.getParam1() != InterfaceID.Chatmenu.OPTIONS)
        {
            return false;
        }

        Widget options = client.getWidget(InterfaceID.Chatmenu.OPTIONS);
        if (options == null)
        {
            return false;
        }

        Widget[] lines = options.getDynamicChildren();
        int index = event.getParam0();
        if (lines == null || index < 0 || index >= lines.length || lines[index] == null)
        {
            return false;
        }

        if (isDestinationDialogueBlocking())
        {
            String[] keys = lineKeys(lines);
            Item item = blockedItemTeleports.isEmpty() ? null : dialogueItem(keys);
            boolean portal = !blockedPortals.isEmpty() && isPortalDialogue(keys);
            if (isBlockedDialogueLine(item, portal, keys[index]))
            {
                return true;
            }
        }
        return isTransportDialogueBlocking() && isBlockedTransportLine(lines, lines[index].getText());
    }

    // The chartering menu carries one pin per port on its map and one line
    // per port in its list, each with one option named after the port, so the
    // option text names the place. The pins are made by script when the menu
    // opens, so an option is also read as the menu's while the menu is open.
    private boolean isBlockedCharter(MenuEntry entry)
    {
        if (blockedCharterPorts.isEmpty())
        {
            return false;
        }

        MenuAction action = entry.getType();
        if (action != MenuAction.CC_OP && action != MenuAction.CC_OP_LOW_PRIORITY)
        {
            return false;
        }

        if (WidgetUtil.componentToInterface(entry.getParam1()) != InterfaceID.CHARTERING_MENU_SIDE && !isCharterMenuOpen())
        {
            return false;
        }
        return isBlockedCharterPort(entryOption(entry));
    }

    private boolean isCharterMenuOpen()
    {
        if (!charterMenuLoaded)
        {
            return false;
        }
        Widget menu = client.getWidget(InterfaceID.CharteringMenuSide.UNIVERSE);
        return menu != null && !menu.isHidden();
    }

    private boolean isBlockedCharterPort(String name)
    {
        String key = StripAndLowercase.of(name);
        if (key.isEmpty())
        {
            return false;
        }

        for (CharterShip.Port port : blockedCharterPorts)
        {
            if (port.matchesKey(key))
            {
                return true;
            }
        }
        return false;
    }

    // Charter-to sails straight to the last port chartered to and names that
    // port after the option, so in Block mode it is removed while that port is
    // blocked, and whatever it names while the previous destination is blocked.
    // The crews' ids are checked so the same option elsewhere is left alone.
    private boolean isBlockedCharterPrevious(MenuEntry entry)
    {
        if ((blockedCharterPorts.isEmpty() && !blockCharterPrevious) || !NPC_OPTIONS.contains(entry.getType()))
        {
            return false;
        }

        String port = CharterShip.previousPort(entryOption(entry));
        if (port == null || !npcMatches(entry, CharterShip::isCrew))
        {
            return false;
        }
        return blockCharterPrevious || (!allowMode && isBlockedCharterPort(port));
    }

    // The lines of the chartering list, or null when the chartering menu is not open. The list
    // prints each line's shortcut the way the spirit tree list does, with a space before the colon,
    // so its keys are read the same way.
    private Widget[] charterLines()
    {
        Widget list = client.getWidget(InterfaceID.CharteringMenuSide.LIST_CONTENT);
        return list == null || list.isHidden() ? null : list.getDynamicChildren();
    }

    // A ship NPC sails a leg from a click option named after the destination
    // or from Travel, so the option is removed from the NPCs at the leg's
    // start. A ferryman whose chat reaches its one leg only through a line any
    // dialogue could carry loses Talk-to there as well.
    private boolean isBlockedShip(MenuEntry entry)
    {
        if (blockedShipLegs.isEmpty() || !NPC_OPTIONS.contains(entry.getType()))
        {
            return false;
        }

        NPC npc = entry.getNpc();
        if (npc == null)
        {
            return false;
        }

        // The NPC is matched first, so the option text is only read on a ship NPC. Talk-to is
        // removed by the form on screen, since a crew's two-option form keeps it.
        int npcId = npc.getId();
        NPCComposition variant = npc.getTransformedComposition();
        int variantId = variant == null ? npcId : variant.getId();
        String option = null;
        boolean talk = false;
        for (Ship.Leg leg : blockedShipLegs)
        {
            boolean legNpc = leg.isLegNpc(npcId) || leg.isLegNpc(variantId);
            boolean talkNpc = leg.removesTalk(variantId);
            if (!legNpc && !talkNpc)
            {
                continue;
            }

            if (option == null)
            {
                option = entryOption(entry);
                talk = matchesKey(SHIP_TALK_KEY, option);
            }
            if ((legNpc && leg.matchesOption(option)) || (talkNpc && talk))
            {
                return true;
            }
        }
        return false;
    }

    // Larry's boat, the Morytania Rowboat, Andras and Achilka offer each destination as a
    // click option of its own, so the option is removed from the boats and NPCs that carry it.
    private boolean isBlockedBoat(MenuEntry entry)
    {
        if (!blockBoatOptions)
        {
            return false;
        }

        MenuAction action = entry.getType();
        boolean onObject = OBJECT_OPTIONS.contains(action);
        if (!onObject && !NPC_OPTIONS.contains(action))
        {
            return false;
        }

        // The boat or NPC is matched first, so the option text is only read on one that sails.
        boolean sails = onObject
            ? Boat.Destination.isAnyOptionObject(entry.getIdentifier()) || Boat.Destination.isAnyOptionObject(entryVariantId(entry))
            : npcMatches(entry, Boat.Destination::isAnyOptionNpc);
        if (!sails)
        {
            return false;
        }

        String key = StripAndLowercase.of(entryOption(entry));
        for (Boat.Destination destination : blockedBoats)
        {
            if (!destination.matchesOptionKey(key))
            {
                continue;
            }

            if (onObject)
            {
                int objectId = entry.getIdentifier();
                if (destination.isOptionObject(objectId) || destination.isOptionObject(entryVariantId(entry)))
                {
                    return true;
                }
            }
            else if (npcMatches(entry, destination::isOptionNpc))
            {
                return true;
            }
        }
        return false;
    }

    // A boat picker drawn on the shared list interface is read like the
    // spirit tree list, but only while the picker of the boat just used may
    // be open, since its title is not known.
    private boolean isBlockedBoatList(MenuEntry entry)
    {
        if (!remembersBoatPicker() || !isListLineEntry(entry))
        {
            return false;
        }

        String line = entryLine(entry, boatPickerLines());
        return line != null && isBlockedBoatLine(listText(line));
    }

    // The lines of the shared list interface while the remembered boat's picker may be on it, or
    // null.
    private Widget[] boatPickerLines()
    {
        return remembersBoatPicker() ? listLines("boat", title -> true) : null;
    }

    // The rowboats to Lithkren and back travel straight from Travel, so the
    // option is removed from the rowboat that carries it.
    private boolean isBlockedFossilIsland(MenuEntry entry)
    {
        if (blockedFossilIsland.isEmpty() || !OBJECT_OPTIONS.contains(entry.getType()))
        {
            return false;
        }

        int objectId = entry.getIdentifier();
        for (FossilIsland.Destination destination : blockedFossilIsland)
        {
            if (destination.travelsFrom(objectId) || destination.travelsFrom(entryVariantId(entry)))
            {
                return FossilIsland.isTravel(entryOption(entry));
            }
        }
        return false;
    }

    // The mushtree picker has one button per tree, with the tree's name on a
    // label beside it. Which button carries which tree is not known yet, so
    // the label is read, and logged so a dev run shows the order.
    private boolean isBlockedMushtree(MenuEntry entry)
    {
        if (blockedMushtrees.isEmpty())
        {
            return false;
        }

        int component = entry.getParam1();
        if (WidgetUtil.componentToInterface(component) != InterfaceID.FOSSIL_MUSHTREES)
        {
            return false;
        }

        int line = Mushtree.lineOf(component);
        if (line < 0)
        {
            return component == InterfaceID.FossilMushtrees.UNIVERSE && TRAVEL_OPTION.equals(entry.getOption())
                && isBlockedMushtreeButton(entry);
        }

        String label = mushtreeLabel(line);
        // The menu is rebuilt while the mouse rests on a button, so a line is logged once per label.
        if (log.isDebugEnabled() && (line != loggedMushtreeLine || !Objects.equals(label, loggedMushtreeLabel)))
        {
            loggedMushtreeLine = line;
            loggedMushtreeLabel = label;
            log.debug("[mushtree] line {} label {} option {} type {}", line + 1, label, entry.getOption(), entry.getType());
        }
        return isBlockedMushtreeLabel(label);
    }

    // A map drawn over the picker by another plugin adds a button per tree to the picker's root,
    // named after the tree.
    private boolean isBlockedMushtreeButton(MenuEntry entry)
    {
        String label = plainText(entry.getTarget());
        if (!isBlockedMushtreeLabel(label))
        {
            return false;
        }
        logMapButton(label, InterfaceID.FOSSIL_MUSHTREES);
        return true;
    }

    // The picker takes 1 to 4 for its four lines, top to bottom.
    private void addBlockedMushtreeLines(List<KeyLine> out)
    {
        Widget picker = client.getWidget(InterfaceID.FossilMushtrees.UNIVERSE);
        if (picker == null || picker.isHidden())
        {
            return;
        }

        for (int line = 0; line < Mushtree.lineCount() && line < 9; line++)
        {
            String label = mushtreeLabel(line);
            if (isBlockedMushtreeLabel(label))
            {
                out.add(new KeyLine(KEY_MUSHTREE, String.valueOf(line + 1), label));
            }
        }
    }

    // The text of a 0-based mushtree picker line's label, or null when it is not loaded.
    private String mushtreeLabel(int line)
    {
        Widget label = client.getWidget(Mushtree.labelOf(line));
        return label == null ? null : plainText(label.getText());
    }

    private boolean isBlockedMushtreeLabel(String label)
    {
        if (label == null)
        {
            return false;
        }

        String key = StripAndLowercase.of(label);
        for (Mushtree.Destination destination : blockedMushtrees)
        {
            if (destination.isNamedByKey(key))
            {
                return true;
            }
        }
        return false;
    }

    private static boolean hasChatOptionText(Widget options)
    {
        Widget[] lines = options == null ? null : options.getDynamicChildren();
        return lines != null && lines.length > 1 && lines[1] != null && !plainText(lines[1].getText()).isEmpty();
    }

    // True when the text is a blocked line of the charter confirm dialogue, of a ship NPC's chat,
    // of a boat picker or of a Mountain Guide's chat.
    private boolean isBlockedTransportLine(Widget[] lines, String text)
    {
        String line = plainText(text);
        if (line.isEmpty())
        {
            return false;
        }
        return isBlockedCharterConfirm(lines, line) || isBlockedShipLine(line) || isBlockedBoatLine(line)
            || isBlockedMountainGuideLine(line) || isBlockedVarlamoreGuideYes(lines, line);
    }

    // Talk-to on the Varlamore guide reaches the trip through Yes under Follow the guide?,
    // so that line is blocked when Follow is removed at the clicked end.
    private boolean isBlockedVarlamoreGuideYes(Widget[] lines, String line)
    {
        return remembered.varlamoreGuideChat && lines.length > 0 && lines[0] != null
            && MountainGuide.isFollowYes(plainText(lines[0].getText()), line);
    }

    // The confirm dialogue names the port in its title, so Okay is blocked
    // while that port is blocked. It catches a port the menu let through.
    private boolean isBlockedCharterConfirm(Widget[] lines, String line)
    {
        if (blockedCharterPorts.isEmpty() || !matchesKey(CHARTER_CONFIRM_KEY, line))
        {
            return false;
        }

        for (Widget title : lines)
        {
            String port = title == null ? null : CharterShip.confirmPort(plainText(title.getText()));
            if (port != null)
            {
                return isBlockedCharterPort(port);
            }
        }
        return false;
    }

    // A Mountain Guide's picker line is only read while the chat belongs to a
    // guide around Mount Quidamortem, so the same words from anyone else are left alone.
    private boolean isBlockedMountainGuideLine(String line)
    {
        if (!remembered.mountainGuideChat)
        {
            return false;
        }

        String key = StripAndLowercase.of(line);
        for (MountainGuide.Destination destination : blockedMountainGuides)
        {
            if (destination.matchesLineKey(key))
            {
                return true;
            }
        }
        return false;
    }

    // The Varlamore guide travels straight from Follow, so Follow is removed
    // at the end whose trip leads to a blocked destination.
    private boolean isBlockedMountainGuide(MenuEntry entry)
    {
        if (blockedMountainGuides.isEmpty() || !NPC_OPTIONS.contains(entry.getType())
            || !npcMatches(entry, MountainGuide::isVarlamoreGuide) || !MountainGuide.isFollow(entryOption(entry)))
        {
            return false;
        }

        return isFollowBlockedFrom(entry.getNpc());
    }

    // True when the Varlamore guide's trip from the guide's end leads to a blocked destination.
    private boolean isFollowBlockedFrom(NPC npc)
    {
        int x = npc.getWorldLocation().getX();
        for (MountainGuide.Destination destination : blockedMountainGuides)
        {
            if (destination.followsFrom(x))
            {
                return true;
            }
        }
        return false;
    }

    // A chat line that picks a leg is only read while the chat belongs to one
    // of that leg's NPCs, so the same words from anyone else are left alone.
    private boolean isBlockedShipLine(String line)
    {
        for (Ship.Leg leg : remembered.talkLegs)
        {
            if (blockedShipLegs.contains(leg) && leg.matchesLine(line))
            {
                return true;
            }
        }
        return false;
    }

    // A picker line is read by the place words it contains, and a chat line
    // of Larry's by its exact text, both only for the boat used last.
    private boolean isBlockedBoatLine(String line)
    {
        if (remembered.fossilPicker)
        {
            if (blockedFossilIsland.isEmpty())
            {
                return false;
            }
            FossilIsland.Destination picked = FossilIsland.Destination.forPickerLine(line);
            return picked != null && blockedFossilIsland.contains(picked);
        }

        Boat.Network network = remembered.pickerNetwork;
        if (network == null || !blockedBoatNetworks.contains(network))
        {
            return false;
        }

        Boat.Destination picked = Boat.Destination.forPickerLine(network, line);
        if (picked != null)
        {
            return blockedBoats.contains(picked);
        }
        String key = StripAndLowercase.of(line);
        for (Boat.Destination destination : blockedBoats)
        {
            if (destination.getNetwork() == network && destination.matchesTalkKey(key))
            {
                return true;
            }
        }
        return false;
    }

    private void rebuildBlocked()
    {
        // With "Checked Means: Allow" every toggle allows instead of blocks.
        boolean invert = config.checkedMeans() == TeleportBlockerConfig.CheckedMeans.ALLOW;
        allowMode = invert;

        blockedSpellComponents.clear();
        for (TeleportSpell spell : TeleportSpell.values())
        {
            if (spell.isBlocked(config) != invert)
            {
                blockedSpellComponents.add(spell.getComponentId());
            }
        }
        for (AncientTeleportSpell spell : AncientTeleportSpell.values())
        {
            if (spell.isBlocked(config) != invert)
            {
                blockedSpellComponents.add(spell.getComponentId());
            }
        }
        for (ArceuusTeleportSpell spell : ArceuusTeleportSpell.values())
        {
            if (spell.isBlocked(config) != invert)
            {
                blockedSpellComponents.add(spell.getComponentId());
            }
        }
        for (LunarTeleportSpell spell : LunarTeleportSpell.values())
        {
            if (spell.isBlocked(config) != invert)
            {
                blockedSpellComponents.add(spell.getComponentId());
            }
        }
        blockedMinigames.clear();
        for (Minigame minigame : Minigame.values())
        {
            if (minigame.isBlocked(config) != invert)
            {
                blockedMinigames.add(minigame);
            }
        }
        // In Allow mode an allowed minigame also allows the spell that opens the
        // minigame list, which would otherwise stay out of reach.
        if (invert && blockedMinigames.size() < Minigame.values().length)
        {
            blockedSpellComponents.remove(TeleportSpell.MINIGAME.getComponentId());
            blockedSpellComponents.remove(AncientTeleportSpell.MINIGAME.getComponentId());
            blockedSpellComponents.remove(ArceuusTeleportSpell.MINIGAME.getComponentId());
            blockedSpellComponents.remove(LunarTeleportSpell.MINIGAME.getComponentId());
        }

        blockedRatPits.clear();
        if (!blockedMinigames.contains(Minigame.RAT_PITS))
        {
            for (Minigame.RatPit pit : Minigame.RatPit.values())
            {
                if (pit.isBlocked(config) != invert)
                {
                    blockedRatPits.add(pit);
                }
            }
        }

        blockedItemTeleports.clear();
        for (ItemTeleport teleport : ItemTeleport.values())
        {
            if (teleport.isBlocked(config) != invert)
            {
                blockedItemTeleports.add(teleport);
            }
        }

        blockedPortals.clear();
        for (SoulWarsPortal destination : SoulWarsPortal.values())
        {
            if (destination.isBlocked(config) != invert)
            {
                blockedPortals.add(destination);
            }
        }

        blockedCanoes.clear();
        for (CanoeDestination destination : CanoeDestination.values())
        {
            if (destination.isBlocked(config) != invert)
            {
                blockedCanoes.add(destination);
            }
        }

        blockedEntryPortals.clear();
        for (SoulWarsPortal.Entry portal : SoulWarsPortal.Entry.values())
        {
            if (portal.isBlocked(config) != invert)
            {
                blockedEntryPortals.add(portal);
            }
        }

        blockedLeverEntries.clear();
        for (WildernessLever.Entry lever : WildernessLever.Entry.values())
        {
            if (lever.isBlocked(config) != invert)
            {
                blockedLeverEntries.add(lever);
            }
        }

        blockedLeverDestinations.clear();
        for (WildernessLever.Destination destination : WildernessLever.Destination.values())
        {
            if (destination.isBlocked(config) != invert)
            {
                blockedLeverDestinations.add(destination);
            }
        }

        blockedSpiritTrees.clear();
        for (SpiritTree.Destination tree : SpiritTree.Destination.values())
        {
            if (tree.isBlocked(config) != invert)
            {
                blockedSpiritTrees.add(tree);
            }
        }
        blockSpiritTreePrevious = config.spiritTreePrevious() != invert;

        blockedGliders.clear();
        for (GnomeGlider.Destination destination : GnomeGlider.Destination.values())
        {
            if (destination.isBlocked(config) != invert)
            {
                blockedGliders.add(destination);
            }
        }
        blockGliderPrevious = config.gnomeGliderPrevious() != invert;

        blockedQuetzalDestinations.clear();
        for (QuetzalTransport.Destination destination : QuetzalTransport.Destination.values())
        {
            if (destination.isBlocked(config) != invert)
            {
                blockedQuetzalDestinations.add(destination);
            }
        }

        blockedQuetzalRoutes.clear();
        for (QuetzalTransport.Route route : QuetzalTransport.Route.values())
        {
            if (route.isBlocked(config) != invert)
            {
                blockedQuetzalRoutes.add(route);
            }
        }
        blockQuetzalPrevious = config.quetzalPrevious() != invert;

        blockedMinecartStations.clear();
        for (LovakengjMinecart.Station station : LovakengjMinecart.Station.values())
        {
            if (station.isBlocked(config) != invert)
            {
                blockedMinecartStations.add(station);
            }
        }

        blockedCharterPorts.clear();
        for (CharterShip.Port port : CharterShip.Port.values())
        {
            if (port.isBlocked(config) != invert)
            {
                blockedCharterPorts.add(port);
            }
        }
        blockCharterPrevious = config.charterPrevious() != invert;

        blockedShipLegs.clear();
        for (Ship.Leg leg : Ship.Leg.values())
        {
            if (leg.isBlocked(config) != invert)
            {
                blockedShipLegs.add(leg);
            }
        }

        blockedBoats.clear();
        for (Boat.Destination destination : Boat.Destination.values())
        {
            if (destination.isBlocked(config) != invert)
            {
                blockedBoats.add(destination);
            }
        }

        blockedFossilIsland.clear();
        for (FossilIsland.Destination destination : FossilIsland.Destination.values())
        {
            if (destination.isBlocked(config) != invert)
            {
                blockedFossilIsland.add(destination);
            }
        }

        blockedMountainGuides.clear();
        for (MountainGuide.Destination destination : MountainGuide.Destination.values())
        {
            if (destination.isBlocked(config) != invert)
            {
                blockedMountainGuides.add(destination);
            }
        }

        blockedFairyRings.clear();
        for (FairyRing ring : FairyRing.values())
        {
            if (ring.isBlocked(config) != invert)
            {
                blockedFairyRings.add(ring);
            }
        }
        blockFairyRingPrevious = config.fairyRingPrevious() != invert;

        blockedMushtrees.clear();
        for (Mushtree.Destination destination : Mushtree.Destination.values())
        {
            if (destination.isBlocked(config) != invert)
            {
                blockedMushtrees.add(destination);
            }
        }

        blockedTeleportsByOption.clear();
        for (ItemTeleport teleport : blockedItemTeleports)
        {
            for (String key : teleport.getOptionKeys())
            {
                blockedTeleportsByOption.computeIfAbsent(key, k -> new ArrayList<>()).add(teleport);
            }
        }

        int[] worn = new int[blockedItemTeleports.size()];
        int wornCount = 0;
        for (ItemTeleport teleport : blockedItemTeleports)
        {
            int component = teleport.getItem().getWornComponentId();
            boolean seen = false;
            for (int i = 0; i < wornCount && !seen; i++)
            {
                seen = worn[i] == component;
            }
            if (!seen)
            {
                worn[wornCount++] = component;
            }
        }
        blockedWornComponents = Arrays.copyOf(worn, wornCount);

        blockedBoatNetworks.clear();
        blockBoatOptions = false;
        for (Boat.Destination destination : blockedBoats)
        {
            blockedBoatNetworks.add(destination.getNetwork());
            blockBoatOptions |= destination.hasOption();
        }

        filtering = !(blockedSpellComponents.isEmpty() && blockedMinigames.isEmpty() && blockedItemTeleports.isEmpty()
            && blockedCanoes.isEmpty() && blockedEntryPortals.isEmpty() && blockedLeverEntries.isEmpty()
            && blockedLeverDestinations.isEmpty() && blockedSpiritTrees.isEmpty() && !blockSpiritTreePrevious
            && blockedGliders.isEmpty() && !blockGliderPrevious && blockedQuetzalDestinations.isEmpty()
            && blockedQuetzalRoutes.isEmpty() && !blockQuetzalPrevious && blockedMinecartStations.isEmpty()
            && blockedCharterPorts.isEmpty() && !blockCharterPrevious && blockedShipLegs.isEmpty() && blockedBoats.isEmpty()
            && blockedFossilIsland.isEmpty() && blockedMushtrees.isEmpty() && blockedMountainGuides.isEmpty()
            && blockedFairyRings.isEmpty() && !blockFairyRingPrevious);

        if (log.isDebugEnabled())
        {
            log.debug("[config] invert={} spells={} minigames={} ratPits={} itemTeleports={} portals={} canoes={} "
                    + "entryPortals={} leverEntries={} leverDestinations={} spiritTrees={} spiritTreePrev={} gliders={} gliderPrev={} "
                    + "quetzalDestinations={} quetzalRoutes={} quetzalPrev={} minecarts={} charterPorts={} charterPrev={} "
                    + "shipLegs={} boats={} fossilIsland={} mushtrees={} mountainGuides={} fairyRings={} fairyRingPrev={}",
                invert, blockedSpellComponents.size(), blockedMinigames.size(), blockedRatPits.size(),
                blockedItemTeleports.size(), blockedPortals.size(), blockedCanoes.size(), blockedEntryPortals.size(),
                blockedLeverEntries.size(), blockedLeverDestinations.size(), blockedSpiritTrees.size(), blockSpiritTreePrevious,
                blockedGliders.size(), blockGliderPrevious, blockedQuetzalDestinations.size(), blockedQuetzalRoutes.size(),
                blockQuetzalPrevious, blockedMinecartStations.size(), blockedCharterPorts.size(), blockCharterPrevious,
                blockedShipLegs.size(), blockedBoats.size(), blockedFossilIsland.size(), blockedMushtrees.size(), blockedMountainGuides.size(),
                blockedFairyRings.size(), blockFairyRingPrevious);
        }
    }

    // The boat, ship NPC, guide or item clicked last, which its picker or chat does not name.
    private static final class RememberedTransport
    {
        // The legs of the ship NPC clicked last, whose chat lines are read until the next click
        // outside a dialogue.
        private final Set<Ship.Leg> talkLegs = EnumSet.noneOf(Ship.Leg.class);
        // The boat whose picker or chat was opened last, or null.
        private Boat.Network pickerNetwork;
        // True when a Fossil Island rowboat's picker was opened last.
        private boolean fossilPicker;
        // The item whose destination list was opened last, or null.
        private Item listItem;
        // True once the remembered boat's or item's picker has opened, so its closing forgets it.
        private boolean pickerOpened;
        // True when a Mountain Guide around Mount Quidamortem was clicked last, whose chat lines are
        // read until the next click outside a dialogue.
        private boolean mountainGuideChat;
        // True when the Varlamore Mountain Guide was clicked at the end whose trip leads to a blocked
        // destination, so Yes under Follow the guide? is blocked until the next click outside a
        // dialogue.
        private boolean varlamoreGuideChat;

        private void reset()
        {
            talkLegs.clear();
            resetPicker();
            mountainGuideChat = false;
            varlamoreGuideChat = false;
        }

        // The picker's closing forgets only the boat or item, not the ship NPC or guide.
        private void resetPicker()
        {
            pickerNetwork = null;
            fossilPicker = false;
            listItem = null;
            pickerOpened = false;
        }
    }

    // A blocked picker line: the picker, the key that picks it and the line's text for the log.
    private static final class KeyLine
    {
        private final int source;
        private final String key;
        private final String text;

        private KeyLine(int source, String key, String text)
        {
            this.source = source;
            this.key = key;
            this.text = text;
        }
    }

    // The blocked lines of the open pickers, replaced as a whole and never changed.
    private static final class KeySnapshot
    {
        private static final KeySnapshot EMPTY = new KeySnapshot(new KeyLine[0]);

        private final KeyLine[] lines;

        private KeySnapshot(KeyLine[] lines)
        {
            this.lines = lines;
        }
    }
}
