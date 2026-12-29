package com.carrotc.cer.mobdrops.display;

import com.carrotc.cer.mobdrops.loot.model.MobDrop;
import dev.che1s.craftenginerecipe.api.*;
import org.bukkit.Material;
import org.bukkit.entity.EntityType;
import org.bukkit.loot.LootTable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

public class DisplayRecipeHelper {

    public DisplayRecipe fromMob(
            String id,
            String name,
            RecipeItem icon,
            List<RecipeResult> results
    ) {
        return fromMob(id, name, icon, results, null);
    }

    public DisplayRecipe fromMob(
            String id,
            String name,
            RecipeItem icon,
            List<RecipeResult> results,
            String source
    ) {
        RecipeWorkstation workstation = new RecipeWorkstation(
                id, icon.withName(name), name + " Drops"
        );

        List<RecipeIngredient> ingredients =
                source == null || source.isBlank()
                        ? List.of()
                        : List.of(new RecipeIngredient(
                        List.of(RecipeItem.of(source)),
                        1,
                        4,
                        RecipeIngredient.Role.TOOL
                ));

        return new DisplayRecipe(
                id,
                workstation,
                getMobDropLayout(name, source != null && !source.isBlank()),
                ingredients,
                results,
                List.of("Obtained by killing " + name),
                null,
                null
        );
    }


    public DisplayRecipe fromLootTable(
            EntityType type,
            LootTable lootTable,
            List<RecipeResult> results
    ) {
        return fromMob(
                lootTable.getKey() + "_loot_table",
                getMobName(type),
                getSpawnEggIcon(type),
                results,
                getSpawnEggIcon(type).id()
        );
    }

    public RecipeResult fromMobDrop(MobDrop drop, int slot) {
        List<String> lore = new ArrayList<>();

        int min = Math.max(1, drop.minAmount());
        int max = Math.max(0, drop.maxAmount());

        String quantity = min >= max
                ? String.valueOf(max)
                : min + "–" + max;

        lore.add("<gray>Quantity: <white>" + quantity);

        if (drop.chance() != null) {
            lore.add("<gray>Base Drop Chance: <green>"
                    + String.format(
                    Locale.ROOT,
                    "%.2f%%",
                    drop.chance() * 100
            ));
        } else {
            lore.add("<gray>Base Drop Chance: <yellow>Variable");
        }

        if (!drop.conditions().isEmpty()) {
            lore.add("");
            for (String condition : drop.conditions()) {
                lore.add("<yellow>" + condition);
            }
        }

        if (!drop.modifiers().isEmpty()) {
            lore.add("");
            for (String modifier : drop.modifiers()) {
                lore.add("<gray>" + modifier);
            }
        }

        RecipeItem item = RecipeItem.of(drop.itemId())
                .withLore(lore);

        return new RecipeResult(item, 1, slot, null);
    }

    private String getMobName(EntityType type) {
        return Arrays.stream(type.getKey().getKey().split("_"))
                .map(word -> Character.toUpperCase(word.charAt(0))
                        + word.substring(1))
                .collect(Collectors.joining(" "));
    }

    public RecipeItem getSpawnEggIcon(EntityType type) {
        String mobName = type.getKey().toString().toLowerCase();

        Material egg = Material.matchMaterial(
                mobName + "_spawn_egg"
        );

        if (egg == null) {
            egg = Material.ZOMBIE_SPAWN_EGG;
        }

        return RecipeItem.of(egg.getKey().toString());
    }

    private RecipeLayout getMobDropLayout(
            String mobName, boolean hasSource
    ) {
        String title = "<white><shift:-8>"
                + "<image:cer_mobdrops_gui:default_recipe_down_gui>"
                + "<shift:-168><dark_gray>"
                + mobName + " Drops";

        return new RecipeLayout(
                6, title, hasSource ? -1 : 4,
                49, 45, 48, 53
        );
    }
}
