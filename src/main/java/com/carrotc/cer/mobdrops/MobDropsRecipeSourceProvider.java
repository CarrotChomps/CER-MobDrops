package com.carrotc.cer.mobdrops;

import dev.che1s.craftenginerecipe.api.extension.RecipeSource;
import dev.che1s.craftenginerecipe.api.extension.RecipeSourceProvider;
import dev.che1s.craftenginerecipe.api.extension.SourceContext;

public class MobDropsRecipeSourceProvider implements RecipeSourceProvider {
    @Override
    public String id() {
        return "mobdrops";
    }

    @Override
    public RecipeSource create(SourceContext sourceContext) {
        return new MobDropsRecipeSource();
    }
}
