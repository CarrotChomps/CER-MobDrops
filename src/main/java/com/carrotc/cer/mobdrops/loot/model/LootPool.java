package com.carrotc.cer.mobdrops.loot.model;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.List;

public record LootPool(
        JsonElement rolls,
        List<LootEntry> entries,
        JsonElement condition,
        JsonElement modifier
) {}
