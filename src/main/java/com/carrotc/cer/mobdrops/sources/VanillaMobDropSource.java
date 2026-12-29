package com.carrotc.cer.mobdrops.sources;

import dev.che1s.craftenginerecipe.api.*;
import java.util.List;

public final class VanillaMobDropSource implements MobDropSource {

    @Override
    public boolean isAvailable() {
        return true;
    }

    @Override
    public List<DisplayRecipe> capture() {
        return List.of(
                new DisplayRecipe(
                        "mobdrops:zombie",
                        new RecipeWorkstation(
                                "mobdrops:zombie",
                                RecipeItem.of("minecraft:zombie_head"),
                                "Zombie"
                        ),
                        RecipeLayout.defaults(),
                        List.of(),
                        List.of(
                                new RecipeResult(
                                        RecipeItem.of("minecraft:rotten_flesh"),
                                        1,
                                        22,
                                        "Test drop"
                                )
                        ),
                        List.of("Dropped by zombies"),
                        null,
                        null
                )
        );
    }
}