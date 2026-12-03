package give;

/**
 * ALL use of the game's own (obfuscated) classes that is not the window itself. Names are for one game build and are
 * re-checked offline against the real game jar by tools/CheckRefs.java at build time.
 *
 *   u.Z                       the local player (c.x); .bY its inventory (descriptors.Container); .aZ removed
 *   u.fT                      the world
 *   a.h                       true when this game runs the world itself (singleplayer or host)
 *   multiplayer.Multiplayer.isCoop   true in a co-op session
 *   l.aE                      chat line open
 *   i.l.m / i.l.a(window)     the open game window / open a window (named i.m in the 1.11d beta)
 *   Container                 .typeId[] .amount[] slots, .nbSlots .nbSlotsIn, .getMaxPerSlot(), .receiveElement(id, n, null)
 *   b.f                       an item / block / resource ("element"): .a() inventory id, f.d(id) back, .eT stackable
 */
final class GameBridge {
    private GameBridge() {}

    static net.osaris.alchemist.c.x player() {
        net.osaris.alchemist.c.x p = net.osaris.alchemist.u.Z;
        return p == null || p.aZ ? null : p;
    }

    static boolean inWorld() { return net.osaris.alchemist.u.fT != null && player() != null; }

    /** a world this game owns: singleplayer, not a co-op session and not somebody else's server */
    static boolean singleplayer() {
        return net.osaris.alchemist.a_K.h && !net.osaris.alchemist.multiplayer.Multiplayer.isCoop && player() != null && player().bY != null;
    }

    static boolean typing() { return net.osaris.alchemist.l.aE; }

    static net.osaris.alchemist.i.m window() { return net.osaris.alchemist.i.m.m; }

    static void open(net.osaris.alchemist.i.m w) { net.osaris.alchemist.i.m.a(w); }

    static void say(String msg) {
        try {
            net.osaris.alchemist.c.x p = net.osaris.alchemist.u.Z;
            if (p != null && p.bY != null) p.bY.message(msg); else net.osaris.alchemist.i.h.e(msg);
        } catch (Throwable ignored) {}
    }

    // ------------------------------------------------------------------ giving

    static int stackSize() {
        net.osaris.alchemist.c.x p = player();
        if (p == null || p.bY == null) return 100;
        try { return Math.max(1, p.bY.getMaxPerSlot()); } catch (Throwable t) { return 100; }
    }

    /**
     * How many of the element fit into the bag right now. Mirrors the game's own rule for receiving an element
     * (the slots from nbSlots - nbSlotsIn on; an empty slot takes a stack, a slot of the same stackable item its
     * free room), so the game's own "inventory full" overflow path (which drops loot into the world) never runs.
     */
    static int room(net.osaris.alchemist.b.f el, int id) {
        net.osaris.alchemist.c.x p = player();
        return p == null ? 0 : room(p.bY, el, id);
    }

    static int room(net.osaris.alchemist.descriptors.Container inv, net.osaris.alchemist.b.f el, int id) {
        if (inv == null) return 0;
        inv.canreceiveElement(id, 1);                              // the game's own lazy slot setup
        if (inv.typeId == null || inv.amount == null) return 0;
        int max = inv.getMaxPerSlot();
        int end = Math.min(inv.nbSlots, Math.min(inv.typeId.length, inv.amount.length));
        long total = 0;
        for (int i = Math.max(0, inv.nbSlots - inv.nbSlotsIn); i < end; i++) {
            int t = inv.typeId[i], a = inv.amount[i];
            if (t == 0 || a <= 0 || net.osaris.alchemist.b.f.d(t) == net.osaris.alchemist.b.f.dN) total += max;
            else if (el.eT && t == id && a < max) total += max - a;
        }
        return (int) Math.min(total, 1_000_000L);
    }

    /** put up to want of the element into the player's bag: returns how many went in (0 = bag full, -1 = not possible) */
    static int give(net.osaris.alchemist.b.f el, int id, int want) {
        if (!singleplayer() || want <= 0) return -1;
        if (net.osaris.alchemist.b.f.d(id) != el) return -1;       // the item no longer resolves to the same element
        int fit = Math.min(want, room(el, id));
        if (fit <= 0) return 0;
        return player().bY.receiveElement(id, fit, null);
    }
}
