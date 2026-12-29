package com.carrotc.cer.mobdrops.sources;

import com.carrotc.cer.mobdrops.display.DisplayRecipeHelper;
import com.carrotc.cer.mobdrops.loot.VanillaLootTableResolver;
import com.carrotc.cer.mobdrops.loot.model.LootTableData;
import com.carrotc.cer.mobdrops.loot.model.MobDrop;
import dev.che1s.craftenginerecipe.api.*;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.EntityType;
import org.bukkit.loot.LootTable;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class VanillaMobDropSource implements MobDropSource {

    private final VanillaLootTableResolver resolver =
            new VanillaLootTableResolver();

    private final DisplayRecipeHelper helper =
            new DisplayRecipeHelper();

    @Override
    public boolean isAvailable() {
        return true;
    }

    @Override
    public List<DisplayRecipe> capture() {
        List<DisplayRecipe> recipes = new ArrayList<>();

        for (EntityType type : EntityType.values()) {
            if (!type.isAlive() || !type.isSpawnable()) {
                continue;
            }

            NamespacedKey key = NamespacedKey.minecraft(
                    "entities/" + type.getKey().getKey()
            );

            LootTable table = Bukkit.getLootTable(key);

            if (table == null) {
                continue;
            }

            List<RecipeResult> results = resolveDrops(table);

            if (!results.isEmpty()) {
                recipes.add(helper.fromLootTable(type, table, results));
            }
        }

        return recipes;
    }

    private List<RecipeResult> resolveDrops(LootTable table) {
        LootTableData data = resolver.read(table);
        List<MobDrop> drops = resolver.resolveDrops(data);

        List<RecipeResult> results = new ArrayList<>();
        int slot = 19;

        for (MobDrop drop : drops) {
            results.add(helper.fromMobDrop(drop, slot++));
        }

        return results;
    }
}