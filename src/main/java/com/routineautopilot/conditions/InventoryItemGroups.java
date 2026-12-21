package com.routineautopilot.conditions;

import com.routineautopilot.model.RoutineCondition;
import java.util.Locale;
import java.util.Set;

final class InventoryItemGroups
{
    private static final Set<String> HERB_SEEDS = Set.of(
        "guam seed", "marrentill seed", "tarromin seed", "harralander seed", "ranarr seed",
        "toadflax seed", "irit seed", "avantoe seed", "kwuarm seed", "snapdragon seed",
        "cadantine seed", "lantadyme seed", "dwarf weed seed", "torstol seed", "huasca seed");

    static boolean matches(RoutineCondition.Kind kind, String name)
    {
        if (name == null)
        {
            return false;
        }
        String normalisedName = name.toLowerCase(Locale.ROOT);
        if (kind == RoutineCondition.Kind.INVENTORY_CLUE_SCROLL)
        {
            return normalisedName.startsWith("clue scroll (") && normalisedName.endsWith(")");
        }
        return kind == RoutineCondition.Kind.INVENTORY_HERB_SEED && HERB_SEEDS.contains(normalisedName);
    }

    private InventoryItemGroups()
    {
    }
}
