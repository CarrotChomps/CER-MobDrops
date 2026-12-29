package com.carrotc.cer.mobdrops.loot.model;

import java.util.List;

public record LootTableData(
        String type,
        List<LootPool> pools
) {}
