package com.carrotc.cer.mobdrops.loot;

import io.lumine.mythic.api.mobs.MythicMob;
import io.lumine.mythic.core.drops.DropTable;

import java.util.ArrayList;
import java.util.List;

public class MythicDisplayMetadata {

    public List<String> getLore(DropTable table) {
        var config = table.getConfig();

        if (config == null) return List.of();

        return config.getStringList("MobDrops.Lore");
    }

    public List<String> getItemLore(
            DropTable table, String itemId
    ) {
        var config = table.getConfig();

        if (config == null) return List.of();

        return config.getStringList(
                "MobDrops.Items." + itemId + ".Lore"
        );
    }

    public List<String> getContext(
            DropTable table, String itemId
    ) {
        List<String> context = new ArrayList<>();

        context.addAll(getLore(table));
        context.addAll(getItemLore(table, itemId));

        return context;
    }

    public boolean isHidden(MythicMob mob) {
        return mob.getConfig().getBoolean("MobDrops.Hidden", false);
    }

    public String getSource(MythicMob mob) {
        return mob.getConfig().getString("MobDrops.Source", null);
    }
}