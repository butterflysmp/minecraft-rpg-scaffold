package io.github.butterflysmp.rpg.core.fight;

import org.junit.jupiter.api.Test;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * F10 PART 3 (the seat's brief W3, 2026-12-18, B9): every wave log line, executed whole, so a gate can copy its form
 * from here. Each assertion is on the WHOLE line. Run under a comma-decimal default locale to prove {@code Locale.ROOT}.
 */
class WaveLinesTest {

    private static final WaveDirector.Snapshot SNAP = new WaveDirector.Snapshot("bells", 1, 2, 5, 7, "wall",
            WaveDirector.Wait.CAP, 300, false);

    @Test
    void everyLineIsExecutedWhole() {
        Locale before = Locale.getDefault();
        Locale.setDefault(Locale.GERMANY);
        try {
            assertEquals("FIGHT waves on start=first_slow_close gs=100 t=0",
                    WaveLines.armed(0, true, "first_slow_close", 100));
            assertEquals("FIGHT waves off t=0", WaveLines.armed(0, false, "first_slow_close", 100));
            assertEquals("FIGHT waves-failed t=77 where=tick error=java.lang.IllegalStateException: no wave group 'x' a b",
                    WaveLines.failed(77, "tick", "java.lang.IllegalStateException: no wave group 'x'\na b"));
            assertEquals("FIGHT waves-start t=12 rule=first_slow_close", WaveLines.start(12, "first_slow_close"));
            assertEquals("FIGHT wave-roll t=12 group=bells counting_size=2", WaveLines.roll(12, "bells", 2));
            assertEquals("FIGHT wave-release t=13 group=host counting_size=5 orders=6 fodder_skipped=1",
                    WaveLines.release(13, "host", 5, 6, 1));
            assertEquals("FIGHT wave-spawn t=13 kind=GROUP group=riders mob=skreel token=4 at=-12.50 1.00 30.25"
                            + " fraction=0.75 mount=0000-mount",
                    WaveLines.spawn(13, WaveDirector.Kind.GROUP, "riders", "skreel", 4, -12.5, 1.0, 30.25, 0.75,
                            "0000-mount"));
            assertEquals("FIGHT wave-spawn t=100 kind=TRICKLE group=- mob=enderman token=9 at=3.00 1.00 -4.00"
                            + " fraction=1.00 mount=none",
                    WaveLines.spawn(100, WaveDirector.Kind.TRICKLE, null, "enderman", 9, 3.0, 1.0, -4.0, 1.0, "none"));
            assertEquals("FIGHT wave-failed t=13 kind=GROUP group=wall mob=phalanx token=5 asked=40.00 0.00"
                            + " why=no-ground tried=4 no_floor=3 near_player=1",
                    WaveLines.noGround(13, WaveDirector.Kind.GROUP, "wall", "phalanx", 5, 40.0, 0.0,
                            new WaveGround.Pick(false, 0, 0, 0, 0, 4, 3, 1)));
            assertEquals("FIGHT wave-failed t=13 kind=TRICKLE group=- mob=enderman token=6"
                            + " why=refused:PASSIVE_GEAR_SCORE",
                    WaveLines.refused(13, WaveDirector.Kind.TRICKLE, null, "enderman", 6, "PASSIVE_GEAR_SCORE"));
            assertEquals("FIGHT wave-died t=20 token=4 mob=skreel group=riders current=bells counting=1/2 wave_alive=5"
                            + " fodder_alive=7 by=Ben", WaveLines.gone(20, "died", 4, "skreel", "riders", SNAP, "Ben"));
            assertEquals("FIGHT wave-removed t=40 token=9 mob=enderman group=- current=bells counting=1/2 wave_alive=5"
                            + " fodder_alive=7 by=invalid", WaveLines.gone(40, "removed", 9, "enderman", null, SNAP,
                    "invalid"));
            assertEquals("FIGHT wave-mount-died t=21 mount=m-1 mob=withered_mount by=-",
                    WaveLines.mountGone(21, "died", "m-1", "withered_mount", "-"));
            assertEquals("FIGHT wave-adopt t=22 parent=3 child=11 mob=phage id=c-1",
                    WaveLines.adopted(22, 3, 11, "phage", "c-1"));
            assertEquals("FIGHT wave-adopt t=22 parent=3 child=none mob=phage id=c-2 removed=true why=stopped",
                    WaveLines.adoptRefused(22, 3, "phage", "c-2", "stopped"));
            assertEquals("FIGHT wave-stall t=520 group=wall waiting=CAP since=320 for=200 wave_alive=22"
                    + " counting_size=4 max_alive=24", WaveLines.stall(520, "wall", 320, 22, 24, 4));
            assertEquals("FIGHT waves-end t=600 why=win removed=9 tokened=8 mounts=1",
                    WaveLines.end(600, "win", 9, 8, 1));
            assertEquals(" waves=on group=bells counting=1/2 wave_alive=5 fodder_alive=7 waiting=wall(CAP since 300)"
                    + " owned=12 mounts=1 stopped=false angered=3", WaveLines.probe(SNAP, 12, 1, 3));
            // F10 part 4 (the seat's brief W4 and its ruling, 2026-12-18): the channel's three lines.
            assertEquals("FIGHT wave-channel-start t=1200 fodder_alive=6 targeted=4 inside=2",
                    WaveLines.channelStart(1200, 6, 4, 2));
            assertEquals("FIGHT wave-channel-target t=1220 targeted=1 fodder_alive=7 inside=2",
                    WaveLines.channelAgain(1220, 1, 7, 2));
            assertEquals("FIGHT wave-channel-end t=1800 fodder_alive=5 on_participant=4",
                    WaveLines.channelEnd(1800, 5, 4));
            // Update 7 (the seat's brief W4, 2026-12-21): the hunt's line.
            assertEquals("FIGHT wave-hunt t=1240 alive=6 targeted=2 none_eligible=1",
                    WaveLines.hunt(1240, 6, 2, 1));
            assertEquals(" waves=off", WaveLines.probeOff());
        } finally {
            Locale.setDefault(before);
        }
    }
}
