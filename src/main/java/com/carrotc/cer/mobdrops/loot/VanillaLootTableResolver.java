package com.carrotc.cer.mobdrops.loot;

import com.carrotc.cer.mobdrops.loot.model.LootEntry;
import com.carrotc.cer.mobdrops.loot.model.LootPool;
import com.carrotc.cer.mobdrops.loot.model.MobDrop;
import com.google.gson.Gson;
import com.carrotc.cer.mobdrops.loot.model.LootTableData;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.loot.LootTable;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class VanillaLootTableResolver {

    private final Gson gson = new Gson();

    public LootTableData parse(Reader reader) {
        JsonObject json = JsonParser.parseReader(reader)
                .getAsJsonObject();

//        Bukkit.getLogger().info(gson.toJson(json));

//        Bukkit.getLogger().info("[MobDrops DEBUG] " + json.toString());

        return gson.fromJson(json, LootTableData.class);
    }

    public LootTableData read(LootTable table) {
        NamespacedKey key = table.getKey();

        String path = "data/" + key.getNamespace()
                + "/loot_table/" + key.getKey() + ".json";

        ClassLoader loader = Bukkit.getServer()
                .getClass().getClassLoader();

        try (InputStream stream = loader.getResourceAsStream(path)) {
            if (stream == null) {
                Bukkit.getLogger().warning(
                        "[MobDrops] Missing resource: " + path
                );
                return null;
            }

            try (Reader reader = new InputStreamReader(
                    stream, StandardCharsets.UTF_8)) {
                return parse(reader);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public List<MobDrop> resolveDrops(LootTableData data) {
        List<MobDrop> drops = new ArrayList<>();

        if (data == null || data.pools() == null)
            return drops;

        for (LootPool pool : data.pools()) {
            if (pool.entries() == null)
                continue;

            for (LootEntry entry : pool.entries()) {
                resolveEntry(entry, pool, drops);
            }
        }

        return drops;
    }

    private void resolveEntry(
            LootEntry entry,
            LootPool pool,
            List<MobDrop> drops
    ) {
        if ("minecraft:item".equals(entry.type())
                && entry.name() != null) {

            int[] amount = {1, 1};

            applyCount(entry.modifier(), amount);
            applyCount(pool.modifier(), amount);

            Double poolChance = calculateConditionChance(pool.condition());
            Double entryChance = calculateConditionChance(entry.condition());
            Double weightChance = calculateEntryChance(pool, entry);

            Double chance = null;

            if (poolChance != null
                    && entryChance != null
                    && weightChance != null
                    && pool.rolls() != null
                    && pool.rolls().isJsonPrimitive()
                    && pool.rolls().getAsDouble() == 1.0
                    && pool.entries().contains(entry)) {

                chance = poolChance
                        * entryChance
                        * weightChance
                        * calculateCountChance(amount);
            }

            drops.add(new MobDrop(
                    entry.name(),
                    amount[0],
                    amount[1],
                    chance,
                    List.of(),
                    List.of()
            ));
        }

        if (entry.children() != null) {
            for (LootEntry child : entry.children()) {
                resolveEntry(child, pool, drops);
            }
        }
    }

    private void applyCount(JsonElement modifier, int[] amount) {
        if (modifier == null || modifier.isJsonNull())
            return;

        if (modifier.isJsonArray()) {
            for (JsonElement element : modifier.getAsJsonArray()) {
                applyCount(element, amount);
            }
            return;
        }

        if (!modifier.isJsonObject())
            return;

        JsonObject object = modifier.getAsJsonObject();

        if (!object.has("type") || !object.has("count"))
            return;

        if (!"minecraft:set_count".equals(object.get("type").getAsString()))
            return;

        // Conditional modifiers need separate handling.
        if (object.has("condition"))
            return;

        JsonElement count = object.get("count");

        if (count.isJsonPrimitive() && count.getAsJsonPrimitive().isNumber()) {
            amount[0] = count.getAsInt();
            amount[1] = count.getAsInt();
        } else if (count.isJsonObject()) {
            JsonObject range = count.getAsJsonObject();

            if (range.has("min") && range.has("max")
                    && range.get("min").isJsonPrimitive()
                    && range.get("max").isJsonPrimitive()) {
                amount[0] = range.get("min").getAsInt();
                amount[1] = range.get("max").getAsInt();
            }
        }
    }

    private double calculateCountChance(int[] amount) {
        int min = amount[0];
        int max = amount[1];

        if (max <= 0)
            return 0.0;

        if (min >= 1)
            return 1.0;

        return (double) max / (max - min + 1);
    }

    private Double calculateConditionChance(JsonElement condition) {
        if (condition == null || condition.isJsonNull())
            return 1.0;

        if (!condition.isJsonObject())
            return null;

        JsonObject object = condition.getAsJsonObject();

        if (!object.has("type"))
            return null;

        return switch (object.get("type").getAsString()) {
            case "minecraft:random_chance" ->
                    object.get("chance").getAsDouble();

            case "minecraft:random_chance_with_enchanted_bonus" ->
                    object.get("unenchanted_chance").getAsDouble();

            case "minecraft:all_of" -> {
                double chance = 1.0;

                for (JsonElement term : object.getAsJsonArray("terms")) {
                    Double probability = calculateConditionChance(term);

                    if (probability == null)
                        yield null;

                    chance *= probability;
                }

                yield chance;
            }

            case "minecraft:killed_by_player" -> 1.0;

            default -> null;
        };
    }

    private Double calculateEntryChance(LootPool pool, LootEntry entry) {
        if (pool.entries().size() == 1)
            return 1.0;

        int totalWeight = 0;

        for (LootEntry candidate : pool.entries()) {
            // Conditional and composite entries need separate handling.
            if (candidate.condition() != null
                    || candidate.children() != null)
                return null;

            totalWeight += candidate.weight() == null
                    ? 1 : candidate.weight();
        }

        int weight = entry.weight() == null
                ? 1 : entry.weight();

        return totalWeight > 0
                ? (double) weight / totalWeight
                : null;
    }
}