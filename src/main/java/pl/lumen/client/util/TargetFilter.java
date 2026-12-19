package pl.lumen.client.util;

import java.util.List;
import pl.lumen.client.core.Setting;

/** The "who counts as a target" settings shared by several modules. */
public final class TargetFilter {
    public final Setting.Bool players = new Setting.Bool("Players", "Include other players", true);
    public final Setting.Bool hostile = new Setting.Bool("Hostile mobs", "Include monsters", true);
    public final Setting.Bool passive = new Setting.Bool("Passive mobs", "Include animals and villagers", false);
    public final Setting.Bool invisible = new Setting.Bool("Invisible", "Include invisible entities", false);

    public List<Setting<?>> all() { return List.of(players, hostile, passive, invisible); }
}
