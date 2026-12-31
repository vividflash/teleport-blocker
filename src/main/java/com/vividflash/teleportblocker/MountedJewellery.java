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
package com.vividflash.teleportblocker;

import com.vividflash.teleportblocker.ItemTeleport.Item;
import java.util.List;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.ObjectID;

// The jewellery mounted or boxed in a player-owned house. It travels to the destinations of the
// item it is made of and follows the same toggles.
public final class MountedJewellery
{
    // The option that opens the destination list of the mounted pendant and talisman.
    public static final String LIST_OPTION = "Teleport menu";

    // The parts of the jewellery box menu, one per item, in the order of BOX_ITEMS.
    private static final int[] BOX_COMPONENTS = {
        InterfaceID.PohJewelleryBox.DUELING,
        InterfaceID.PohJewelleryBox.GAMING,
        InterfaceID.PohJewelleryBox.COMBAT,
        InterfaceID.PohJewelleryBox.SKILLS,
        InterfaceID.PohJewelleryBox.WEALTH,
        InterfaceID.PohJewelleryBox.GLORY,
    };

    private static final List<Item> BOX_ITEMS = List.of(Item.RING_OF_DUELING, Item.GAMES_NECKLACE,
        Item.COMBAT_BRACELET, Item.SKILLS_NECKLACE, Item.RING_OF_WEALTH, Item.AMULET_OF_GLORY);
    private static final List<Item> GLORY = List.of(Item.AMULET_OF_GLORY);
    private static final List<Item> PENDANT = List.of(Item.DIGSITE_PENDANT);
    private static final List<Item> TALISMAN = List.of(Item.XERICS_TALISMAN);

    private MountedJewellery()
    {
    }

    // The items whose destinations the object offers, empty for any other object. The pendant and
    // the talisman have an id per configured destination. A jewellery box names its previous
    // destination through a variant, but reaches the menu under its base id.
    public static List<Item> itemsOf(int objectId)
    {
        switch (objectId)
        {
            case ObjectID.POH_TROPHY_AMULETOFGLORY_4:
                return GLORY;
            case ObjectID.POH_AMULET_DIGSITE:
            case ObjectID.POH_AMULET_DIG_DIGSITE:
            case ObjectID.POH_AMULET_DIG_FOSSIL:
            case ObjectID.POH_AMULET_DIG_LITHKREN:
                return PENDANT;
            case ObjectID.POH_AMULET_XERIC:
            case ObjectID.POH_AMULET_XERIC_LOOKOUT:
            case ObjectID.POH_AMULET_XERIC_GLADE:
            case ObjectID.POH_AMULET_XERIC_INFERNO:
            case ObjectID.POH_AMULET_XERIC_HEART:
            case ObjectID.POH_AMULET_XERIC_HONOUR:
                return TALISMAN;
            case ObjectID.POH_JEWELLERY_BOX_1:
            case ObjectID.POH_JEWELLERY_BOX_2:
            case ObjectID.POH_JEWELLERY_BOX_3:
                return BOX_ITEMS;
            default:
                return List.of();
        }
    }

    public static int boxPartCount()
    {
        return BOX_COMPONENTS.length;
    }

    public static int boxComponent(int part)
    {
        return BOX_COMPONENTS[part];
    }

    public static Item boxItem(int part)
    {
        return BOX_ITEMS.get(part);
    }

    // The item whose part of the jewellery box menu the component is, or null.
    public static Item boxItemOf(int component)
    {
        for (int part = 0; part < BOX_COMPONENTS.length; part++)
        {
            if (BOX_COMPONENTS[part] == component)
            {
                return BOX_ITEMS.get(part);
            }
        }
        return null;
    }
}
