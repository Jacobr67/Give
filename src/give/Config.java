package give;

import edenmod.api.ModApi;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.Properties;

/** give.properties in the mod folder. The key is a libGDX key name (F7, F6, G ...). */
final class Config {
    private Config() {}

    static int key = 137;          // F7
    static String keyName = "F7";
    static int defaultAmount;      // index into GiveUI.AMOUNTS: 0 = 1, 1 = 10, 2 = 100, 3 = one stack

    static File file() {
        File d = ModApi.modFolder(GiveMod.ID);
        return new File(d == null ? new File(".") : d, "give.properties");
    }

    static void load() {
        Properties p = new Properties();
        File f = file();
        if (f.isFile()) {
            try (InputStream in = new FileInputStream(f)) { p.load(in); }
            catch (Exception e) { ModApi.warn(GiveMod.ID, "could not read " + f + ": " + e); }
        }
        String v = p.getProperty("key", "F7").trim();
        Integer c = code(v);
        if (c == null) { ModApi.warn(GiveMod.ID, "key=" + v + " is not a key name, using F7"); c = 137; v = "F7"; }
        key = c;
        keyName = v.toUpperCase();
        String a = p.getProperty("defaultAmount", "1").trim().toLowerCase();
        defaultAmount = a.equals("10") ? 1 : a.equals("100") ? 2 : a.equals("stack") ? 3 : 0;
    }

    private static Integer code(String name) {
        if (name == null || name.isEmpty()) return null;
        try { return com.badlogic.gdx.Input$Keys.class.getField(name.toUpperCase().replace(' ', '_').replace('-', '_')).getInt(null); }
        catch (Exception e) {
            int c = com.badlogic.gdx.Input$Keys.valueOf(name);
            return c < 0 ? null : c;
        }
    }
}
