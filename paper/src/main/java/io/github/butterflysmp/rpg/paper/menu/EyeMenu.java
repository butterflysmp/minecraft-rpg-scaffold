package io.github.butterflysmp.rpg.paper.menu;

import io.github.butterflysmp.rpg.core.keyitem.EyePrompt;
import io.github.butterflysmp.rpg.core.keyitem.EyeWords;
import io.github.butterflysmp.rpg.core.waypoint.ReadyCheck.Choice;
import io.github.butterflysmp.rpg.paper.keyitem.EyeService;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Set;

/**
 * THE EYE OF ENDERMAN'S THREE SCREENS (the seat's Eye brief, R2, R3 and R9, 2026-12-21), one chest of 27:
 *
 * <ul>
 *   <li>{@link Mode#PROMPT}, the HOLDER's: the notice, Confirm and Cancel. Cancel, or closing it, does nothing.</li>
 *   <li>{@link Mode#MEMBER}, each asked member's: the notice, Accept, Opt out and the countdown. Closing it without
 *       choosing is an opt out (SEAT PLACEHOLDER 2026-12-21).</li>
 *   <li>{@link Mode#WAITING}, the holder's after his Confirm: the notice, the countdown and who has answered. Closing it
 *       does nothing.</li>
 * </ul>
 *
 * <p><b>DISPLAY ONLY, by the framework's own guards</b> (R9, the house's slot policy): {@code Menu.handleClick} cancels
 * every click FIRST, and {@code handleDrag} refuses any drag touching a slot not in {@link #inputSlots}, which is empty;
 * {@link #acceptsInput} refuses every cursor. Nothing here gives, takes or moves an item.
 *
 * <p>The look (paper, two concretes, a clock whose amount is the seconds left, a book) is a SEAT PLACEHOLDER 2026-12-21.
 */
public final class EyeMenu extends Menu {

    public enum Mode { PROMPT, MEMBER, WAITING }

    static final int SIZE = 27;
    static final int NOTICE_SLOT = 4;
    static final int YES_SLOT = 11;
    static final int CLOCK_SLOT = 13;
    static final int NO_SLOT = 15;
    static final int ANSWERS_SLOT = 22;

    private final Mode mode;
    private final EyeService service;
    private final String eyeId;

    /**
     * @param eyeId the key item the holder used (PROMPT only; the others pass null)
     */
    public EyeMenu(Player viewer, Mode mode, EyeService service, String eyeId) {
        super(viewer, SIZE, MenuIcons.line(EyeWords.TITLE, NamedTextColor.DARK_GRAY));
        this.mode = mode;
        this.service = service;
        this.eyeId = eyeId;
        for (int slot = 0; slot < SIZE; slot++) getInventory().setItem(slot, MenuIcons.filler());
        getInventory().setItem(NOTICE_SLOT, MenuIcons.icon(Material.PAPER,
                MenuIcons.line(EyeWords.TITLE, NamedTextColor.LIGHT_PURPLE), gray(EyeWords.NOTICE)));
        switch (mode) {
            case PROMPT -> {
                getInventory().setItem(YES_SLOT, button(Material.LIME_CONCRETE, EyeWords.CONFIRM, NamedTextColor.GREEN));
                getInventory().setItem(NO_SLOT, button(Material.RED_CONCRETE, EyeWords.CANCEL, NamedTextColor.RED));
            }
            case MEMBER -> {
                getInventory().setItem(YES_SLOT, button(Material.LIME_CONCRETE, EyeWords.ACCEPT, NamedTextColor.GREEN));
                getInventory().setItem(NO_SLOT, button(Material.RED_CONCRETE, EyeWords.OPT_OUT, NamedTextColor.RED));
            }
            case WAITING -> { }
        }
    }

    public Mode mode() {
        return mode;
    }

    /** Whether this screen is still the one its viewer has open. */
    public boolean isOpen() {
        return viewer.getOpenInventory().getTopInventory().getHolder() == this;
    }

    /**
     * Once a second (R3): the clock's amount and name are the seconds left; on the holder's waiting screen, the list of who
     * has answered.
     */
    public void render(int secondsLeft, List<String> answers) {
        if (mode == Mode.PROMPT) return;
        ItemStack clock = MenuIcons.icon(Material.CLOCK, MenuIcons.line(EyeWords.timeLeft(secondsLeft),
                NamedTextColor.YELLOW), List.of());
        clock.setAmount(EyePrompt.clockAmount(secondsLeft));
        getInventory().setItem(CLOCK_SLOT, clock);
        if (mode == Mode.WAITING) {
            getInventory().setItem(ANSWERS_SLOT, MenuIcons.icon(Material.BOOK,
                    MenuIcons.line(EyeWords.WAITING, NamedTextColor.GOLD), gray(answers)));
        }
    }

    @Override
    protected Set<Integer> inputSlots() {
        return Set.of();
    }

    @Override
    protected boolean acceptsInput(ItemStack cursor) {
        return false;
    }

    @Override
    protected void onClick(MenuClick click) {
        int slot = click.slot();
        // THE ACTION CLOSES (RiftsAndPylonsMenu's shape; MenuNavigationSignatureTest's census lists these four by their
        // act): the act, then the close, then return. Confirm opens other players' screens, so the service hops before it
        // does anything (Menu: never open from inside a click).
        if (mode == Mode.PROMPT && slot == YES_SLOT) {
            service.confirmSoon(viewer, eyeId);
            viewer.closeInventory();
            return;
        }
        if (mode == Mode.PROMPT && slot == NO_SLOT) {
            service.cancel(viewer);
            viewer.closeInventory();
            return;
        }
        if (mode == Mode.MEMBER && slot == YES_SLOT) {
            service.choose(viewer, Choice.ACCEPT, "click");
            viewer.closeInventory();
            return;
        }
        if (mode == Mode.MEMBER && slot == NO_SLOT) {
            service.choose(viewer, Choice.OPT_OUT, "click");
            viewer.closeInventory();
            return;
        }
    }

    @Override
    protected void onClose(InventoryCloseEvent.Reason reason) {
        // Nothing to return: inputSlots() is empty, so he never had anything in here. A MEMBER's close without a choice is
        // his opt out (R4, SEAT PLACEHOLDER 2026-12-21); after a choice, or once the check is over, the service ignores it.
        if (mode == Mode.MEMBER) service.choose(viewer, Choice.OPT_OUT, "closed");
    }

    private static ItemStack button(Material m, String text, NamedTextColor color) {
        return MenuIcons.icon(m, MenuIcons.line(text, color), List.of());
    }

    private static List<Component> gray(List<String> lines) {
        return lines.stream().map(l -> MenuIcons.line(l, NamedTextColor.GRAY)).toList();
    }
}
