package give;

import net.osaris.alchemist.b.f;

import java.util.*;
import java.util.regex.Pattern;

/** Every item, block and resource the game knows, read from the game's own element table when the menu opens. */
final class Catalog {
    private Catalog() {}

    static final int ALL = 0, RESOURCES = 1, BLOCKS = 2, ITEMS = 3, TOOLS = 4, OTHER = 5;
    static final String[] TABS = {"All", "Resources", "Blocks", "Items", "Tools", "Other"};
    static final String[] KIND = {"", "Resource", "Block", "Item", "Tool / clothing", "Part / terrain"};

    static final class Entry {
        final f el;
        final int id, cat;
        String name;
        String lname;
        Entry(f el, int id, int cat, String name) { this.el = el; this.id = id; this.cat = cat; setName(name); }
        void setName(String n) { name = n; lname = n.toLowerCase(Locale.ROOT); }
    }

    private static final Pattern MARKUP = Pattern.compile("\\[#?[0-9A-Fa-f]{6,8}\\]|\\[\\]");

    static List<Entry> build() {
        List<Entry> out = new ArrayList<>();
        f[] dl = f.dl;
        if (dl == null) return out;
        Set<f> res = Collections.newSetFromMap(new IdentityHashMap<>());
        addAll(res, f.aV);
        addAll(res, f.aW);
        Set<Object> seenObj = Collections.newSetFromMap(new IdentityHashMap<>());
        Set<Integer> seenId = new HashSet<>();
        for (int i = 1; i < dl.length; i++) {
            f e = dl[i];
            if (e == null || e == f.dN || e.a != i) continue;
            try {
                int cat = classify(e, res.contains(e), seenObj);
                if (cat < 0) continue;
                int id = e.a();
                if (id <= 0 || f.d(id) != e || !seenId.add(id)) continue;     // must come back as this very element
                String name = nameOf(e);
                if (name == null) continue;
                out.add(new Entry(e, id, cat, name));
            } catch (Throwable ignored) { /* one odd element never breaks the menu */ }
        }
        disambiguate(out);
        out.sort((a, b) -> {
            int c = a.lname.compareTo(b.lname);
            return c != 0 ? c : Integer.compare(a.id, b.id);
        });
        return out;
    }

    private static void addAll(Set<f> set, f[] arr) {
        if (arr == null) return;
        for (f e : arr) if (e != null) set.add(e);
    }

    /** category of an element, or -1 when it is not something a player can hold */
    private static int classify(f e, boolean resource, Set<Object> seen) {
        if (e.er != null) return seen.add(e.er) ? OTHER : -1;            // terrain
        if (e.eq != null) return seen.add(e.eq) ? OTHER : -1;            // movable object
        if (e.es != null) return seen.add(e.es) ? OTHER : -1;            // item-assembler part
        if (e.et != null) return seen.add(e.et) ? OTHER : -1;            // rock / tree part
        if (e.eJ != null) {                                              // building block
            f canon = e.eJ.t != null ? e.eJ.t : e.eJ.s;
            if (canon != e && !resource) return -1;
            return resource ? RESOURCES : BLOCKS;
        }
        if (e.ep != null) {
            if (e.ep.hidden) return -1;
            if (e.ep.element != null && e.ep.element != e && !resource) return -1;
            if (resource) return RESOURCES;
            return e.ep.isTool || e.ep.isCloth || e.dp == 4 ? TOOLS : ITEMS;
        }
        return resource ? RESOURCES : -1;
    }

    private static String nameOf(f e) {
        String n = null;
        try { n = net.osaris.alchemist.as.a(e.ev); } catch (Throwable ignored) {}
        if (blank(n) && e.ep != null) { try { n = net.osaris.alchemist.as.a(e.ep.getName()); } catch (Throwable ignored) {} }
        if (blank(n)) { try { n = e.j(); } catch (Throwable ignored) {} if ("Unknown".equals(n)) n = null; }
        if (blank(n)) return null;
        n = MARKUP.matcher(n).replaceAll("").replace('\n', ' ').trim();
        return n.isEmpty() ? null : n;
    }

    private static boolean blank(String s) { return s == null || s.trim().isEmpty(); }

    /** blocks come in shapes with the same name: add the shape to the label, then a number for what is still identical */
    private static void disambiguate(List<Entry> list) {
        Map<String, List<Entry>> byName = new HashMap<>();
        for (Entry e : list) byName.computeIfAbsent(e.lname, k -> new ArrayList<>()).add(e);
        for (List<Entry> same : byName.values()) {
            if (same.size() < 2) continue;
            Map<String, List<Entry>> byLabel = new HashMap<>();
            for (Entry e : same) {
                String shape = null;
                if (e.cat == BLOCKS || e.cat == RESOURCES) { try { shape = e.el.j(); } catch (Throwable ignored) {} }
                if (shape != null && !"Unknown".equals(shape) && !e.lname.contains(shape.toLowerCase(Locale.ROOT))) e.setName(e.name + " (" + shape + ")");
                byLabel.computeIfAbsent(e.lname, k -> new ArrayList<>()).add(e);
            }
            for (List<Entry> dup : byLabel.values()) {
                if (dup.size() < 2) continue;
                dup.sort(Comparator.comparingInt(x -> x.id));
                for (int i = 0; i < dup.size(); i++) dup.get(i).setName(dup.get(i).name + " #" + (i + 1));
            }
        }
    }
}
