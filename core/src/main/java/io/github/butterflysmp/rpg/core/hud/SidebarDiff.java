package io.github.butterflysmp.rpg.core.hud;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * WHAT TO SEND (the seat's S3, 2026-12-02: "sent only when a line differs from what he was last sent"). Line {@code i}
 * is one fixed score holder on his client, so a line is re-sent when its spans differ from the same row last sent, and a
 * row that is gone is reset. A line equal to what he holds is never sent.
 */
public final class SidebarDiff {

    private SidebarDiff() {}

    /** The rows of {@code now} that differ from the same row of {@code before} (or are new), in order. */
    public static List<Integer> changed(List<Sidebar.Line> before, List<Sidebar.Line> now) {
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < now.size(); i++) {
            if (i >= before.size() || !before.get(i).equals(now.get(i))) out.add(i);
        }
        return out;
    }

    /** The rows he holds that {@code now} no longer has, in order. */
    public static List<Integer> removed(List<Sidebar.Line> before, List<Sidebar.Line> now) {
        List<Integer> out = new ArrayList<>();
        for (int i = now.size(); i < before.size(); i++) out.add(i);
        return out;
    }

    /** S3's one trace line, by named fields. Rows are 0-based from the top (row 0 is the date). */
    public static String traceLine(String player, int lines, List<Integer> changed, List<Integer> removed, int tick) {
        return "SIDEBAR sent player=" + player + " lines=" + lines + " changed=" + list(changed) + " removed="
                + list(removed) + " tick=" + tick;
    }

    private static String list(List<Integer> rows) {
        return rows.stream().map(String::valueOf).collect(Collectors.joining(",", "[", "]"));
    }
}
