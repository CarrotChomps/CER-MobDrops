package com.carrotc.cer.mobdrops.loot.model;

import java.util.List;

public record MobDrop(
        String itemId,
        int minAmount,
        int maxAmount,
        Double chance,
        List<String> conditions,
        List<String> modifiers
) {}
