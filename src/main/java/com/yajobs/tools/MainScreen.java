package com.yajobs.tools;

import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import java.util.*;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class MainScreen extends Screen {
    private static int tab;
    private static final Identifier LOGO = Identifier.of("yajobs", "icon.png");
    private final long openedAt = System.currentTimeMillis();
    private final Config cfg = Config.INSTANCE;
    private int px, py, pw, ph, lw, rx, scroll;
    private String test = "";
    private record Label(String text, int x, int y) {}
    private final List<Label> labels = new ArrayList<>();

    public MainScreen() { super(Text.literal("Yajobs's Streamer Tools")); }

    private Ui.Button button(int x, int y, int w, Supplier<String> s, Runnable r) {
        return addDrawableChild(new Ui.Button(x, y, w, 18, s, r));
    }

    private void field(String label, int y, String value, Consumer<String> save) {
        labels.add(new Label(label, px + 10, y + 5));
        var f = new TextFieldWidget(textRenderer, px + 82, y, lw - 72, 18, Text.literal(label));
        f.setMaxLength(120);
        f.setText(value);
        f.setChangedListener(save);
        addDrawableChild(f);
    }

    private static ItemStack stack(String id) {
        return new ItemStack(Registries.ITEM.get(Identifier.of(id)));
    }

    @Override
    protected void init() {
        labels.clear();
        pw = Math.min(400, width - 12);
        ph = Math.min(232, height - 8);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        lw = pw * 55 / 100;
        rx = px + lw + 20;
        String[] tabs = {"Çekiliş", "Artırma", "Ayarlar", "Yardım"};
        int tw = (pw - 20) / 4;
        for (int i = 0; i < 4; i++) {
            int n = i;
            button(px + 10 + i * tw, py + 22, tw - 3, () -> tabs[n], () -> { tab = n; scroll = 0; clearAndInit(); })
                    .selected = () -> tab == n;
        }
        int bx = px + pw - 142;
        button(bx, py + 3, 42, () -> "Canlı", () -> client.setScreen(new LiveScreen(this)));
        button(bx + 45, py + 3, 42, () -> "Yazılar", () -> client.setScreen(new TextScreen(this)));
        button(bx + 90, py + 3, 42, () -> "Bilgi", () -> client.setScreen(new InfoScreen(this)));
        int y = py + 48, half = (lw - 2) / 2;
        if (tab == 0) {
            button(px + 10, y, lw, () -> "Item seç: " + stack(cfg.raffleItem).getName().getString(),
                    () -> client.setScreen(new ItemScreen(this, id -> cfg.raffleItem = id)));
            button(px + 10, y + 22, lw, () -> "Katılım: " + (cfg.moneyRaffle ? "Para" : "Chat (" + cfg.joinWord + ")"),
                    () -> { if (State.mode == State.Mode.NONE) cfg.moneyRaffle = !cfg.moneyRaffle; });
            field("Ücret", y + 44, cfg.minPay, s -> cfg.minPay = s);
            field("Süre (sn)", y + 66, cfg.seconds, s -> cfg.seconds = s);
            controls(y + 88, half, State.Mode.RAFFLE);
            button(px + 10, y + 110, lw, () -> "Çarkı şimdi çevir", State::spin);
            list(State.players::size, i -> State.players.get(i), i -> State.players.remove((int) i));
        } else if (tab == 1) {
            button(px + 10, y, lw, () -> "Item seç: " + stack(cfg.auctionItem).getName().getString(),
                    () -> client.setScreen(new ItemScreen(this, id -> cfg.auctionItem = id)));
            button(px + 10, y + 22, lw, () -> "Teklif: " + (cfg.moneyAuction ? "Para" : "Chat (" + cfg.bidWord + ")"),
                    () -> { if (State.mode == State.Mode.NONE) cfg.moneyAuction = !cfg.moneyAuction; });
            field("Başlangıç", y + 44, cfg.startPrice, s -> cfg.startPrice = s);
            field("Min artış", y + 66, cfg.minRaise, s -> cfg.minRaise = s);
            field("Süre (sn)", y + 88, cfg.seconds, s -> cfg.seconds = s);
            controls(y + 110, half, State.Mode.AUCTION);
            int third = (lw - 4) / 3;
            button(px + 10, y + 132, third + 20, () -> Showcase.THEMES[Math.floorMod(cfg.theme, 4)],
                    () -> cfg.theme = (cfg.theme + 1) % 4);
            button(px + 32 + third, y + 132, third - 10, () -> "Önizle",
                    () -> { Showcase.preview(); close(); });
            button(px + 24 + 2 * third, y + 132, third - 14, () -> "Kâr", () -> client.setScreen(new ProfitScreen(this)));
            list(() -> State.refunds.size(), i -> {
                var e = new ArrayList<>(State.refunds.entrySet()).get(i);
                return e.getKey() + " $" + e.getValue();
            }, i -> State.refunds.remove(new ArrayList<>(State.refunds.keySet()).get(i)));
        } else if (tab == 2) {
            int full = pw - 20;
            lw = full;
            labels.add(new Label("Özel ödeme formatı (boş = otomatik)", px + 10, y));
            var f = new TextFieldWidget(textRenderer, px + 10, y + 11, full, 18, Text.literal("format"));
            f.setMaxLength(120);
            f.setText(cfg.payFormat());
            f.setChangedListener(cfg::setPayFormat);
            addDrawableChild(f);
            labels.add(new Label("Test: sunucudaki mesajı yapıştır", px + 10, y + 35));
            var t = new TextFieldWidget(textRenderer, px + 10, y + 46, full, 18, Text.literal("test"));
            t.setMaxLength(200);
            t.setText(test);
            t.setChangedListener(s -> test = s);
            addDrawableChild(t);
            field("Katılma", y + 84, cfg.joinWord, s -> cfg.joinWord = s);
            field("Teklif", y + 106, cfg.bidWord, s -> cfg.bidWord = s);
            int h = (full - 2) / 2;
            button(px + 10, y + 128, h, () -> "Otomatik ışınlanma: " + (cfg.autoTpa ? "Açık" : "Kapalı"),
                    () -> cfg.autoTpa = !cfg.autoTpa);
            button(px + 12 + h, y + 128, h, () -> "Komut: " + (cfg.useTp ? "/tp (yetkili)" : "/tpa (normal)"),
                    () -> cfg.useTp = !cfg.useTp);
            button(px + 10, y + 150, full, () -> "Son para mesajlarını kopyala (" + YajobsMod.recent.size() + ")",
                    () -> client.keyboard.setClipboard(String.join("\n", YajobsMod.recent)));
        }
    }

    private void controls(int y, int half, State.Mode m) {
        button(px + 10, y, half, () -> State.mode != m ? "Başlat" : State.paused ? "Devam et" : "Durdur",
                () -> { if (State.mode == m) State.togglePause(); else State.start(m); });
        button(px + 12 + half, y, half, () -> "Sıfırla",
                () -> { if (m == State.Mode.RAFFLE) State.resetRaffle(); else State.resetAuction(); });
    }

    private void list(Supplier<Integer> size, java.util.function.IntFunction<String> text, Consumer<Integer> remove) {
        int rows = (ph - 82) / 14, w = px + pw - 10 - rx;
        for (int i = 0; i < rows; i++) {
            int n = i;
            addDrawableChild(new Ui.Button(rx, py + 62 + i * 14, w, 13,
                    () -> n + scroll < size.get() ? text.apply(n + scroll) : "",
                    () -> { if (n + scroll < size.get()) remove.accept(n + scroll); }));
        }
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double h, double v) {
        int size = tab == 0 ? State.players.size() : State.refunds.size();
        scroll = Math.max(0, Math.min(scroll - (int) Math.signum(v), size - 1));
        return true;
    }

    @Override
    public void renderBackground(DrawContext c, int mx, int my, float delta) {
        super.renderBackground(c, mx, my, delta);
        Ui.glass(c, px, py, pw, ph);
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        super.render(c, mx, my, delta);
        c.drawTextWithShadow(textRenderer, title, px + 10, py + 9, 0xFF9FE3FF);
        if (State.mode != State.Mode.NONE)
            c.drawTextWithShadow(textRenderer, State.secondsLeft() + " sn", px + pw - 45, py + ph - 14, 0xFFFFE066);
        for (var l : labels) c.drawTextWithShadow(textRenderer, l.text, l.x, l.y, 0xFFD8EEFF);
        if (tab == 0) {
            c.drawItem(stack(cfg.raffleItem), rx, py + 44);
            c.drawTextWithShadow(textRenderer, "Katılanlar: " + State.players.size(), rx + 20, py + 49, 0xFFFFFFFF);
        } else if (tab == 1) {
            c.drawItem(stack(cfg.auctionItem), rx, py + 44);
            c.drawTextWithShadow(textRenderer, "İade listesi", rx + 20, py + 49, 0xFFFFFFFF);
            String s = State.leader == null ? "Henüz teklif yok" : "En yüksek: " + State.leader + " $" + State.highest;
            c.drawTextWithShadow(textRenderer, s, px + 10, py + ph - 14, 0xFFFFE066);
        } else if (tab == 2) {
            var p = Parser.detect(test, cfg.payFormat());
            c.drawTextWithShadow(textRenderer, p == null ? "Eşleşme yok" : p.name() + " → $" + p.amount(),
                    px + 10, py + 115, p == null ? 0xFFFF8080 : 0xFF80FF90);
        } else {
            String[] help = {"Menü tuşu: Sağ Shift (Kontroller'den değişir)",
                    "Chat katılımı: " + cfg.joinWord, "Chat teklifi: " + cfg.bidWord + " 500k",
                    "Listede isme tıklayınca silinir.", "İadeyi yaptıktan sonra isme tıkla.",
                    "Para modundan önce Ayarlar'da mesajı test et.", "Kapatınca süre işlemeye devam eder."};
            for (int i = 0; i < help.length; i++)
                c.drawTextWithShadow(textRenderer, help[i], px + 10, py + 52 + i * 16, 0xFFFFFFFF);
        }
        drawIntro(c);
    }

    /** Logo yukarıdan yaylanarak iner, biraz durur, sonra uçup gider. */
    private void drawIntro(DrawContext c) {
        long t = System.currentTimeMillis() - openedAt;
        if (t > 2200) return;
        float in = Math.min(1f, t / 600f) - 1f;
        float drop = 1f + 2.7f * in * in * in + 1.7f * in * in;
        float out = Math.max(0f, (t - 1600) / 600f);
        float y = -100 + (height / 2f + 100) * drop - out * out * (height / 2f + 120);
        var m = c.getMatrices();
        m.pushMatrix();
        m.translate(width / 2f, y);
        c.drawTexture(RenderPipelines.GUI_TEXTURED, LOGO, -96, -96, 0, 0, 192, 192, 192, 192);
        m.popMatrix();
    }

    @Override public void removed() { cfg.save(); }
    @Override public boolean shouldPause() { return false; }
}
