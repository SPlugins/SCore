package com.ssomar.score.hub;

import com.ssomar.score.SCore;
import com.ssomar.score.languages.messages.TM;
import com.ssomar.score.languages.messages.Text;
import com.ssomar.score.utils.backward_compatibility.SoundUtils;
import com.ssomar.score.utils.strings.StringConverter;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.ComponentBuilder;
import net.md_5.bungee.api.chat.HoverEvent;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * Welcome of the admins (score.hub) 5 seconds after they join: a short chime, a boss bar that cycles through what the Hub
 * does while it drains, and a chat card with the live state of their server and buttons.
 * <p>
 * Shown in full (once a day at most) to an admin who never opened the Hub; once opened, only when there is something to see
 * (loading errors, updates, unread news), in short. "Hide" stops it for this admin. Nothing here fires a game event: no
 * advancement toast, because a real advancement would run the PLAYER_ADVANCEMENT activators and the chat bridges.
 */
public final class HubWelcome {

    private static final long DELAY_TICKS = 100;
    private static final long MIN_INTERVAL_MS = 20L * 3_600_000L;
    private static final int BAR_SLIDE_TICKS = 60;
    private static final String OPEN_CMD = "/score hub";
    private static final String ASK_CMD = "/score hub assistant";
    private static final String HIDE_CMD = "/score hub welcome off";

    private HubWelcome() {
    }

    /** the live state of the server, read when the card is built */
    static final class Snapshot {
        int plugins, errors, unseenNews;
        final List<String> errorPlugins = new ArrayList<>();
        final List<String> updates = new ArrayList<>();

        boolean hasNews() {
            return errors > 0 || !updates.isEmpty() || unseenNews > 0;
        }
    }

    static Snapshot snapshot(Player p) {
        Snapshot s = new Snapshot();
        HubCatalog cat = HubCatalog.get();
        for (InstalledPlugin ip : InstalledPlugin.scan()) {
            s.plugins++;
            if (ip.getErrors() > 0) {
                s.errors += ip.getErrors();
                s.errorPlugins.add(ip.getKnown().getPluginName());
            }
            if (!ip.isEnabled()) continue;
            HubCatalog.Entry e = cat.pluginEntry(ip.getKnown(), ip.getPremium());
            if (e != null && e.latestVersion != null && !e.latestVersion.isEmpty() && HubCatalog.compareVersions(ip.getVersion(), e.latestVersion) < 0)
                s.updates.add(ip.getKnown().getPluginName() + " " + e.latestVersion);
        }
        s.unseenNews = HubData.countUnseenNews(p, cat);
        return s;
    }

    /** called on join for the players with score.hub */
    static void schedule(Player p) {
        SCore.schedulerHook.runEntityTask(() -> {
            if (!p.isOnline() || !p.hasPermission("score.hub")) return;
            if (HubData.isWelcomeHidden(p)) return;
            if (System.currentTimeMillis() - HubData.lastWelcome(p) < MIN_INTERVAL_MS) return;
            Snapshot s = snapshot(p);
            boolean discovery = !HubData.hasOpened(p);
            if (!discovery && !s.hasNews()) return;
            HubData.setLastWelcome(p);
            show(p, s, discovery);
        }, null, p, DELAY_TICKS);
    }

    /** /score hub welcome: shows the full welcome now (preview), whatever the memory says */
    public static void preview(Player p) {
        show(p, snapshot(p), true);
    }

    static void show(Player p, Snapshot s, boolean discovery) {
        chime(p);
        bossBar(p, s);
        card(p, s, discovery);
    }

    /* ------------------------------------------------------------------ chime */

    private static void chime(Player p) {
        Sound sound = firstSound("BLOCK_AMETHYST_BLOCK_CHIME", "BLOCK_NOTE_BLOCK_CHIME", "ENTITY_EXPERIENCE_ORB_PICKUP");
        if (sound == null) return;
        try {
            p.playSound(p.getLocation(), sound, 0.8f, 1.0f);
            SCore.schedulerHook.runEntityTask(() -> {
                if (p.isOnline()) p.playSound(p.getLocation(), sound, 0.8f, 1.5f);
            }, null, p, 4);
        } catch (Throwable ignored) {
        }
    }

    private static Sound firstSound(String... names) {
        for (String n : names) {
            try {
                Sound s = SoundUtils.getSound(n);
                if (s != null) return s;
            } catch (Throwable ignored) {
            }
        }
        return null;
    }

    /* ------------------------------------------------------------------ boss bar */

    private static void bossBar(Player p, Snapshot s) {
        final List<String> slides = new ArrayList<>();
        slides.add(TM.g(Text.HUB_WELCOME_BAR_INTRO));
        slides.add(statusLines(s).get(0));
        slides.add(TM.g(Text.HUB_WELCOME_BAR_AI));
        slides.add(TM.g(Text.HUB_WELCOME_BAR_MANAGE));
        final BossBar bar;
        try {
            bar = Bukkit.createBossBar(StringConverter.coloredString(slides.get(0)), BarColor.PURPLE, BarStyle.SEGMENTED_10);
            bar.setProgress(1.0);
            bar.addPlayer(p);
        } catch (Throwable notAvailable) {
            return; // 1.8: no boss bar API
        }
        final int total = slides.size() * BAR_SLIDE_TICKS;
        step(p, bar, slides, total, 0);
    }

    private static void step(Player p, BossBar bar, List<String> slides, int total, int elapsed) {
        SCore.schedulerHook.runEntityTask(() -> {
            int now = elapsed + 10;
            if (!p.isOnline() || now >= total) {
                bar.removeAll();
                return;
            }
            bar.setProgress(Math.max(0, 1.0 - (double) now / total));
            if (now % BAR_SLIDE_TICKS == 0) bar.setTitle(StringConverter.coloredString(slides.get(now / BAR_SLIDE_TICKS)));
            step(p, bar, slides, total, now);
        }, bar::removeAll, p, 10);
    }

    /* ------------------------------------------------------------------ chat card */

    static List<String> statusLines(Snapshot s) {
        List<String> lines = new ArrayList<>();
        if (s.errors > 0)
            lines.add(TM.g(Text.HUB_WELCOME_STATUS_ERRORS).replace("%count%", "" + s.errors).replace("%plugins%", String.join(", ", s.errorPlugins)));
        if (!s.updates.isEmpty())
            lines.add(TM.g(Text.HUB_WELCOME_STATUS_UPDATES).replace("%count%", "" + s.updates.size()).replace("%list%", String.join(", ", s.updates)));
        if (s.unseenNews > 0) lines.add(TM.g(Text.HUB_WELCOME_STATUS_NEWS).replace("%count%", "" + s.unseenNews));
        if (lines.isEmpty()) lines.add(TM.g(Text.HUB_WELCOME_STATUS_OK).replace("%count%", "" + s.plugins));
        return lines;
    }

    private static void card(Player p, Snapshot s, boolean discovery) {
        List<BaseComponent[]> lines = new ArrayList<>();
        lines.add(new BaseComponent[]{new TextComponent(" ")});
        lines.add(gradientBar(" ✦ SPlugins Hub ✦ "));
        lines.add(tagline());
        for (String st : statusLines(s)) lines.add(clickable("  " + st, OPEN_CMD, TM.g(Text.HUB_WELCOME_OPEN_HOVER)));
        if (discovery) {
            lines.add(hovered("  " + TM.g(Text.HUB_WELCOME_FEATURE_AI), TM.gA(Text.HUB_WELCOME_FEATURE_AI_HOVER), ASK_CMD));
            lines.add(hovered("  " + TM.g(Text.HUB_WELCOME_FEATURE_MANAGE), TM.gA(Text.HUB_WELCOME_FEATURE_MANAGE_HOVER), OPEN_CMD));
            lines.add(hovered("  " + TM.g(Text.HUB_WELCOME_FEATURE_DISCOVER), TM.gA(Text.HUB_WELCOME_FEATURE_DISCOVER_HOVER), OPEN_CMD));
        }
        lines.add(buttons());
        lines.add(gradientBar(""));
        try {
            for (BaseComponent[] l : lines) p.spigot().sendMessage(l);
        } catch (Throwable noSpigotChat) {
            for (BaseComponent[] l : lines) p.sendMessage(TextComponent.toLegacyText(l));
        }
    }

    private static BaseComponent[] tagline() {
        String[] parts = TM.g(Text.HUB_WELCOME_TAGLINE).split("%cmd%", 2);
        List<BaseComponent> out = new ArrayList<>();
        add(out, legacy("  " + parts[0]));
        if (parts.length > 1) {
            for (BaseComponent c : legacy("&e&n/splugins")) {
                c.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, OPEN_CMD));
                c.setHoverEvent(hover(new String[]{TM.g(Text.HUB_WELCOME_OPEN_HOVER)}));
                out.add(c);
            }
            add(out, legacy(parts[1]));
        }
        return out.toArray(new BaseComponent[0]);
    }

    private static BaseComponent[] buttons() {
        List<BaseComponent> out = new ArrayList<>();
        add(out, legacy("  "));
        add(out, button("&8[ " + TM.g(Text.HUB_WELCOME_OPEN) + " &8]", OPEN_CMD, TM.g(Text.HUB_WELCOME_OPEN_HOVER)));
        add(out, legacy("  "));
        add(out, button("&8[ " + TM.g(Text.HUB_WELCOME_ASK) + " &8]", ASK_CMD, TM.g(Text.HUB_WELCOME_ASK_HOVER)));
        add(out, legacy("  "));
        add(out, button(TM.g(Text.HUB_WELCOME_HIDE), HIDE_CMD, TM.g(Text.HUB_WELCOME_HIDE_HOVER)));
        return out.toArray(new BaseComponent[0]);
    }

    private static BaseComponent[] button(String label, String cmd, String hoverLine) {
        BaseComponent[] c = legacy(label);
        for (BaseComponent b : c) {
            b.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, cmd));
            b.setHoverEvent(hover(new String[]{hoverLine}));
        }
        return c;
    }

    private static BaseComponent[] clickable(String text, String cmd, String hoverLine) {
        return button(text, cmd, hoverLine);
    }

    private static BaseComponent[] hovered(String text, String[] hoverLines, String cmd) {
        BaseComponent[] c = legacy(text);
        for (BaseComponent b : c) {
            b.setHoverEvent(hover(hoverLines));
            b.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, cmd));
        }
        return c;
    }

    @SuppressWarnings("deprecation")
    private static HoverEvent hover(String[] lines) {
        ComponentBuilder b = new ComponentBuilder("");
        for (int i = 0; i < lines.length; i++) {
            b.append(TextComponent.fromLegacyText(StringConverter.coloredString(lines[i]) + (i < lines.length - 1 ? "\n" : "")));
        }
        return new HoverEvent(HoverEvent.Action.SHOW_TEXT, b.create());
    }

    private static BaseComponent[] legacy(String s) {
        return TextComponent.fromLegacyText(StringConverter.coloredString(s));
    }

    private static void add(List<BaseComponent> out, BaseComponent[] c) {
        for (BaseComponent b : c) out.add(b);
    }

    /** a line of ▬ in a purple to cyan gradient (1.16+), the title in the middle */
    private static BaseComponent[] gradientBar(String title) {
        final int side = title.isEmpty() ? 34 : 12;
        StringBuilder raw = new StringBuilder();
        for (int i = 0; i < side; i++) raw.append('▬');
        raw.append(title);
        for (int i = 0; i < side; i++) raw.append('▬');
        String line = raw.toString();
        List<BaseComponent> out = new ArrayList<>();
        int n = line.length();
        for (int i = 0; i < n; i++) {
            TextComponent c = new TextComponent(String.valueOf(line.charAt(i)));
            boolean inTitle = i >= side && i < side + title.length();
            c.setBold(inTitle);
            c.setColor(color((double) i / Math.max(1, n - 1), inTitle));
            out.add(c);
        }
        return out.toArray(new BaseComponent[0]);
    }

    private static net.md_5.bungee.api.ChatColor color(double t, boolean title) {
        if (!SCore.is1v16Plus()) return title ? net.md_5.bungee.api.ChatColor.LIGHT_PURPLE : net.md_5.bungee.api.ChatColor.DARK_PURPLE;
        int[] a = title ? new int[]{0xE9, 0xD5, 0xFF} : new int[]{0xA8, 0x55, 0xF7};
        int[] b = title ? new int[]{0xA5, 0xF3, 0xFC} : new int[]{0x22, 0xD3, 0xEE};
        int r = (int) Math.round(a[0] + (b[0] - a[0]) * t), g = (int) Math.round(a[1] + (b[1] - a[1]) * t), bl = (int) Math.round(a[2] + (b[2] - a[2]) * t);
        try {
            return net.md_5.bungee.api.ChatColor.of(String.format("#%02X%02X%02X", r, g, bl));
        } catch (Throwable old) {
            return net.md_5.bungee.api.ChatColor.LIGHT_PURPLE;
        }
    }
}
