package com.carrotc.cer.mobdrops.loot;

import com.carrotc.cer.mobdrops.loot.model.MobDrop;
import io.lumine.mythic.api.adapters.AbstractEntity;
import io.lumine.mythic.core.drops.Drop;
import io.lumine.mythic.core.drops.DropTable;
import io.lumine.mythic.core.drops.droppables.CustomDrop;
import io.lumine.mythic.core.drops.droppables.DropTableDrop;
import io.lumine.mythic.core.drops.droppables.VanillaItemDrop;
import io.lumine.mythic.core.skills.placeholders.parsers.RandomDouble;
import io.lumine.mythic.core.skills.placeholders.parsers.StaticDouble;
import org.bukkit.Bukkit;
import org.bukkit.Material;

import java.util.*;

public class MythicLootTableResolver {

    private final MythicDisplayMetadata metadata =
        new MythicDisplayMetadata();

    public MobDrop resolveDrop(Drop drop) {
        int[] amount = resolveAmount(drop);

        if (amount == null) return null;

        String itemId = resolveItemId(drop);

        if (itemId == null) return null;

        return new MobDrop(
                itemId,
                amount[0],
                amount[1],
                resolveChance(drop),
                List.of(),
                List.of()
        );
    }

    private String resolveItemId(Drop drop) {
        if (drop instanceof VanillaItemDrop) {
            String materialName = drop.getLine()
                    .split("\\s+", 2)[0];

            Material material = Material.matchMaterial(materialName);

            if (material != null && material.isItem()) {
                return material.getKey().toString();
            }
        }

        if (drop instanceof CustomDrop custom) {
            String line = custom.getLine();

            if (line.startsWith("craftengine:")
                    || line.startsWith("ce:")) {

                String itemId = custom.getDropVar();

                if (itemId != null && !itemId.isBlank()) {
                    return itemId;
                }
            }
        }

        return null;
    }

    private Double resolveChance(Drop drop) {
        if (drop.getDropChance() != null) {
            return null; // Dynamic probability
        }

        return Math.clamp(drop.getWeight(), 0.0, 1.0);
    }

    private int[] resolveRolls(Drop drop) {
        var amount = drop.getDropAmount();

        if (amount instanceof RandomDouble range) {
            return new int[]{
                    Math.max(0, (int) Math.ceil(range.getMin())),
                    Math.max(0, (int) Math.ceil(range.getMax()))
            };
        }

        if (amount instanceof StaticDouble value) {
            int count = Math.max(0, (int) Math.ceil(
                    value.get((AbstractEntity) null)
            ));

            return new int[]{count, count};
        }

        return null;
    }

    private int[] resolveAmount(Drop drop) {
        var amount = drop.getDropAmount();

        if (amount instanceof RandomDouble range) {
            return new int[]{
                    (int) range.getMin(),
                    (int) range.getMax()
            };
        }

        if (amount instanceof StaticDouble value) {
            int count = (int) value.get((AbstractEntity) null);
            return new int[]{count, count};
        }

        return null; // Dynamic quantity
    }

    public List<MobDrop> resolveDrops(DropTable table) {
        return resolveDrops(table, Collections.newSetFromMap(
                new IdentityHashMap<>()
        ));
    }

    private List<MobDrop> resolveDrops(
            DropTable table,
            Set<DropTable> visited
    ) {
        List<MobDrop> results = new ArrayList<>();

        if (table == null || !visited.add(table)) {
            return results;
        }

        try {

            var config = table.getConfig();

            boolean limited = config != null
                    && config.getInteger("MaxItems",
                    config.getInteger("TotalItems", -1)) > 0;

            boolean conditional = config != null
                    && (!config.getStringList("Conditions").isEmpty()
                    || !config.getStringList("TriggerConditions").isEmpty());

            for (Drop drop : table.getDrops().getView()) {
                Double chance = table.usesWeights()
                        ? resolveWeightedChance(table, drop)
                        : resolveChance(drop);

                if ((!table.usesWeights() && limited)
                        || !drop.getConditions().isEmpty()
                        || !drop.getTriggerConditions().isEmpty()) {
                    chance = null;
                }

                if (drop instanceof DropTableDrop nested) {
                    int[] rolls = resolveRolls(drop);

                    for (MobDrop child : resolveDrops(
                            nested.getDropTable(), visited)) {

                        Double combinedChance = null;

                        if (chance != null && child.chance() != null
                                && rolls != null
                                && rolls[0] == 1 && rolls[1] == 1) {
                            combinedChance = chance * child.chance();
                        }

                        int max = rolls != null
                                ? child.maxAmount() * rolls[1]
                                : child.maxAmount();

                        results.add(new MobDrop(
                                child.itemId(),
                                child.minAmount(),
                                max,
                                combinedChance,
                                resolveContext(table, child),
                                child.modifiers()
                        ));
                    }

                    continue;
                }

                MobDrop resolved = resolveDrop(drop);

                if (resolved != null) {
                    int maxAmount = resolved.maxAmount();

                    if (table.usesWeights()) {
                        maxAmount *= resolveWeightedRolls(table)[1];
                    }

                    results.add(new MobDrop(
                            resolved.itemId(),
                            resolved.minAmount(),
                            maxAmount,
                            chance,
                            resolveContext(table, resolved),
                            resolved.modifiers()
                    ));
                }
            }

            return !table.usesWeights()
                    && !limited
                    && table.getDrops().getView().stream()
                    .noneMatch(drop -> drop instanceof DropTableDrop)
                    ? aggregateIndependentDrops(results)
                    : results;
        } finally {
            visited.remove(table);
        }
    }

    private List<String> resolveContext(
            DropTable table, MobDrop drop
    ) {
        Set<String> context = new LinkedHashSet<>(
                drop.conditions()
        );

        context.addAll(
                metadata.getContext(table, drop.itemId())
        );

        return List.copyOf(context);
    }

    private int[] resolveWeightedRolls(DropTable table) {
        var config = table.getConfig();
        if (config == null) return new int[]{1, 1};

        int total = config.getInteger("TotalItems", -1);
        int min = config.getInteger("MinItems", total);
        int max = config.getInteger("MaxItems", total);

        if (max <= 0) max = table.getDrops().getView().size();

        return new int[]{min, Math.max(min, max)};
    }

    private Double resolveWeightedChance(DropTable table, Drop drop) {
        double totalWeight = table.getDrops().getWeight();

        if (totalWeight <= 0) return null;

        double probability = Math.clamp(
                drop.getWeight() / totalWeight, 0.0, 1.0
        );

        int[] rolls = resolveWeightedRolls(table);

        double chance = 0.0;

        for (int n = rolls[0]; n <= rolls[1]; n++) {
            chance += 1.0 - Math.pow(1.0 - probability, n);
        }

        return chance / (rolls[1] - rolls[0] + 1);
    }

    private List<MobDrop> aggregateIndependentDrops(List<MobDrop> drops) {
        record DropKey(
                String itemId,
                List<String> conditions,
                List<String> modifiers
        ) {}

        Map<DropKey, MobDrop> merged = new LinkedHashMap<>();
        List<MobDrop> unresolved = new ArrayList<>();

        for (MobDrop drop : drops) {
            if (drop.chance() == null) {
                unresolved.add(drop);
                continue;
            }

            DropKey key = new DropKey(
                    drop.itemId(),
                    drop.conditions(),
                    drop.modifiers()
            );

            merged.merge(key, drop, (a, b) -> {
                double chance = 1.0
                        - (1.0 - a.chance())
                        * (1.0 - b.chance());

                int min;

                if (a.chance() == 1.0 && b.chance() == 1.0) {
                    min = a.minAmount() + b.minAmount();
                } else if (a.chance() == 1.0) {
                    min = a.minAmount();
                } else if (b.chance() == 1.0) {
                    min = b.minAmount();
                } else {
                    min = Math.min(a.minAmount(), b.minAmount());
                }

                return new MobDrop(
                        a.itemId(),
                        min,
                        a.maxAmount() + b.maxAmount(),
                        chance,
                        a.conditions(),
                        a.modifiers()
                );
            });
        }

        List<MobDrop> results = new ArrayList<>(merged.values());
        results.addAll(unresolved);

        return results;
    }
}