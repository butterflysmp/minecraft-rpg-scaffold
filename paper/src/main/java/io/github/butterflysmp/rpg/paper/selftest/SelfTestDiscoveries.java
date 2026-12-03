package io.github.butterflysmp.rpg.paper.selftest;

import java.util.List;
import java.util.Optional;

/**
 * K5 (the seat's brief, 2026-12-03): THE SELFTEST MUST NOT TOUCH HIS REAL CATALOGUE. Every gate gives him items, and
 * each would be a discovery, so the run's snapshot captures his discoveries and the restore puts them back, read back,
 * on the RESTORED line. Pure: the snapshot hands its readings here.
 *
 * <p>The fields: {@code discoveries=<n>} for a captured set of n ids, {@code discoveries=none} when his file was not
 * loaded at capture (nothing is written back). On restore, a read-back that differs from the capture adds
 * {@code NOT-RESTORED=discoveries(<why>)}.
 */
final class SelfTestDiscoveries {

    private SelfTestDiscoveries() {}

    /** The CAPTURED and RESTORED value: the captured count, or {@code none}. */
    static String field(Optional<List<String>> captured) {
        return captured.map(ids -> Integer.toString(ids.size())).orElse("none");
    }

    /**
     * Empty when the restore read back exactly what was captured (or nothing was captured, so nothing was owed);
     * otherwise the reason, for {@code NOT-RESTORED=discoveries(<why>)}.
     *
     * @param captured his ids at capture, empty if his file was not loaded
     * @param written  whether the service accepted the write
     * @param readBack his ids after the write, empty if his file is not loaded now
     */
    static Optional<String> notRestored(Optional<List<String>> captured, boolean written,
                                        Optional<List<String>> readBack) {
        if (captured.isEmpty()) return Optional.empty();
        if (!written) return Optional.of("not-written");
        if (readBack.isEmpty()) return Optional.of("unreadable");
        if (!readBack.get().equals(captured.get())) {
            return Optional.of("read-back=" + readBack.get().size() + ",captured=" + captured.get().size());
        }
        return Optional.empty();
    }

    /** The RESTORED line's vanilla total-XP field: {@code vanilla_total=<captured>}, NOT-RESTORED if it reads otherwise. */
    static String totalField(int captured, int readBack) {
        return "vanilla_total=" + captured + (readBack == captured ? "" : " NOT-RESTORED=vanilla_total(read=" + readBack + ")");
    }
}
