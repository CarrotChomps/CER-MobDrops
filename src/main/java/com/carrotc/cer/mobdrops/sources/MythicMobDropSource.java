package com.carrotc.cer.mobdrops.sources;

import com.carrotc.cer.mobdrops.display.DisplayRecipeHelper;
import com.carrotc.cer.mobdrops.loot.MythicDisplayMetadata;
import com.carrotc.cer.mobdrops.loot.MythicLootTableResolver;
import com.carrotc.cer.mobdrops.loot.model.MobDrop;
import dev.che1s.craftenginerecipe.api.DisplayRecipe;
import dev.che1s.craftenginerecipe.api.RecipeItem;
import dev.che1s.craftenginerecipe.api.RecipeResult;
import io.lumine.mythic.api.adapters.AbstractEntity;
import io.lumine.mythic.bukkit.MythicBukkit;
import io.lumine.mythic.bukkit.adapters.BukkitEntityType;
import org.bukkit.Bukkit;
import org.bukkit.entity.EntityType;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

public class MythicMobDropSource implements MobDropSource {

    private final MythicLootTableResolver resolver =
        new MythicLootTableResolver();

    private final DisplayRecipeHelper helper =
            new DisplayRecipeHelper();

    private final MythicDisplayMetadata metadata =
            new MythicDisplayMetadata();

    @Override
    public boolean isAvailable() {
        return Bukkit.getPluginManager()
                .isPluginEnabled("MythicMobs");
    }

    @Override
    public List<DisplayRecipe> capture() {
        if (!isAvailable()) return List.of();

        List<DisplayRecipe> recipes = new ArrayList<>();

        var mobs = MythicBukkit.inst()
                .getMobManager()
                .getMobTypes();

        for (var mob : mobs) {
            var table = mob.getDropTable();

            if (table == null || !table.hasDrops()) continue;

            List<RecipeResult> results = new ArrayList<>();
            int slot = 19;

            for (MobDrop drop : resolver.resolveDrops(table)) {
                results.add(helper.fromMobDrop(drop, slot++));
            }

            if (results.isEmpty()) continue;

            var entityType = BukkitEntityType.getMythicEntity(
                    mob.getEntityType()
            );

            EntityType baseType = entityType != null
                    ? entityType.getBukkitType()
                    : EntityType.ZOMBIE;

            var displayName = mob.getDisplayName();
            String name = displayName != null ? displayName.get() : null;

            if (name != null) {
                name = name.replaceAll("(?i)[§&][0-9A-FK-ORX]", "").trim();
            }

            if (name == null || name.isBlank()) {
                name = sanitizeName(mob.getInternalName());
            }

            String source = metadata.getSource(mob);

            RecipeItem icon = source != null && !source.isBlank()
                    ? RecipeItem.of(source)
                    : helper.getSpawnEggIcon(baseType);

            recipes.add(helper.fromMob(
                    "mobdrops:mythic/" +
                            mob.getInternalName().toLowerCase(Locale.ROOT),
                    name,
                    icon,
                    results,
                    source
            ));
        }

        return recipes;
    }

    private String sanitizeName(String name) {
        String formatted = name
                .replaceAll("([a-z0-9])([A-Z])", "$1 $2")
                .replace('_', ' ')
                .trim();

        return Arrays.stream(formatted.split("\\s+"))
                .filter(word -> !word.isEmpty())
                .map(word -> Character.toUpperCase(word.charAt(0))
                        + word.substring(1).toLowerCase(Locale.ROOT))
                .collect(Collectors.joining(" "));
    }
}
