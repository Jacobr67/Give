package give;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g3d.ModelBatch;
import edenmod.api.ModApi;
import net.osaris.alchemist.i.a.c;

import java.util.ArrayList;
import java.util.List;

/**
 * The Give window: a grid of every item in the game, drawn with the game's own item icon renderer, with category tabs,
 * a search line (just type), an amount selector and paging. Click an item to put it in your bag (right click = 1).
 * Built from the game's own panel and buttons, like the other mod windows.
 */
public class GiveUI extends net.osaris.alchemist.i.l {
    static final int[] AMOUNTS = {1, 10, 100, -1};
    private static final String[] AMOUNT_LABELS = {"1", "10", "100", "Stack"};
    private static final int COLS = 12, ROWS = 5, PER_PAGE = COLS * ROWS;
    private static final float PW = 15.4f, PH = 9.7f;
    private static final float PITCH = 1.2f, GRID_LEFT = -7.2f, GRID_TOP = 2.5f;
    private static final Color GREEN = new Color(0.45f, 1f, 0.45f, 1f), RED = new Color(1f, 0.5f, 0.45f, 1f),
            YELLOW = new Color(1f, 0.85f, 0.3f, 1f), GREY = new Color(0.8f, 0.8f, 0.85f, 1f), HOVER = new Color(0.65f, 0.9f, 1f, 1f);

    private final List<Catalog.Entry> all = new ArrayList<>();
    private final List<Catalog.Entry> shown = new ArrayList<>();
    private final int[] tabCount = new int[Catalog.TABS.length];
    private boolean built;
    private int tab, page, amountIdx = Config.defaultAmount;
    private String search = "";
    private String message = "";
    private Color messageColor = GREY;
    private boolean broken;

    private net.osaris.alchemist.i.n grid;
    private c panel, searchBox, clear, amountLabel, info, msg, pageLabel, prev, next, close;
    private final c[] tabs = new c[Catalog.TABS.length];
    private final c[] amounts = new c[AMOUNTS.length];

    private static float scale() {
        return Math.min(net.osaris.alchemist.u.n() / 1080.0f * 100.0f, net.osaris.alchemist.u.m() / 1920.0f * 100.0f);
    }

    private static c button(String text, float x, float y, float w, float h) {
        c b = new c(text, x, y, w, h);
        b.setToButton(false);
        b.alignH = 1; b.alignV = 1;
        b.textSize = b.textSize * 0.8f;
        return b;
    }

    private static c label(String text, float x, float y, float w, float h, int align, float size) {
        c l = new c(text, x, y, w, h);
        l.alignH = 1; l.alignV = 1;
        l.textAlign = align;
        l.textSize = l.textSize * size;
        return l;
    }

    @Override
    public void c() {
        panel = new c("Give", 0f, 0f, PW, PH);
        panel.texture = net.osaris.alchemist.u.cL;
        panel.alignH = 1; panel.alignV = 1;
        panel.textOffsetY = PH - 0.8f;
        float x = -6.85f;
        for (int i = 0; i < tabs.length; i++) { tabs[i] = button(Catalog.TABS[i], x + 1.1f + i * 2.3f, 3.78f, 2.2f, 0.55f); }
        searchBox = button("", -4.3f, 3.05f, 5.8f, 0.55f);
        searchBox.textSize = searchBox.textSize * 1.0f;
        clear = button("Clear", -0.7f, 3.05f, 1.2f, 0.55f);
        amountLabel = label("Amount", 0.85f, 3.05f, 1.6f, 0.55f, 1, 0.8f);
        float[] w = {1.2f, 1.2f, 1.3f, 1.6f};
        float left = 1.7f;
        for (int i = 0; i < amounts.length; i++) { amounts[i] = button(AMOUNT_LABELS[i], left + w[i] * 0.5f, 3.05f, w[i], 0.55f); left += w[i] + 0.1f; }
        info = label("", -3.2f, -3.9f, 8.0f, 0.5f, 8, 0.8f);
        msg = label("", -2.6f, -4.45f, 9.6f, 0.5f, 8, 0.75f);
        prev = button("Prev", 2.2f, -3.9f, 1.6f, 0.5f);
        pageLabel = label("", 4.4f, -3.9f, 2.6f, 0.5f, 1, 0.8f);
        next = button("Next", 6.6f, -3.9f, 1.6f, 0.5f);
        close = button("Close", 6.6f, -4.45f, 1.6f, 0.5f);
        if (grid == null) grid = new net.osaris.alchemist.i.n(PER_PAGE + 8, 2);
        if (!built) {
            built = true;
            try { all.addAll(Catalog.build()); }
            catch (Throwable t) { ModApi.error(GiveMod.ID, "item list", t); message = "Could not read the item list."; messageColor = RED; }
            ModApi.log(GiveMod.ID, "menu opened: " + all.size() + " items");
            refilter();
            if (all.isEmpty() && message.isEmpty()) { message = "No items found."; messageColor = RED; }
        }
    }

    // ------------------------------------------------------------------ list

    private void refilter() {
        shown.clear();
        java.util.Arrays.fill(tabCount, 0);
        String[] terms = search.trim().toLowerCase(java.util.Locale.ROOT).split("\\s+");
        for (Catalog.Entry e : all) {
            boolean ok = true;
            for (String t : terms) if (!t.isEmpty() && !e.lname.contains(t)) { ok = false; break; }
            if (!ok) continue;
            tabCount[Catalog.ALL]++;
            tabCount[e.cat]++;
            if (tab == Catalog.ALL || tab == e.cat) shown.add(e);
        }
        int last = pageCount() - 1;
        if (page > last) page = last;
        if (page < 0) page = 0;
    }

    private int pageCount() { return Math.max(1, (shown.size() + PER_PAGE - 1) / PER_PAGE); }

    private void turn(int d) {
        int n = Math.max(0, Math.min(pageCount() - 1, page + d));
        page = n;
    }

    private int amount() { return AMOUNTS[amountIdx] < 0 ? GameBridge.stackSize() : AMOUNTS[amountIdx]; }

    // ------------------------------------------------------------------ geometry (pixels, y up)

    private float cellX(int col, float s) { return net.osaris.alchemist.u.m() * 0.5f + (GRID_LEFT + col * PITCH) * s; }
    private float cellY(int row, float s) { return net.osaris.alchemist.u.n() * 0.5f + (GRID_TOP - (row + 1) * PITCH) * s; }

    /** index into shown under the mouse, or -1 */
    private int cellAt(int mx, int my, float s) {
        float py = net.osaris.alchemist.u.n() - my;
        for (int r = 0; r < ROWS; r++) {
            for (int col = 0; col < COLS; col++) {
                int idx = page * PER_PAGE + r * COLS + col;
                if (idx >= shown.size()) return -1;
                float x = cellX(col, s), y = cellY(r, s);
                if (mx >= x && mx <= x + PITCH * s && py >= y && py <= y + PITCH * s) return idx;
            }
        }
        return -1;
    }

    // ------------------------------------------------------------------ draw

    @Override
    public void a(float dt, SpriteBatch sb, ModelBatch mb, float s, BitmapFont font) {
        if (panel == null || broken) return;
        try {
            draw(dt, sb, mb, s, font);
        } catch (Throwable t) {
            broken = true;
            StringBuilder on = new StringBuilder();
            for (int k = page * PER_PAGE; k < Math.min(shown.size(), (page + 1) * PER_PAGE); k++) on.append(k == page * PER_PAGE ? "" : ", ").append(shown.get(k).name);
            ModApi.error(GiveMod.ID, "drawing the menu (closing it). Page " + (page + 1) + " showed: " + on, t);
            try { if (sb.isDrawing()) sb.end(); } catch (Throwable ignored) {}
            try { mb.end(); } catch (Throwable ignored) {}
            e();
            GameBridge.say("Give could not draw its menu and closed. See the loader log.");
        }
    }

    private void draw(float dt, SpriteBatch sb, ModelBatch mb, float s, BitmapFont font) {
        int mx = Gdx.input.getX(), my = Gdx.input.getY();
        int hover = cellAt(mx, my, s);
        // texts
        for (int i = 0; i < tabs.length; i++) {
            tabs[i].text = Catalog.TABS[i] + " " + tabCount[i];
            tabs[i].textColor = i == tab ? GREEN : Color.WHITE;
        }
        boolean cursor = (System.currentTimeMillis() / 500L) % 2L == 0L;
        searchBox.text = search.isEmpty() ? "Type to search" + (cursor ? " _" : "") : "Search: " + search + (cursor ? "_" : "");
        searchBox.textColor = search.isEmpty() ? GREY : Color.WHITE;
        for (int i = 0; i < amounts.length; i++) {
            amounts[i].text = i == 3 ? "Stack " + GameBridge.stackSize() : AMOUNT_LABELS[i];
            amounts[i].textColor = i == amountIdx ? GREEN : Color.WHITE;
        }
        if (hover >= 0) {
            Catalog.Entry e = shown.get(hover);
            info.text = e.name + "   -   " + Catalog.KIND[e.cat] + "   -   id " + e.id;
            info.textColor = HOVER;
        } else {
            info.text = shown.isEmpty() ? "Nothing matches." : shown.size() + " items. Click one to give it, right click gives 1.";
            info.textColor = GREY;
        }
        msg.text = message.isEmpty() ? "Type to search. Wheel or arrows change page. " + Config.keyName + " or Esc closes." : message;
        msg.textColor = message.isEmpty() ? GREY : messageColor;
        pageLabel.text = "Page " + (page + 1) + " / " + pageCount();
        prev.visible = next.visible = pageCount() > 1;

        sb.begin();
        panel.draw(dt, sb, mb, s, font);
        for (c t : tabs) t.draw(dt, sb, mb, s, font);
        searchBox.draw(dt, sb, mb, s, font);
        clear.draw(dt, sb, mb, s, font);
        amountLabel.draw(dt, sb, mb, s, font);
        for (c a : amounts) a.draw(dt, sb, mb, s, font);
        info.draw(dt, sb, mb, s, font);
        msg.draw(dt, sb, mb, s, font);
        if (prev.visible) { prev.draw(dt, sb, mb, s, font); next.draw(dt, sb, mb, s, font); }
        pageLabel.draw(dt, sb, mb, s, font);
        close.draw(dt, sb, mb, s, font);
        // slot frames
        int first = page * PER_PAGE;
        int count = Math.min(PER_PAGE, shown.size() - first);
        for (int k = 0; k < count; k++) {
            int r = k / COLS, col = k % COLS;
            float size = s;
            float x = cellX(col, s) + 0.1f * s, y = cellY(r, s) + 0.1f * s;
            if (first + k == hover) sb.setColor(HOVER); else sb.setColor(Color.WHITE);
            sb.draw(net.osaris.alchemist.u.dk, x - size * 0.07f, y - size * 0.06f, size * 1.14f, size * 1.14f);
        }
        sb.setColor(Color.WHITE);
        sb.end();
        // the item pictures: the game's own icon renderer
        grid.a();
        grid.w = false;
        net.osaris.alchemist.b.f hovered = null;
        for (int k = 0; k < count; k++) {
            int r = k / COLS, col = k % COLS;
            Catalog.Entry e = shown.get(first + k);
            grid.a(e.el, cellX(col, s) + 0.1f * s, cellY(r, s) + 0.1f * s, s, false, false, 5, -1.0f, false, k, 1);
            if (first + k == hover) hovered = e.el;
        }
        grid.a(sb, mb, net.osaris.alchemist.u.dM, hovered);
    }

    @Override
    public void b() {}

    // ------------------------------------------------------------------ input

    private void giveHovered(int idx, int amount) {
        if (idx < 0 || idx >= shown.size()) return;
        Catalog.Entry e = shown.get(idx);
        int got;
        try { got = GameBridge.give(e.el, e.id, amount); }
        catch (Throwable t) { ModApi.error(GiveMod.ID, "give " + e.name, t); got = -2; }
        if (got == -1) { message = "Give only works in your own singleplayer world."; messageColor = RED; }
        else if (got == -2) { message = "Could not give " + e.name + ". See the loader log."; messageColor = RED; }
        else if (got == 0) { message = "Your bag is full: nothing given."; messageColor = RED; }
        else if (got < amount) { message = "Gave " + got + " x " + e.name + " (bag full: " + (amount - got) + " did not fit)"; messageColor = YELLOW; }
        else { message = "Gave " + got + " x " + e.name; messageColor = GREEN; }
    }

    @Override
    public boolean touchUp(int x, int y, int pointer, int button) {
        if (panel != null && !broken && (button == 0 || button == 1)) {
            float s = scale();
            if (button == 0) {
                if (close.isInside(x, y, s)) { e(); return true; }
                if (clear.isInside(x, y, s)) { search = ""; page = 0; refilter(); return true; }
                if (prev.visible && prev.isInside(x, y, s)) { turn(-1); return true; }
                if (next.visible && next.isInside(x, y, s)) { turn(1); return true; }
                for (int i = 0; i < tabs.length; i++) if (tabs[i].isInside(x, y, s)) { tab = i; page = 0; refilter(); return true; }
                for (int i = 0; i < amounts.length; i++) if (amounts[i].isInside(x, y, s)) { amountIdx = i; return true; }
            }
            int idx = cellAt(x, y, s);
            if (idx >= 0) { giveHovered(idx, button == 0 ? amount() : 1); return true; }
        }
        return super.touchUp(x, y, pointer, button);
    }

    @Override
    public boolean mouseMoved(int x, int y) {
        if (panel == null) return false;
        float s = scale();
        close.onHover(x, y, s);
        clear.onHover(x, y, s);
        for (c t : tabs) t.onHover(x, y, s);
        for (c a : amounts) a.onHover(x, y, s);
        if (prev.visible) { prev.onHover(x, y, s); next.onHover(x, y, s); }
        return super.mouseMoved(x, y);
    }

    @Override
    public boolean scrolled(float amountX, float amountY) {
        if (amountY != 0f) turn(amountY < 0f ? 1 : -1);          // same direction as the F8 menu: wheel down = next page
        return true;
    }

    @Override
    public boolean keyTyped(char ch) {
        if (ch >= 32 && ch != 127 && ch < 0xF000 && search.length() < 32) {
            search += ch;
            page = 0;
            refilter();
        }
        return true;
    }

    @Override
    public boolean keyDown(int keycode) {
        if (keycode == 67) {                                         // backspace
            if (!search.isEmpty()) { search = search.substring(0, search.length() - 1); page = 0; refilter(); }
        } else if (keycode == 112) {                                 // delete
            search = ""; page = 0; refilter();
        } else if (keycode == 21 || keycode == 92 || keycode == 19) turn(-1);   // left, page up, up
        else if (keycode == 22 || keycode == 93 || keycode == 20) turn(1);      // right, page down, down
        else if (keycode == 3) turn(-page);                          // home
        else if (keycode == 123) turn(pageCount() - 1 - page);       // end
        return true;                                                 // nothing else reaches the game while you type
    }

    @Override
    public boolean keyUp(int keycode) {
        if (keycode == 111) { e(); return true; }                    // escape
        return true;
    }
}
