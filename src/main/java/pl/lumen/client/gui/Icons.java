package pl.lumen.client.gui;

import pl.lumen.client.core.Category;
import pl.lumen.client.gfx.Draw;

/** Small pixel icons drawn with plain rectangles, so they never depend on a font. */
public final class Icons {
    private Icons() {}

    public static final String[] COMBAT = {".....###", "....###.", "...###..", "#.###...", ".###....", ".##.....", "#.#.....", "........"};
    public static final String[] MOVEMENT = {"...#....", "....#...", ".#######", "....#...", "...#....", "........", ".######.", "........"};
    public static final String[] PLAYER = {"..####..", "..####..", "..####..", "...##...", ".######.", "########", "########", "........"};
    public static final String[] VISUALS = {"........", "..####..", ".#....#.", "#..##..#", "#..##..#", ".#....#.", "..####..", "........"};
    public static final String[] WORLD = {"..####..", ".#.##.#.", "#..##..#", "########", "########", "#..##..#", ".#.##.#.", "..####.."};
    public static final String[] MISC = {"........", "########", "..##....", "........", "########", "....##..", "........", "########"};
    public static final String[] PROFILES = {"........", "###.....", "########", "#......#", "#......#", "#......#", "########", "........"};
    public static final String[] FRIENDS = {".##..##.", ".##..##.", "..#..#..", "####.###", "####.###", "#..#.#..", "........", "........"};
    public static final String[] SAFETY = {"########", "########", "########", "########", ".######.", "..####..", "...##...", "........"};
    public static final String[] WAYPOINTS = {"..####..", ".######.", ".##..##.", ".######.", "..####..", "...##...", "...#....", "........"};
    public static final String[] BINDS = {"........", "..###...", ".#...#..", ".#...#..", "..###...", "...#....", "...##...", "...#.##."};

    public static String[] of(Category c) {
        return switch (c) {
            case COMBAT -> COMBAT;
            case MOVEMENT -> MOVEMENT;
            case PLAYER -> PLAYER;
            case VISUALS -> VISUALS;
            case WORLD -> WORLD;
            case MISC -> MISC;
        };
    }

    public static void draw(Draw d, String[] grid, int x, int y, int scale, int color) {
        for (int r = 0; r < grid.length; r++) {
            String row = grid[r];
            int start = -1;
            for (int c = 0; c <= row.length(); c++) {
                boolean on = c < row.length() && row.charAt(c) == '#';
                if (on && start < 0) start = c;
                if (!on && start >= 0) {
                    d.rect(x + start * scale, y + r * scale, (c - start) * scale, scale, color);
                    start = -1;
                }
            }
        }
    }
}
