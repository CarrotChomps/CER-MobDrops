package com.carrotc.cer.mobdrops;

import com.carrotc.cer.mobdrops.sources.*;
import dev.che1s.craftenginerecipe.api.DisplayRecipe;
import dev.che1s.craftenginerecipe.api.extension.RecipeSource;

import java.util.List;

public final class MobDropsRecipeSource implements RecipeSource {

    private final List<MobDropSource> sources = List.of(
            new VanillaMobDropSource(),
            new MythicMobDropSource()
    );

    @Override
    public String id() {
        return "mobdrops";
    }

    @Override
    public boolean ready() {
        return true;
    }

    @Override
    public long revision() {
        return 1L;
    }

    @Override
    public List<DisplayRecipe> capture() {
        return sources.stream()
                .filter(MobDropSource::isAvailable)
                .flatMap(source -> source.capture().stream())
                .toList();
    }
}