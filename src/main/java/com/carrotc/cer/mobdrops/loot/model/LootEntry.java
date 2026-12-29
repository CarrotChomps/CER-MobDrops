package com.carrotc.cer.mobdrops.loot.model;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.List;

public record LootEntry(
        String type,
        String name,
        Integer weight,
        Integer quality,
        List<LootEntry> children,
        JsonElement condition,
        JsonElement modifier,
        JsonElement value
) {}