package io.github.penguincre8te.create_chronoschunkloader.anchor;

import net.minecraft.world.item.Item;

/** Reusable manual charging tool. Interaction is validated by the anchor on the server. */
public class WinderItem extends Item {
    private final long chargeTicks;

    public WinderItem(Properties properties, long chargeTicks) {
        super(properties);
        this.chargeTicks = chargeTicks;
    }

    public long chargeTicks() { return chargeTicks; }
}
