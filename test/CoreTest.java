import dev.velo.core.*;
import java.nio.file.*;

public class CoreTest {
    static int n;
    static void check(boolean ok, String what) { n++; if (!ok) throw new AssertionError(what); }
    public static void main(String[] args) throws Exception {
        Path dir = Files.createTempDirectory("velo"), f = dir.resolve("v.properties");
        Config c = new Config(f);
        check(c.getBool("a", true), "missing file gives default");
        c.set("a", false); c.save(); c.set("b", 2); c.save();
        check(!new Config(f).getBool("a", true), "persists");
        Files.writeString(f, "\\uZZZZ garbage");
        check(!new Config(f).getBool("a", true), "corrupt file falls back to backup");
        c.set("n", "NaN");
        check(c.getFloat("n", 1, 0, 2) == 1, "NaN rejected");
        c.set("n", "99");
        check(c.getFloat("n", 1, 0, 2) == 2, "clamped");
        check(!c.importText("junk"), "bad import rejected");
        check(c.importText(c.export()), "round trip");
        Layout l = new Layout(c);
        l.put("x", l.get("x", .1f, .1f));
        l.checkpoint(); l.put("x", l.get("x", 0, 0).at(.5f, .5f));
        l.undo(); check(l.get("x", 0, 0).x() == .1f, "undo");
        l.redo(); check(l.get("x", 0, 0).x() == .5f, "redo");
        l.profile("2"); check(l.get("x", .2f, .2f).x() == .2f, "profiles isolated");
        l.profile("1"); check(l.get("x", 0, 0).x() == .5f, "profile reload");
        l.reset("x"); check(l.get("x", .3f, .3f).x() == .3f, "reset");
        check(Layout.snap(3, 10, 100, 5) == 0 && Layout.snap(87, 10, 100, 5) == 90 && Layout.snap(43, 10, 100, 5) == 45 && Layout.snap(20, 10, 100, 5) == 20, "snap");
        Registry r = new Registry();
        r.add(new Feature("b", "Beta", "two", Feature.Category.HUD, Feature.Kind.HUD));
        r.add(new Feature("a", "Alpha", "one", Feature.Category.PVP, Feature.Kind.TOGGLE));
        check(r.query(null, "").get(0).id.equals("a"), "sorted");
        check(r.query(Feature.Category.HUD, "").size() == 1 && r.query(null, "TWO").size() == 1, "filter");
        try { r.add(new Feature("a", "x", "x", Feature.Category.HUD, Feature.Kind.HUD)); check(false, "dup"); } catch (IllegalStateException e) { n++; }
        System.out.println(n + " checks passed");
    }
}
