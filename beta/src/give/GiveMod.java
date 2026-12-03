package give;

import com.badlogic.gdx.Gdx;
import edenmod.api.EdenMod;
import edenmod.api.ModApi;

/**
 * Give: press F7 in your own singleplayer world to open a menu of every item, block and resource in the game.
 * Click one to put it in your inventory (amount 1 / 10 / 100 / a full stack). Never gives more than fits.
 */
public final class GiveMod implements EdenMod {
    public static final String ID = "give";

    private boolean announced, failed;
    private long lastHint;

    public GiveMod() { ModApi.log(ID, "Give loaded (loader " + ModApi.loaderVersion() + ")"); }

    @Override
    public void onDescriptorsLoaded() { Config.load(); }

    @Override
    public void onFrame() {
        if (failed) return;
        try { frame(); } catch (Throwable t) { failed = true; ModApi.error(ID, "frame (Give switched off for this session)", t); }
    }

    private void frame() {
        if (Gdx.input == null || !GameBridge.inWorld()) return;
        if (!announced) {
            announced = true;
            if (ModApi.isOn(ID) && GameBridge.singleplayer()) GameBridge.say("Give: press " + Config.keyName + " to open the item menu.");
        }
        if (!Gdx.input.isKeyJustPressed(Config.key)) return;
        Object cur = GameBridge.window();
        if (cur instanceof GiveUI) { ((GiveUI) cur).e(); return; }
        if (GameBridge.typing()) return;
        if (!ModApi.isOn(ID)) { hint("Give is switched off. Press F8 and switch it on, then press " + Config.keyName + " again."); return; }
        if (!GameBridge.singleplayer()) { hint("Give only works in your own singleplayer world."); return; }
        if (cur != null) { hint("Close the open window first, then press " + Config.keyName + " for Give."); return; }
        GameBridge.open(new GiveUI());
    }

    private void hint(String msg) {
        long now = System.currentTimeMillis();
        if (now - lastHint < 1500) return;
        lastHint = now;
        GameBridge.say(msg);
    }
}
