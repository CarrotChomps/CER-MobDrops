package com.carrotc.cer.mobdrops.sources;

import dev.che1s.craftenginerecipe.api.DisplayRecipe;

import java.util.List;

public interface MobDropSource {

    boolean isAvailable();

    List<DisplayRecipe> capture();
}
