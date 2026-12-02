package com.macos.launcher;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.widget.ImageView;
import android.widget.ScrollView;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.drawable.GradientDrawable;
import android.speech.RecognizerIntent;
import android.text.Editable;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.SoundEffectConstants;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The launcher's own on-screen keyboard. It replaces the system keyboard for every text field inside the launcher
 * and comes in two designs: iPad (full, with number row) and iPhone (compact, glass keys). Phone/tablet is detected
 * automatically and can be switched in System Settings. Includes QuickType suggestions, emoji (with search),
 * personal stickers, memoji-style faces, dictation, language switching and a floating mode.
 * The same view code also runs as the real Android system keyboard (see MacIme): in that case {@code act} is null,
 * {@code ime} is true and all text goes through an InputConnection instead of an EditText.
 */
public class MacKeyboard {
    // ---------------------------------------------------------------- languages
    static final String[] LANG_NAMES = {"English (US)", "Bahasa Indonesia", "Espa\u00f1ol", "Fran\u00e7ais", "Portugu\u00eas", "\u0420\u0443\u0441\u0441\u043a\u0438\u0439",
            "\u0627\u0644\u0639\u0631\u0628\u064a\u0629", "\u0939\u093f\u0928\u094d\u0926\u0940", "\ud55c\uad6d\uc5b4", "Ti\u1ebfng Vi\u1ec7t", "Bahasa Melayu"};
    static final String[] LANG_TAGS = {"en-US", "id-ID", "es-ES", "fr-FR", "pt-BR", "ru-RU", "ar-SA", "hi-IN", "ko-KR", "vi-VN", "ms-MY"};
    static final String[][] LAYOUT = {
        {"qwertyuiop", "asdfghjkl", "zxcvbnm"},
        {"qwertyuiop", "asdfghjkl", "zxcvbnm"},
        {"qwertyuiop", "asdfghjkl\u00f1", "zxcvbnm"},
        {"azertyuiop", "qsdfghjklm", "wxcvbn"},
        {"qwertyuiop", "asdfghjkl\u00e7", "zxcvbnm"},
        {"\u0439\u0446\u0443\u043a\u0435\u043d\u0433\u0448\u0449\u0437\u0445", "\u0444\u044b\u0432\u0430\u043f\u0440\u043e\u043b\u0434\u0436\u044d", "\u044f\u0447\u0441\u043c\u0438\u0442\u044c\u0431\u044e"},
        {"\u0636\u0635\u062b\u0642\u0641\u063a\u0639\u0647\u062e\u062d\u062c\u062f", "\u0634\u0633\u064a\u0628\u0644\u0627\u062a\u0646\u0645\u0643\u0637", "\u0626\u0621\u0624\u0631\u0644\u0627\u0649\u0629\u0648\u0632\u0638"},
        {"\u094c\u0948\u093e\u0940\u0942\u092c\u0939\u0917\u0926\u091c\u0921", "\u094b\u0947\u0902\u093f\u0941\u092a\u0930\u0915\u0924\u091a\u091f", "\u0949\u0902\u092e\u0928\u0935\u0932\u0938\u092f\u0936"},
        {"\u3142\u3148\u3137\u3131\u3145\u315b\u3155\u3151\u3150\u3154", "\u3141\u3134\u3147\u3139\u314e\u3157\u3153\u314f\u3163", "\u314b\u314c\u314a\u314d\u3160\u315c\u3161"},
        {"qwertyuiop", "asdfghjkl", "zxcvbnm"},
        {"qwertyuiop", "asdfghjkl", "zxcvbnm"},
    };
    static final String[][] ALT = {
        {"a", "\u00e0\u00e1\u00e2\u00e4\u00e6\u00e3\u00e5\u0101"}, {"e", "\u00e8\u00e9\u00ea\u00eb\u0113\u0117\u0119"}, {"i", "\u00ee\u00ef\u00ed\u012b\u012f\u00ec"},
        {"o", "\u00f4\u00f6\u00f2\u00f3\u0153\u00f8\u014d\u00f5"}, {"u", "\u00fb\u00fc\u00f9\u00fa\u016b"}, {"c", "\u00e7\u0107\u010d"}, {"n", "\u00f1\u0144"},
        {"s", "\u00df\u015b\u0161"}, {"y", "\u00ff"}, {"z", "\u017e\u017a\u017c"}, {"l", "\u0142"}, {"d", "\u0111\u00f0"},
        {"\u0103", "\u00e2"}, {".", "\u2026"}, {"-", "\u2013\u2014\u2022"}, {"$", "\u20ac\u00a3\u00a5\u20b9\u20a9"}, {"?", "\u00bf"}, {"!", "\u00a1"},
        {"'", "\u2018\u2019"}, {"\"", "\u201c\u201d\u00ab\u00bb"}, {"0", "\u00b0"}, {"/", "\\"}, {"&", "\u00a7"},
    };

    // ---------------------------------------------------------------- word lists for QuickType
    static final String EN = "the be to of and a in that have I it for not on with he as you do at this but his by from they we say her she or an will my one all would there their what so up out if about who get which go me when make can like time no just him know take people into year your good some could them see other than then now look only come its over think also back after use two how our work first well way even new want because any these give day most us is are was were been has had did said am im don't can't i'm hello hi thanks thank please yes okay ok sorry love home today tomorrow tonight morning night where why again very much more here there great really still never always little going should something nothing everything friend family happy birthday welcome message photo video music game phone computer search settings file folder open close save delete copy paste new name password wifi bluetooth weather calendar notes mail safari store keyboard";
    static final String ID = "yang dan di ke dari untuk dengan ini itu ada tidak saya kamu dia kita kami mereka akan sudah belum bisa harus mau apa siapa kapan dimana kenapa bagaimana terima kasih tolong maaf selamat pagi siang sore malam halo hai iya ya tidak nggak gak banget sekali juga lagi aja dong deh sih kok nih tuh lah kan pun atau tapi karena jadi kalau jika saat setelah sebelum sama lebih paling semua banyak sedikit baru lama besar kecil baik buruk bagus rumah orang teman keluarga hari ini besok kemarin sekarang nanti tadi udah masih sedang cuma hanya boleh perlu ingin pergi datang pulang makan minum tidur kerja belajar main lihat dengar bicara tanya jawab kirim terima buka tutup simpan hapus salin tempel pesan foto video musik permainan telepon komputer pencarian pengaturan berkas folder kata sandi cuaca kalender catatan surel toko papan ketik";
    static List<String> dict;

    static void initDict() {
        if (dict != null) return;
        dict = new ArrayList<>();
        for (String w : (EN + " " + ID).split(" ")) if (!w.isEmpty() && !dict.contains(w)) dict.add(w);
    }

    // ---------------------------------------------------------------- state
    final MainActivity act;          // null when this keyboard runs as the system keyboard
    final Context a;
    final SharedPreferences prefs;
    final boolean ime;
    MacIme svc;
    final FrameLayout host;
    final LinearLayout panel;
    EditText target;
    Io io;
    int sw, sh;
    boolean showing, floating, tablet;
    int shift, page, lang;          // page: 0 letters, 1 numbers, 2 symbols, 3 emoji
    long lastShift, lastSpace;
    int emCat = 1;
    boolean emSearch;
    final StringBuilder searchBuf = new StringBuilder();
    final android.os.Handler h = new android.os.Handler();
    TextView bubble;
    FrameLayout altPop;
    /** Free space above the keys (system keyboard only) where key bubbles and popups are drawn. */
    static final int STRIP_DP = 64;
    /** Category tab icons (supplied icon set) for emCat 0..10; 9 = memoji (SF symbol), 10 = stickers. */
    static final String[] CAT_ICON = {"kb_cat_1", "kb_cat_2", "kb_cat_3", "kb_cat_4", "kb_cat_5", "kb_cat_6", "kb_cat_7", "kb_cat_8", "kb_cat_9", "", "kb_cat_0"};

    /** Launcher keyboard: follows the focused EditText inside the launcher. */
    public MacKeyboard(final MainActivity act) {
        this(act, act, false);
        act.getWindow().getDecorView().getViewTreeObserver().addOnGlobalFocusChangeListener((o, n) -> {
            if (n instanceof EditText) {
                EditText e = (EditText) n;
                e.setShowSoftInputOnFocus(false);
                hideSystemIme(e);
                setTarget(e);
                show();
            } else if (o instanceof EditText && showing) {
                h.postDelayed(() -> { View f = act.getCurrentFocus(); if (!(f instanceof EditText)) hide(); }, 120);
            }
        });
    }

    MacKeyboard(Context ctx, MainActivity act, boolean ime) {
        this.a = ctx;
        this.act = act;
        this.ime = ime;
        prefs = ctx.getSharedPreferences("mac", 0);
        Emoji.init(ctx);
        refreshMetrics();
        tablet = detectTablet();
        lang = prefs.getInt("kb_lang", 0);
        host = new FrameLayout(a);
        host.setClipChildren(false);
        panel = new LinearLayout(a);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setClickable(true);
        if (ime) {
            host.setClipToPadding(false);
            host.setPadding(0, dp(STRIP_DP), 0, 0);
            host.addView(panel, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
            showing = true;
        } else {
            host.setVisibility(View.GONE);
            host.addView(panel, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
            act.screen.addView(host, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
        }
    }

    void refreshMetrics() {
        if (act != null) { sw = act.sw; sh = act.sh; }
        else { android.util.DisplayMetrics dm = a.getResources().getDisplayMetrics(); sw = dm.widthPixels; sh = dm.heightPixels; }
    }

    int dp(float v) { return act != null ? act.dp(v) : Math.round(v * a.getResources().getDisplayMetrics().density); }

    boolean detectTablet() {
        String t = prefs.getString("kb_type", "Auto");
        if (t.equals("iPad")) return true;
        if (t.equals("iPhone")) return false;
        return isTabletDevice(a);
    }

    public static boolean isTabletDevice(Context c) {
        return c.getResources().getConfiguration().smallestScreenWidthDp >= 600;
    }

    void hideSystemIme(View v) {
        try { ((InputMethodManager) a.getSystemService(Context.INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(v.getWindowToken(), 0); } catch (Exception e) { }
    }

    void setTarget(EditText e) {
        if (target != e) { target = e; io = new EtIo(e); shift = 0; page = 0; emSearch = false; searchBuf.setLength(0); autoCap(); }
    }

    boolean downOutside;

    /** A tap outside the keyboard (and outside the text field) closes it; called from MainActivity for every touch. */
    public void onOutsideTouch(MotionEvent e) {
        if (!showing || ime) return;
        int x = (int) e.getRawX(), y = (int) e.getRawY();
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
            Rect r = new Rect();
            boolean vis = panel.getGlobalVisibleRect(r);
            downOutside = !(vis && r.contains(x, y));
        } else if (e.getActionMasked() == MotionEvent.ACTION_UP && downOutside) {
            downOutside = false;
            View f = act.getCurrentFocus();
            if (f instanceof EditText) {
                Rect fr = new Rect();
                if (f.getGlobalVisibleRect(fr) && fr.contains(x, y)) return;   // tapping the field keeps the keyboard
            }
            hide();
        } else if (e.getActionMasked() == MotionEvent.ACTION_CANCEL) downOutside = false;
    }

    /** Called from MainActivity for taps on an already focused field so it can reopen after being hidden. */
    public void onTouch(MotionEvent e) {
        if (e.getActionMasked() != MotionEvent.ACTION_UP) return;
        View f = act.getCurrentFocus();
        if (!(f instanceof EditText) || showing) return;
        Rect r = new Rect();
        f.getGlobalVisibleRect(r);
        if (r.contains((int) e.getRawX(), (int) e.getRawY())) { setTarget((EditText) f); f.setFocusable(true); ((EditText) f).setShowSoftInputOnFocus(false); show(); }
    }

    public void show() {
        if (target == null) return;
        tablet = detectTablet();
        floating = prefs.getBoolean("kb_float", false);
        showing = true;
        host.setVisibility(View.VISIBLE);
        host.bringToFront();
        build();
        host.post(this::pan);
    }

    public void hide() {
        if (ime) { dismissAlt(); if (svc != null) svc.requestHideSelf(0); return; }
        showing = false;
        host.setVisibility(View.GONE);
        unpan();
        dismissAlt();
    }

    // ---------------------------------------------------------------- panning of the screen content
    void pan() {
        if (ime) return;
        if (!showing || target == null || floating) { unpan(); return; }
        int[] loc = new int[2];
        target.getLocationOnScreen(loc);
        float cur = act.screen.getChildAt(0).getTranslationY();
        float baseBottom = loc[1] + target.getHeight() - cur;
        float limit = sh - panel.getHeight() - dp(10);
        float ty = baseBottom > limit ? limit - baseBottom : 0;
        ty = Math.max(-sh * .6f, ty);
        for (int i = 0; i < act.screen.getChildCount(); i++) {
            View c = act.screen.getChildAt(i);
            if (c != host) c.animate().translationY(ty).setDuration(160).start();
        }
    }

    void unpan() {
        if (ime) return;
        for (int i = 0; i < act.screen.getChildCount(); i++) {
            View c = act.screen.getChildAt(i);
            if (c != host && c.getTranslationY() != 0) c.animate().translationY(0).setDuration(160).start();
        }
    }

    // ---------------------------------------------------------------- colours
    boolean dark() { return Theme.dark; }
    /** iPad design: tablet layout that is not the small floating keyboard. */
    boolean ipad() { return tablet && !floating; }
    int cBg() { return dark() ? (ipad() ? 0xF01C1C1E : 0xF21C1C1E) : (tablet ? (ipad() ? 0xE6DCE6EE : 0xF5D1D4DB) : 0xF0E4E6EC); }
    int cKey() { return dark() ? (ipad() ? 0xFF48484A : 0xFF5B5B5F) : (ipad() ? 0xEBFFFFFF : 0xFFFFFFFF); }
    int cSpecial() { return dark() ? (ipad() ? 0xFF3B3B3D : 0xFF3A3A3C) : (ipad() ? 0xB8FFFFFF : 0xFFAEB4BE); }
    int cText() { return dark() ? 0xFFFFFFFF : 0xFF000000; }
    int cPress() { return dark() ? 0xFF7A7A7F : 0xFFC7CBD3; }

    GradientDrawable keyBg(int color) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(tablet ? 9 : 8.5f));
        return g;
    }

    // ---------------------------------------------------------------- build
    int rowHeight(int rows) {
        float k = Math.max(70, Math.min(130, prefs.getInt("kb_height", 100))) / 100f;   // Settings > Keyboard > Keyboard height
        float avail = Math.min(sh * (floating ? .45f : .56f) * k, dp((floating ? 230 : 330) * k));
        int rh = (int) ((avail - dp(40)) / rows);
        float max = floating ? 34 : 50;
        if (ime) max = sh > sw ? 46 : 42;
        return Math.max(dp(24), Math.min(dp(max * k), rh));
    }

    void build() {
        panel.removeAllViews();
        dismissAlt();
        if (ime) { floating = false; refreshMetrics(); tablet = detectTablet(); }
        boolean ph = !tablet || floating;
        int pad = dp(floating ? 6 : (ipad() ? 9 : (ph ? 4 : 6)));
        panel.setPadding(pad, dp(ipad() ? 6 : 4), pad, dp(floating ? 4 : (ipad() ? 9 : 6)));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(cBg());
        boolean ip = ipad();
        float r = dp(floating ? 18 : (ip ? 26 : (tablet || ime ? 0 : 14)));
        float rb = (floating || ip) ? r : 0;
        bg.setCornerRadii(new float[]{r, r, r, r, rb, rb, rb, rb});
        panel.setBackground(bg);
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) panel.getLayoutParams();
        if (floating) {
            lp.width = dp(330);
            lp.setMargins(0, 0, 0, 0);
            lp.gravity = Gravity.BOTTOM | Gravity.LEFT;
            if (panel.getTag() == null) { panel.setTranslationX((sw - dp(330)) / 2f); panel.setTranslationY(-dp(10)); panel.setTag("f"); }
        } else {
            lp.width = (!tablet && !ime) ? Math.min(sw, dp(620)) : -1;
            lp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
            int gm = ip ? dp(6) : 0;
            lp.setMargins(gm, 0, gm, gm);
            panel.setTranslationX(0); panel.setTranslationY(0); panel.setTag(null);
        }
        panel.setLayoutParams(lp);
        panel.setElevation(dp(8));

        if (page == 3) { buildEmoji(); }
        else {
            panel.addView(buildBar(), new LinearLayout.LayoutParams(-1, dp(emSearch ? 42 : 38)));
            int rows = 4;
            int rh = rowHeight(rows);
            if (page == 0) letters(rh); else symbols(rh);
        }
        if (floating) {
            View grab = new View(a);
            GradientDrawable gd = new GradientDrawable();
            gd.setColor(dark() ? 0x66FFFFFF : 0x55000000);
            gd.setCornerRadius(dp(3));
            grab.setBackground(gd);
            FrameLayout gw = new FrameLayout(a);
            gw.addView(grab, new FrameLayout.LayoutParams(dp(70), dp(5), Gravity.CENTER));
            gw.setOnTouchListener(new View.OnTouchListener() {
                float dx, dy;
                @Override public boolean onTouch(View v, MotionEvent e) {
                    switch (e.getActionMasked()) {
                        case MotionEvent.ACTION_DOWN: dx = panel.getTranslationX() - e.getRawX(); dy = panel.getTranslationY() - e.getRawY(); return true;
                        case MotionEvent.ACTION_MOVE:
                            panel.setTranslationX(Math.max(0, Math.min(sw - panel.getWidth(), e.getRawX() + dx)));
                            panel.setTranslationY(Math.min(0, Math.max(-(sh - panel.getHeight()), e.getRawY() + dy)));
                            return true;
                    }
                    return true;
                }
            });
            panel.addView(gw, new LinearLayout.LayoutParams(-1, dp(14)));
        }
    }

    // ---------------------------------------------------------------- suggestion bar
    LinearLayout bar;

    View buildBar() {
        bar = new LinearLayout(a);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        if (emSearch) {
            LinearLayout wrap = new LinearLayout(a);
            wrap.setGravity(Gravity.CENTER_VERTICAL);
            TextView q = Ui.tv(a, searchBuf.length() == 0 ? L.t("Search") : searchBuf.toString(), 14, searchBuf.length() == 0 ? 0xFF8E8E93 : cText(), false);
            q.setPadding(dp(10), 0, dp(10), 0);
            q.setGravity(Gravity.CENTER_VERTICAL);
            q.setBackground(keyBg(cKey()));
            wrap.addView(q, new LinearLayout.LayoutParams(dp(130), -1));
            HorizontalScrollView hs = new HorizontalScrollView(a);
            hs.setHorizontalScrollBarEnabled(false);
            LinearLayout res = new LinearLayout(a);
            res.setGravity(Gravity.CENTER_VERTICAL);
            if (searchBuf.length() > 0) for (final String e : searchEmoji(searchBuf.toString())) res.addView(emojiCell(e, 24, () -> { insert(e); recent(e); }));
            hs.addView(res);
            wrap.addView(hs, new LinearLayout.LayoutParams(0, -1, 1f));
            FrameLayout x = iconBox(sfImg("xmark_circle_fill", 0xFF8E8E93), 17);
            x.setOnClickListener(v -> { emSearch = false; searchBuf.setLength(0); page = 3; build(); });
            wrap.addView(x, new LinearLayout.LayoutParams(dp(36), -1));
            bar.addView(wrap, new LinearLayout.LayoutParams(-1, -1));
            return bar;
        }
        if (tablet && !floating) {
            bar.addView(barIcon("arrow_uturn_backward", () -> io.menu(android.R.id.undo)), new LinearLayout.LayoutParams(dp(40), -1));
            bar.addView(barIcon("arrow_uturn_forward", () -> io.menu(android.R.id.redo)), new LinearLayout.LayoutParams(dp(40), -1));
            bar.addView(barIcon("doc_on_clipboard", () -> io.menu(android.R.id.paste)), new LinearLayout.LayoutParams(dp(40), -1));
        }
        List<String> sg = prefs.getBoolean("kb_predict", true) && !isPasswordField() ? suggestions() : new ArrayList<String>();
        for (int i = 0; i < 3; i++) {
            final String w = i < sg.size() ? sg.get(i) : "";
            TextView t = Ui.tv(a, w, 14.5f, cText(), false);
            t.setGravity(Gravity.CENTER);
            t.setSingleLine(true);
            if (!w.isEmpty()) t.setOnClickListener(v -> pickSuggestion(w));
            bar.addView(t, new LinearLayout.LayoutParams(0, -1, 1f));
            if (i < 2) {
                View d = new View(a);
                d.setBackgroundColor(dark() ? 0x33FFFFFF : 0x22000000);
                LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(1, dp(20));
                bar.addView(d, dl);
            }
        }
        return bar;
    }

    TextView barBtn(String s, final Runnable r) {
        TextView t = Ui.tv(a, s, 17, cText(), false);
        t.setGravity(Gravity.CENTER);
        if (r != null) t.setOnClickListener(v -> { r.run(); tick(v); });
        return t;
    }

    boolean isPasswordField() { return io != null && io.password(); }

    // ---------------------------------------------------------------- icons (supplied icon set + SF symbols, never emoji)
    int resId(String n) { return a.getResources().getIdentifier(n, "drawable", a.getPackageName()); }

    /** Image from the supplied keyboard icon set; tint 0 keeps the original colours. */
    ImageView res(String name, int tint) {
        ImageView iv = new ImageView(a);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.setImageResource(resId(name));
        if (tint != 0) iv.setColorFilter(tint, PorterDuff.Mode.SRC_IN);
        return iv;
    }

    ImageView sfImg(String name, int tint) {
        ImageView iv = new ImageView(a);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        Drawable d = Sf.get(a, name, tint);
        if (d != null) iv.setImageDrawable(d);
        return iv;
    }

    FrameLayout iconBox(View ic, float sizeDp) {
        FrameLayout f = new FrameLayout(a);
        f.addView(ic, new FrameLayout.LayoutParams(dp(sizeDp), dp(sizeDp), Gravity.CENTER));
        return f;
    }

    FrameLayout iconKey(View ic, int bgc, float wDp, float hDp) { return iconKey(ic, bgc, wDp, hDp, Gravity.CENTER); }

    FrameLayout iconKey(View ic, int bgc, float wDp, float hDp, int grav) {
        FrameLayout f = new FrameLayout(a);
        f.setBackground(keyBg(bgc));
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(dp(wDp), dp(hDp), grav);
        if (grav != Gravity.CENTER) { lp.leftMargin = dp(9); lp.rightMargin = dp(9); lp.bottomMargin = dp(8); }
        f.addView(ic, lp);
        return f;
    }

    /** Text key whose label sits in a bottom corner (iPad style). */
    void corner(TextView t, int grav) {
        if (grav == Gravity.CENTER) return;
        t.setGravity(grav);
        t.setPadding(dp(10), 0, dp(10), dp(8));
    }

    FrameLayout barIcon(String sf, final Runnable r) {
        FrameLayout f = iconBox(sfImg(sf, cText()), 20);
        f.setOnClickListener(v -> { r.run(); tick(v); });
        return f;
    }

    // ---------------------------------------------------------------- key rows
    LinearLayout row(int rh) {
        LinearLayout r = new LinearLayout(a);
        r.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, rh);
        lp.topMargin = dp(tablet && !floating ? 5 : 6);
        panel.addView(r, lp);
        return r;
    }

    void add(LinearLayout r, View v, float w) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -1, w);
        int m = dp(tablet && !floating ? 3 : 2.5f);
        lp.setMargins(m, 0, m, 0);
        r.addView(v, lp);
    }

    void spacer(LinearLayout r, float w) { r.addView(new View(a), new LinearLayout.LayoutParams(0, 1, w)); }

    String cased(String c) { return shift > 0 ? c.toUpperCase(LANG_LOCALE()) : c; }

    Locale LANG_LOCALE() { return Locale.forLanguageTag(LANG_TAGS[lang]); }

    static final String H1 = "1234567890", H2 = "@#$&*()'\"", H3 = "%-+=/;:";

    String hintAt(String set, int i) { return i < set.length() ? String.valueOf(set.charAt(i)) : null; }

    void letters(int rh) {
        String[] lay = LAYOUT[lang];
        boolean big = ipad();
        boolean hints = big && !(lang >= 5 && lang <= 8);
        float tot = Math.max(11.5f, lay[0].length() + 1.5f);
        LinearLayout r1 = row(rh);
        for (int i = 0; i < lay[0].length(); i++) add(r1, charKey(cased(String.valueOf(lay[0].charAt(i))), true, hints ? hintAt(H1, i) : null, false), 1f);
        if (big) add(r1, delKey(), tot - lay[0].length());
        LinearLayout r2 = row(rh);
        spacer(r2, .5f);
        for (int i = 0; i < lay[1].length(); i++) add(r2, charKey(cased(String.valueOf(lay[1].charAt(i))), true, hints ? hintAt(H2, i) : null, false), 1f);
        if (big) add(r2, returnKey(), Math.max(1.5f, tot - .5f - lay[1].length())); else spacer(r2, .5f);
        LinearLayout r3 = row(rh);
        float sw3 = big ? Math.max(1.2f, (tot - lay[2].length() - 2f) / 2f) : 1.4f;
        add(r3, shiftKey(big ? Gravity.BOTTOM | Gravity.LEFT : Gravity.CENTER), sw3);
        for (int i = 0; i < lay[2].length(); i++) add(r3, charKey(cased(String.valueOf(lay[2].charAt(i))), true, hints ? hintAt(H3, i) : null, false), 1f);
        if (big) {
            add(r3, charKey(",", false, "!", true), 1f);
            add(r3, charKey(".", false, "?", true), 1f);
            add(r3, shiftKey(Gravity.BOTTOM | Gravity.RIGHT), sw3);
        } else add(r3, delKey(), 1.4f);
        bottomRow(rh, false);
    }

    void symbols(int rh) {
        String[][] s = page == 1
                ? new String[][]{{"1234567890"}, {"-/:;()$&@\""}, {".,?!'"}}
                : new String[][]{{"[]{}#%^*+="}, {"_\\|~<>\u20ac\u00a3\u00a5\u2022"}, {".,?!'"}};
        LinearLayout r1 = row(rh);
        for (int i = 0; i < s[0][0].length(); i++) add(r1, charKey(String.valueOf(s[0][0].charAt(i)), true), 1f);
        LinearLayout r2 = row(rh);
        for (int i = 0; i < s[1][0].length(); i++) add(r2, charKey(String.valueOf(s[1][0].charAt(i)), true), 1f);
        LinearLayout r3 = row(rh);
        add(r3, special(page == 1 ? "#+=" : "123", () -> { page = page == 1 ? 2 : 1; build(); }), 1.5f);
        spacer(r3, .2f);
        for (int i = 0; i < s[2][0].length(); i++) add(r3, charKey(String.valueOf(s[2][0].charAt(i)), true), 1.1f);
        spacer(r3, .2f);
        add(r3, delKey(), 1.5f);
        bottomRow(rh, true);
    }

    void bottomRow(int rh, boolean sym) {
        LinearLayout r = row(rh);
        if (ipad()) {
            final String lab = sym ? "ABC" : ".?123";
            Runnable go = () -> { page = sym ? 0 : 1; build(); };
            add(r, emojiKey(), 1.0f);
            add(r, special(lab, go, Gravity.BOTTOM | Gravity.LEFT), 1.0f);
            add(r, micKey(), 1.0f);
            add(r, spaceKey(), 6.0f);
            add(r, special(lab, go, Gravity.BOTTOM | Gravity.RIGHT), 1.5f);
            add(r, hideKey(), 1.5f);
        } else {
            add(r, special(sym ? "ABC" : "123", () -> { page = sym ? 0 : 1; build(); }), 1.4f);
            add(r, globeKey(), 1.1f);
            add(r, spaceKey(), 4.6f);
            add(r, micKey(), 1.1f);
            add(r, returnKey(), 1.7f);
        }
    }

    /** Label of the return key; the system keyboard follows the app's IME action (Go, Search, Send ...). */
    int imeOptions() {
        if (ime) return svc != null && svc.info != null ? svc.info.imeOptions : 0;
        return target != null ? target.getImeOptions() : 0;
    }

    String enterLabel() {
        int o = imeOptions();
        if (!ime && target != null && ((target.getInputType() & android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0)) return "return";
        if ((o & EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0) return "return";
        switch (o & EditorInfo.IME_MASK_ACTION) {
            case EditorInfo.IME_ACTION_GO: return "Go";
            case EditorInfo.IME_ACTION_SEARCH: return "Search";
            case EditorInfo.IME_ACTION_SEND: return "Send";
            case EditorInfo.IME_ACTION_NEXT: return "Next";
            case EditorInfo.IME_ACTION_DONE: return "Done";
            default: return "return";
        }
    }

    // ---------------------------------------------------------------- key factories
    void tick(View v) {
        if (prefs.getBoolean("kb_haptic", true)) v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
        if (prefs.getBoolean("kb_sound", true)) v.playSoundEffect(SoundEffectConstants.CLICK);
    }

    TextView base(String label, int bgc, float size) {
        TextView t = new TextView(a);
        t.setText(label);
        t.setTextColor(cText());
        t.setTextSize(size);
        t.setGravity(Gravity.CENTER);
        t.setTypeface(Emoji.font(false));
        t.setIncludeFontPadding(false);
        t.setBackground(keyBg(bgc));
        return t;
    }

    /** Press feedback + action for a special (grey) key. */
    void wire(final View t, final int bgc, final Runnable r) {
        t.setOnTouchListener((v, e) -> {
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) { t.setBackground(keyBg(cPress())); tick(v); }
            else if (e.getActionMasked() == MotionEvent.ACTION_UP) { t.setBackground(keyBg(bgc)); r.run(); }
            else if (e.getActionMasked() == MotionEvent.ACTION_CANCEL) t.setBackground(keyBg(bgc));
            return true;
        });
    }

    TextView special(final String label, final Runnable r) { return special(label, r, Gravity.CENTER); }

    TextView special(final String label, final Runnable r, int grav) {
        final TextView t = base(label, cSpecial(), label.length() > 3 ? 12.5f : 15f);
        corner(t, grav);
        wire(t, cSpecial(), r);
        return t;
    }

    /** Return key: blue with the app's action (Search, Go, Send ...) when there is one, like the iPad. */
    View returnKey() {
        String lab = enterLabel();
        boolean action = !lab.equals("return");
        int bg = action ? 0xFF3478F6 : cSpecial();
        int grav = ipad() ? (Gravity.BOTTOM | Gravity.RIGHT) : Gravity.CENTER;
        View v;
        if (lab.equals("Search")) v = iconKey(sfImg("magnifyingglass", 0xFFFFFFFF), bg, 21, 21, grav);
        else {
            TextView t = base(lab, bg, lab.length() > 3 ? 12.5f : 15f);
            if (action) t.setTextColor(0xFFFFFFFF);
            corner(t, grav);
            v = t;
        }
        wire(v, bg, this::enter);
        return v;
    }

    View emojiKey() {
        final FrameLayout f = iconKey(res(dark() ? "kb_emoji_w" : "kb_emoji_b", 0), cSpecial(), 22, 22, ipad() ? Gravity.BOTTOM | Gravity.LEFT : Gravity.CENTER);
        final boolean[] lp = {false};
        f.setOnTouchListener((v, e) -> {      // tap = emoji, hold = language / keyboard menu
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) { lp[0] = false; f.setBackground(keyBg(cPress())); tick(v); h.postDelayed(() -> { lp[0] = true; kbMenu(f, false); }, 380); }
            if (e.getActionMasked() == MotionEvent.ACTION_UP) { h.removeCallbacksAndMessages(null); f.setBackground(keyBg(cSpecial())); if (!lp[0]) { page = 3; build(); } }
            if (e.getActionMasked() == MotionEvent.ACTION_CANCEL) { h.removeCallbacksAndMessages(null); f.setBackground(keyBg(cSpecial())); }
            return true;
        });
        return f;
    }

    View micKey() {
        FrameLayout f = iconKey(res("kb_mic", cText()), cSpecial(), 14, 22);
        wire(f, cSpecial(), this::dictate);
        return f;
    }

    View shiftKey(int grav) {
        final FrameLayout t = iconKey(sfImg(shift == 2 ? "capslock_fill" : shift == 1 ? "shift_fill" : "shift", cText()), shift > 0 ? cKey() : cSpecial(), 21, 21, grav);
        t.setOnTouchListener((v, e) -> {
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) tick(v);
            if (e.getActionMasked() == MotionEvent.ACTION_UP) {
                long now = System.currentTimeMillis();
                if (shift == 2) shift = 0;
                else if (now - lastShift < 320) shift = 2;
                else shift = shift == 0 ? 1 : 0;
                lastShift = now;
                build();
            }
            return true;
        });
        return t;
    }

    View capsKey() {
        final TextView t = base("caps lock", shift == 2 ? cKey() : cSpecial(), 12.5f);
        t.setGravity(Gravity.BOTTOM | Gravity.LEFT);
        t.setPadding(dp(8), 0, 0, dp(6));
        t.setOnTouchListener((v, e) -> {
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) tick(v);
            if (e.getActionMasked() == MotionEvent.ACTION_UP) { shift = shift == 2 ? 0 : 2; build(); }
            return true;
        });
        return t;
    }

    View delKey() {
        final FrameLayout t = iconKey(sfImg("delete_left", cText()), cSpecial(), 23, 23, ipad() ? Gravity.BOTTOM | Gravity.RIGHT : Gravity.CENTER);
        final Runnable rep = new Runnable() { @Override public void run() { backspace(); tick(t); h.postDelayed(this, 55); } };
        t.setOnTouchListener((v, e) -> {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN: t.setBackground(keyBg(cPress())); backspace(); tick(v); h.postDelayed(rep, 420); break;
                case MotionEvent.ACTION_UP: case MotionEvent.ACTION_CANCEL: h.removeCallbacks(rep); t.setBackground(keyBg(cSpecial())); refreshBar(); break;
            }
            return true;
        });
        return t;
    }

    View spaceKey() {
        final TextView t = base(tablet && !floating ? "" : LANG_NAMES[lang].split(" ")[0], cKey(), 13);
        t.setTextColor(0xFF8E8E93);
        t.setOnTouchListener((v, e) -> {
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) { t.setBackground(keyBg(cPress())); tick(v); }
            if (e.getActionMasked() == MotionEvent.ACTION_UP) {
                t.setBackground(keyBg(cKey()));
                long now = System.currentTimeMillis();
                CharSequence before = textBefore(2);
                if (now - lastSpace < 450 && before.length() == 2 && before.charAt(1) == ' ' && Character.isLetterOrDigit(before.charAt(0)) && !emSearch) {
                    replaceBefore(1, ". ");
                } else commit(" ");
                lastSpace = now;
            }
            if (e.getActionMasked() == MotionEvent.ACTION_CANCEL) t.setBackground(keyBg(cKey()));
            return true;
        });
        return t;
    }

    View hideKey() {
        final FrameLayout t = iconKey(sfImg("keyboard_chevron_compact_down", cText()), cSpecial(), 24, 24, ipad() ? Gravity.BOTTOM | Gravity.RIGHT : Gravity.CENTER);
        final boolean[] lp = {false};
        t.setOnTouchListener((v, e) -> {
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) { lp[0] = false; tick(v); h.postDelayed(() -> { lp[0] = true; kbMenu(t, true); }, 420); }
            if (e.getActionMasked() == MotionEvent.ACTION_UP) { h.removeCallbacksAndMessages(null); if (!lp[0]) hide(); }
            if (e.getActionMasked() == MotionEvent.ACTION_CANCEL) h.removeCallbacksAndMessages(null);
            return true;
        });
        return t;
    }

    View globeKey() {
        final FrameLayout t = iconKey(res("kb_globe", cText()), cSpecial(), 21, 21);
        final boolean[] lp = {false};
        t.setOnTouchListener((v, e) -> {
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) { lp[0] = false; tick(v); h.postDelayed(() -> { lp[0] = true; kbMenu(t, false); }, 380); }
            if (e.getActionMasked() == MotionEvent.ACTION_UP) {
                h.removeCallbacksAndMessages(null);
                if (!lp[0]) { lang = (lang + 1) % LANG_NAMES.length; prefs.edit().putInt("kb_lang", lang).apply(); build(); }
            }
            if (e.getActionMasked() == MotionEvent.ACTION_CANCEL) h.removeCallbacksAndMessages(null);
            return true;
        });
        return t;
    }

    /** Key that types a character. Long press shows accents; sliding picks one. */
    /** Key with a small character above the letter (iPad). Flick down to type it; stacked keys (! over ,) type it with shift. */
    final class HintText extends TextView {
        final String hint;
        final boolean stack;
        final Paint hp = new Paint(Paint.ANTI_ALIAS_FLAG);
        HintText(Context c, String hint, boolean stack) {
            super(c);
            this.hint = hint;
            this.stack = stack;
            hp.setTextAlign(Paint.Align.CENTER);
            hp.setTypeface(Emoji.font(false));
            hp.setColor(stack ? cText() : 0xFF8E8E93);
            hp.setTextSize(android.util.TypedValue.applyDimension(android.util.TypedValue.COMPLEX_UNIT_SP, stack ? 21 : 10.5f, c.getResources().getDisplayMetrics()));
        }
        @Override protected void onDraw(Canvas c) {
            super.onDraw(c);
            c.drawText(hint, getWidth() / 2f, stack ? getHeight() * .42f : dp(16), hp);
        }
    }

    View charKey(final String ch, final boolean bubbleOn) { return charKey(ch, bubbleOn, null, false); }

    View charKey(final String ch, final boolean bubbleOn, final String hint, final boolean stack) {
        final TextView t;
        if (hint != null) {
            HintText ht = new HintText(a, hint, stack);
            ht.setText(ch);
            ht.setTextColor(cText());
            ht.setTextSize(ipad() ? 21 : 20);
            ht.setTypeface(Emoji.font(false));
            ht.setIncludeFontPadding(false);
            ht.setGravity(stack ? Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL : Gravity.CENTER);
            ht.setPadding(0, stack ? 0 : dp(11), 0, stack ? dp(9) : 0);
            ht.setBackground(keyBg(cKey()));
            t = ht;
        } else t = base(ch, cKey(), ipad() ? 21 : 20);
        final float[] y0 = {0};
        final boolean[] fl = {false};
        final String alts = altFor(ch);
        final boolean[] pop = {false};
        final LinearLayout[] alt = {null};
        final int[] sel = {-1};
        t.setOnTouchListener((v, e) -> {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    t.setBackground(keyBg(cPress()));
                    tick(v);
                    pop[0] = false; sel[0] = -1; fl[0] = false; y0[0] = e.getRawY();
                    if (bubbleOn && (!tablet || floating)) showBubble(t, ch);
                    if (!alts.isEmpty()) h.postDelayed(() -> { pop[0] = true; hideBubble(); alt[0] = showAlts(t, ch, alts); }, 380);
                    return true;
                case MotionEvent.ACTION_MOVE:
                    if (pop[0] && alt[0] != null) sel[0] = highlight(alt[0], e.getRawX());
                    else if (hint != null && !fl[0] && e.getRawY() - y0[0] > dp(16)) { fl[0] = true; h.removeCallbacksAndMessages(null); }
                    return true;
                case MotionEvent.ACTION_UP:
                    h.removeCallbacksAndMessages(null);
                    t.setBackground(keyBg(cKey()));
                    hideBubble();
                    if (fl[0]) { typeChar(hint); fl[0] = false; }
                    else if (stack && shift > 0) typeChar(hint);
                    else if (pop[0] && alt[0] != null) {
                        String chosen = sel[0] >= 0 ? ((TextView) alt[0].getChildAt(sel[0])).getText().toString() : ch;
                        dismissAlt();
                        typeChar(chosen);
                    } else typeChar(ch);
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    h.removeCallbacksAndMessages(null);
                    t.setBackground(keyBg(cKey()));
                    hideBubble(); dismissAlt();
                    return true;
            }
            return true;
        });
        return t;
    }

    String altFor(String ch) {
        String lower = ch.toLowerCase();
        for (String[] p : ALT) if (p[0].equals(lower)) return shift > 0 && Character.isLetter(ch.charAt(0)) ? p[1].toUpperCase() : p[1];
        return "";
    }

    void showBubble(View key, String ch) {
        hideBubble();
        bubble = Ui.tv(a, ch, 28, cText(), false);
        bubble.setGravity(Gravity.CENTER);
        bubble.setBackground(keyBg(dark() ? 0xFF6A6A6E : 0xFFFFFFFF));
        bubble.setElevation(dp(6));
        int[] kl = new int[2], hl = new int[2];
        key.getLocationOnScreen(kl);
        host.getLocationOnScreen(hl);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(key.getWidth() + dp(14), key.getHeight() + dp(18), Gravity.TOP | Gravity.LEFT);
        lp.leftMargin = kl[0] - hl[0] - dp(7);
        lp.topMargin = kl[1] - hl[1] - key.getHeight() - dp(14);
        host.addView(bubble, lp);
    }

    void hideBubble() { if (bubble != null) { host.removeView(bubble); bubble = null; } }

    LinearLayout showAlts(View key, String ch, String alts) {
        dismissAlt();
        final LinearLayout box = new LinearLayout(a);
        box.setPadding(dp(4), dp(4), dp(4), dp(4));
        box.setBackground(keyBg(dark() ? 0xFF4A4A4E : 0xFFFFFFFF));
        box.setElevation(dp(8));
        List<String> all = new ArrayList<>();
        all.add(ch);
        for (int i = 0; i < alts.length(); i++) all.add(String.valueOf(alts.charAt(i)));
        for (String s : all) {
            TextView t = Ui.tv(a, s, 22, cText(), false);
            t.setGravity(Gravity.CENTER);
            box.addView(t, new LinearLayout.LayoutParams(dp(34), dp(44)));
        }
        int[] kl = new int[2], hl = new int[2];
        key.getLocationOnScreen(kl);
        host.getLocationOnScreen(hl);
        int bw = dp(34) * all.size() + dp(8);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.LEFT);
        int left = kl[0] - hl[0] + key.getWidth() / 2 - bw / 2;
        lp.leftMargin = Math.max(dp(4), Math.min(sw - bw - dp(4), left));
        lp.topMargin = kl[1] - hl[1] - dp(52);
        host.addView(box, lp);
        altPop = new FrameLayout(a);       // marker so dismissAlt knows what to remove
        altBox = box;
        highlight(box, kl[0] + key.getWidth() / 2f);
        return box;
    }

    LinearLayout altBox;

    int highlight(LinearLayout box, float rawX) {
        int[] bl = new int[2];
        box.getLocationOnScreen(bl);
        int idx = -1;
        for (int i = 0; i < box.getChildCount(); i++) {
            View c = box.getChildAt(i);
            c.setBackground(null);
            ((TextView) c).setTextColor(cText());
            int[] cl = new int[2];
            c.getLocationOnScreen(cl);
            if (rawX >= cl[0] && rawX < cl[0] + c.getWidth()) idx = i;
        }
        if (idx >= 0) {
            box.getChildAt(idx).setBackground(keyBg(Theme.accent));
            ((TextView) box.getChildAt(idx)).setTextColor(Color.WHITE);
        }
        return idx;
    }

    void dismissAlt() {
        if (skinBox != null) { host.removeView(skinBox); skinBox = null; }
        if (altBox != null) { host.removeView(altBox); altBox = null; }
        altPop = null;
    }

    /** Long-press menu on globe / hide key, styled like a macOS context menu. */
    void kbMenu(View anchor, boolean hideKeyMenu) {
        final LinearLayout m = new LinearLayout(a);
        m.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable g = new GradientDrawable();
        g.setColor(dark() ? 0xF23A3A3C : 0xF5F6F6F8);
        g.setCornerRadius(dp(14));
        g.setStroke(1, dark() ? 0x33FFFFFF : 0x22000000);
        m.setBackground(g);
        m.setElevation(dp(10));
        m.setPadding(dp(4), dp(4), dp(4), dp(4));
        final Runnable[] close = new Runnable[1];
        List<String> labels = new ArrayList<>();
        List<Runnable> acts = new ArrayList<>();
        final java.util.Set<Integer> checked = new java.util.HashSet<>();
        if (hideKeyMenu) {
            labels.add(floating ? "Dock" : "Floating");
            acts.add(() -> { prefs.edit().putBoolean("kb_float", !floating).apply(); floating = !floating; panel.setTag(null); build(); host.post(this::pan); });
            labels.add("Hide Keyboard");
            acts.add(this::hide);
        } else {
            labels.add("Keyboard Settings\u2026");
            acts.add(() -> { if (ime) { if (svc != null) svc.openSettings(); } else { hide(); act.openBuiltin("System Settings"); } });
            labels.add("Emoji");
            acts.add(() -> { page = 3; build(); });
            for (int i = 0; i < LANG_NAMES.length; i++) {
                final int k = i;
                labels.add(LANG_NAMES[i]); if (k == lang) checked.add(labels.size() - 1);
                acts.add(() -> { lang = k; prefs.edit().putInt("kb_lang", lang).apply(); page = 0; build(); });
            }
        }
        for (int i = 0; i < labels.size(); i++) {
            final Runnable action = acts.get(i);
            TextView t = Ui.tv(a, labels.get(i), 13.5f, cText(), false);
            t.setGravity(Gravity.CENTER_VERTICAL);
            t.setPadding(dp(14), 0, dp(14), 0);
            if (checked.contains(i)) {
                Drawable ck = Sf.sized(a, "checkmark", cText(), dp(12));
                if (ck != null) { t.setCompoundDrawables(ck, null, null, null); t.setCompoundDrawablePadding(dp(6)); }
            } else if (!hideKeyMenu && i >= 2) t.setPadding(dp(14 + 18), 0, dp(14), 0);
            t.setOnClickListener(v -> { close[0].run(); action.run(); });
            m.addView(t, new LinearLayout.LayoutParams(dp(190), dp(34)));
        }
        if (ime) {      // keyboard window has no room above the keys: show the menu as a scrollable overlay inside it
            final ScrollView sv = new ScrollView(a);
            sv.addView(m);
            close[0] = () -> host.removeView(sv);
            int mh2 = Math.min(dp(34) * labels.size() + dp(8), Math.max(dp(120), panel.getHeight() - dp(8)));
            FrameLayout.LayoutParams lp2 = new FrameLayout.LayoutParams(dp(200), mh2, Gravity.BOTTOM | Gravity.LEFT);
            int[] k2 = new int[2], h2 = new int[2];
            anchor.getLocationOnScreen(k2);
            host.getLocationOnScreen(h2);
            lp2.leftMargin = Math.max(dp(4), Math.min(sw - dp(204), k2[0] - h2[0]));
            lp2.bottomMargin = dp(4);
            host.addView(sv, lp2);
            sv.setAlpha(0f);
            sv.animate().alpha(1f).setDuration(120).start();
            sv.postDelayed(() -> close[0].run(), 8000);
            return;
        }
        close[0] = () -> host.removeView(m);
        int[] kl = new int[2], hl = new int[2];
        anchor.getLocationOnScreen(kl);
        host.getLocationOnScreen(hl);
        int mh = dp(34) * labels.size() + dp(8);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.LEFT);
        lp.leftMargin = Math.max(dp(4), Math.min(sw - dp(200), kl[0] - hl[0]));
        lp.topMargin = Math.max(dp(4), kl[1] - hl[1] - mh - dp(6));
        host.addView(m, lp);
        m.setAlpha(0f);
        m.animate().alpha(1f).setDuration(120).start();
        m.setOnTouchListener((v, e) -> true);
        m.postDelayed(() -> close[0].run(), 5000);
    }

    // ---------------------------------------------------------------- text editing
    /** Where typed text goes: an EditText inside the launcher, or the InputConnection of the app using the system keyboard. */
    interface Io {
        CharSequence before(int n);
        void insert(String s);
        void replaceBefore(int n, String s);
        void backspace();
        void enter();
        boolean password();
        void menu(int id);          // android.R.id.undo / redo / paste
        int capsMode();             // 1 = capitalise now, 0 = not, -1 = let the keyboard decide
    }

    final class EtIo implements Io {
        final EditText t;
        EtIo(EditText t) { this.t = t; }
        @Override public CharSequence before(int n) {
            int s = Math.max(0, Math.min(t.getSelectionStart(), t.getSelectionEnd()));
            return t.getText().subSequence(Math.max(0, s - n), s);
        }
        @Override public void insert(String s) {
            Editable ed = t.getText();
            int st = Math.max(0, t.getSelectionStart()), en = Math.max(0, t.getSelectionEnd());
            ed.replace(Math.min(st, en), Math.max(st, en), s);
        }
        @Override public void replaceBefore(int n, String s) {
            int st = Math.max(0, t.getSelectionStart());
            t.getText().replace(Math.max(0, st - n), st, s);
        }
        @Override public void backspace() {
            int st = t.getSelectionStart(), en = t.getSelectionEnd();
            Editable ed = t.getText();
            if (st != en) ed.delete(Math.min(st, en), Math.max(st, en));
            else if (st > 0) {
                int n = (st >= 2 && Character.isLowSurrogate(ed.charAt(st - 1)) && Character.isHighSurrogate(ed.charAt(st - 2))) ? 2 : 1;
                ed.delete(st - n, st);
            }
        }
        @Override public void enter() {
            int ac = t.getImeOptions() & EditorInfo.IME_MASK_ACTION;
            boolean multi = (t.getInputType() & android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0 || t.getMaxLines() > 1 && !t.isSingleLine();
            if (ac != EditorInfo.IME_ACTION_NONE && ac != EditorInfo.IME_ACTION_UNSPECIFIED && !multi) {
                t.onEditorAction(ac);
            } else if (multi) { insert("\n"); autoCap(); }
            else {
                t.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER));
                t.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER));
                t.onEditorAction(EditorInfo.IME_ACTION_DONE);
            }
        }
        @Override public boolean password() {
            int it = t.getInputType() & android.text.InputType.TYPE_MASK_VARIATION;
            return it == android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD || it == android.text.InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                    || it == android.text.InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD;
        }
        @Override public void menu(int id) { t.onTextContextMenuItem(id); }
        @Override public int capsMode() { return -1; }
    }

    CharSequence textBefore(int n) { return io == null ? "" : io.before(n); }

    void insert(String s) {
        if (io == null) return;
        io.insert(s);
        refreshBar();
    }

    void replaceBefore(int n, String s) {
        if (io == null) return;
        io.replaceBefore(n, s);
        autoCap();
        refreshBar();
    }

    void typeChar(String ch) {
        if (emSearch) { searchBuf.append(ch.toLowerCase()); if (shift == 1) shift = 0; build(); return; }
        commit(ch);
        if (shift == 1) { shift = 0; build(); }
    }

    void commit(String s) {
        if (emSearch) { searchBuf.append(s); build(); return; }
        // learn a finished word
        if (s.equals(" ") || ".,!?;:".contains(s)) learn(currentWord());
        insert(s);
        if (s.equals(" ") || s.equals(".") || s.equals("!") || s.equals("?")) autoCap();
    }

    void backspace() {
        if (emSearch) { if (searchBuf.length() > 0) searchBuf.deleteCharAt(searchBuf.length() - 1); build(); return; }
        if (io == null) return;
        io.backspace();
        autoCap();
    }

    void enter() {
        if (io != null) io.enter();
    }

    void autoCap() {
        if (io == null || shift == 2 || isPasswordField() || LANG_TAGS[lang].startsWith("ar") || LANG_TAGS[lang].startsWith("hi") || LANG_TAGS[lang].startsWith("ko")) return;
        int cm = io.capsMode();
        boolean cap;
        if (cm >= 0) cap = cm == 1;
        else {
            String s = textBefore(3).toString();
            cap = s.isEmpty() || s.endsWith("\n") || s.matches(".*[.!?] $");
        }
        int want = cap ? 1 : 0;
        if (want != shift && page == 0 && !emSearch) { shift = want; if (showing) build(); }
    }

    // ---------------------------------------------------------------- system keyboard hooks
    /** A text field started in some app. */
    void imeStart(int inputType) {
        int cls = inputType & android.text.InputType.TYPE_MASK_CLASS;
        emSearch = false;
        searchBuf.setLength(0);
        shift = 0;
        page = (cls == android.text.InputType.TYPE_CLASS_NUMBER || cls == android.text.InputType.TYPE_CLASS_PHONE
                || cls == android.text.InputType.TYPE_CLASS_DATETIME) ? 1 : 0;
        build();
        autoCap();
    }

    /** The cursor or text of the field changed. */
    void imeSelection() {
        if (emSearch || page == 3) return;
        autoCap();
        refreshBar();
    }

    // ---------------------------------------------------------------- QuickType
    String currentWord() {
        CharSequence b = textBefore(40);
        int i = b.length();
        while (i > 0 && (Character.isLetter(b.charAt(i - 1)) || b.charAt(i - 1) == '\'')) i--;
        return b.subSequence(i, b.length()).toString();
    }

    void learn(String w) {
        if (w.length() < 3 || isPasswordField()) return;
        String key = "kbw_" + w.toLowerCase();
        prefs.edit().putInt(key, prefs.getInt(key, 0) + 1).apply();
        String all = prefs.getString("kb_learned", "");
        if (!(" " + all + " ").contains(" " + w.toLowerCase() + " ")) {
            all = (all + " " + w.toLowerCase()).trim();
            if (all.length() > 6000) all = all.substring(all.length() - 6000);
            prefs.edit().putString("kb_learned", all).apply();
        }
    }

    List<String> suggestions() {
        initDict();
        List<String> out = new ArrayList<>();
        String w = currentWord();
        if (w.isEmpty()) {
            boolean idl = LANG_TAGS[lang].startsWith("id") || LANG_TAGS[lang].startsWith("ms");
            String[] d = idl ? new String[]{"Saya", "Terima kasih", "Halo"} : new String[]{"I", "The", "I\u2019m"};
            for (String s : d) out.add(s);
            return out;
        }
        String lw = w.toLowerCase();
        out.add("\u201C" + w + "\u201D");
        List<String> c = new ArrayList<>();
        for (String s : prefs.getString("kb_learned", "").split(" "))
            if (s.startsWith(lw) && !s.equals(lw) && !c.contains(s)) c.add(s);
        // most used learned words first
        java.util.Collections.sort(c, (x, y) -> prefs.getInt("kbw_" + y, 0) - prefs.getInt("kbw_" + x, 0));
        for (String s : dict) if (s.startsWith(lw) && !s.equals(lw) && !c.contains(s)) c.add(s);
        for (String s : c) {
            if (out.size() >= 3) break;
            out.add(matchCase(w, s));
        }
        return out;
    }

    String matchCase(String typed, String cand) {
        if (typed.length() > 1 && typed.equals(typed.toUpperCase())) return cand.toUpperCase();
        if (Character.isUpperCase(typed.charAt(0))) return Character.toUpperCase(cand.charAt(0)) + cand.substring(1);
        return cand;
    }

    void pickSuggestion(String s) {
        if (io == null) return;
        String w = currentWord();
        if (s.startsWith("\u201C")) { commit(" "); return; }
        replaceBefore(w.length(), s + " ");
        learn(s);
    }

    void refreshBar() {
        if (!showing || page == 3 || emSearch || panel.getChildCount() == 0) return;
        View nb = buildBar();
        panel.removeViewAt(0);
        panel.addView(nb, 0, new LinearLayout.LayoutParams(-1, dp(38)));
    }

    // ---------------------------------------------------------------- dictation
    void dictate() {
        if (ime) { if (svc != null) svc.startBridge("dictate"); return; }
        try {
            Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, LANG_TAGS[lang]);
            act.startActivityForResult(i, 9091);
        } catch (Exception e) { Toast.makeText(a, L.t("Dictation is not available"), Toast.LENGTH_SHORT).show(); }
    }

    public void onDictation(int res, Intent data) {
        if (res != android.app.Activity.RESULT_OK || data == null) return;
        ArrayList<String> r = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
        if (r == null || r.isEmpty()) return;
        insertDictation(r.get(0));
    }

    public void insertDictation(String s) {
        if (io == null || s == null) return;
        CharSequence b = textBefore(1);
        insert((b.length() > 0 && b.charAt(0) != ' ' ? " " : "") + s + " ");
        autoCap();
    }

    // ---------------------------------------------------------------- emoji panel
    static List<String> split(String s) {
        List<String> out = new ArrayList<>();
        int i = 0;
        while (i < s.length()) {
            int cp = s.codePointAt(i);
            int n = Character.charCount(cp);
            // flags = two regional indicators; also keep variation selectors / ZWJ with the previous emoji
            if (cp >= 0x1F1E6 && cp <= 0x1F1FF && i + n < s.length()) n += Character.charCount(s.codePointAt(i + n));
            out.add(s.substring(i, i + n));
            i += n;
        }
        return out;
    }

    TextView emojiCell(final String e, float size, final Runnable r) {
        TextView t = new TextView(a);
        t.setText(e);
        t.setTextSize(size);
        t.setGravity(Gravity.CENTER);
        t.setTypeface(Emoji.font(false));
        t.setIncludeFontPadding(false);
        t.setOnClickListener(v -> { r.run(); tick(v); });
        t.setMinWidth(dp(size > 24 ? 40 : 36));
        return t;
    }

    /** Recently used emoji are stored as a list separated by a tab so multi-part emoji (flags, families) stay intact. */
    List<String> recents() {
        List<String> l = new ArrayList<>();
        String s = prefs.getString("kb_recent2", "");
        if (!s.isEmpty()) for (String e : s.split("\t")) { if (!e.isEmpty()) l.add(e); }
        if (l.isEmpty()) {            // older versions stored them without separators
            String old = prefs.getString("kb_recent", "");
            if (!old.isEmpty()) l.addAll(split(old));
        }
        return l;
    }

    void recent(String e) {
        List<String> l = recents();
        l.remove(e);
        l.add(0, e);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < Math.min(32, l.size()); i++) sb.append(i > 0 ? "\t" : "").append(l.get(i));
        prefs.edit().putString("kb_recent2", sb.toString()).apply();
    }

    List<String> searchEmoji(String q) {
        EmojiData.load(a);
        return EmojiData.search(q, 40);
    }

    LinearLayout skinBox;

    /** Long press on an emoji that has skin tones: pick the variant. */
    void showSkins(View anchor, String e, RectF cell) {
        dismissAlt();
        Paint p = new Paint();
        p.setTypeface(Emoji.tf(a, false));
        final String[] vs = EmojiData.skinsOf(e, p);
        if (vs == null) return;
        final LinearLayout box = new LinearLayout(a);
        box.setPadding(dp(4), dp(4), dp(4), dp(4));
        box.setBackground(keyBg(dark() ? 0xFF4A4A4E : 0xFFFFFFFF));
        box.setElevation(dp(8));
        for (final String v : vs) {
            TextView t = emojiCell(v, 26, () -> { dismissAlt(); insert(v); recent(v); });
            box.addView(t, new LinearLayout.LayoutParams(dp(40), dp(44)));
        }
        int[] al = new int[2], hl = new int[2];
        anchor.getLocationOnScreen(al);
        host.getLocationOnScreen(hl);
        int bw = dp(40) * vs.length + dp(8);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.LEFT);
        int left = (int) (al[0] - hl[0] + cell.centerX() - bw / 2f);
        lp.leftMargin = Math.max(dp(4), Math.min(sw - bw - dp(4), left));
        int top = (int) (al[1] - hl[1] + cell.top) - dp(52);
        lp.topMargin = ime ? Math.max(0, top) : top;
        host.addView(box, lp);
        skinBox = box;
    }

    void buildEmoji() {
        EmojiData.load(a);
        final boolean big = tablet && !floating;
        int rows = floating ? 4 : (big ? 6 : 4);
        if (ime && !big) rows = sh > sw ? 5 : 4;
        int cell = dp(big ? 46 : 40);
        TextView title = Ui.tv(a, emCat == 0 ? "FREQUENTLY USED" : emCat == 9 ? "MEMOJI" : emCat == 10 ? "STICKERS" : new String[]{"", "SMILEYS & PEOPLE", "ANIMALS & NATURE", "FOOD & DRINK", "ACTIVITY", "TRAVEL & PLACES", "OBJECTS", "SYMBOLS", "FLAGS"}[emCat], 10.5f, 0xFF8E8E93, true);
        title.setPadding(dp(10), dp(4), 0, dp(2));
        panel.addView(title, new LinearLayout.LayoutParams(-1, dp(22)));
        List<String> items = new ArrayList<>();
        if (emCat == 0) items = recents();
        else if (emCat >= 1 && emCat <= 8) items = EmojiData.byCat[emCat];
        if (emCat == 10 || emCat == 9 || items.isEmpty()) {
            HorizontalScrollView hs = new HorizontalScrollView(a);
            hs.setHorizontalScrollBarEnabled(false);
            LinearLayout grid = new LinearLayout(a);
            if (emCat == 10) stickerGrid(grid, rows, cell);
            else if (emCat == 9) memojiGrid(grid, rows, cell);
            else { TextView t = Ui.tv(a, L.t("No Results"), 13, 0xFF8E8E93, false); t.setPadding(dp(12), dp(20), 0, 0); grid.addView(t); }
            hs.addView(grid);
            panel.addView(hs, new LinearLayout.LayoutParams(-1, cell * rows));
        } else {
            final EmojiGridView g = new EmojiGridView(a);
            float px = android.util.TypedValue.applyDimension(android.util.TypedValue.COMPLEX_UNIT_SP, big ? 29 : 25, a.getResources().getDisplayMetrics());
            g.setData(items, rows, cell, px, dark() ? 0x33FFFFFF : 0x1F000000, new EmojiGridView.Cb() {
                @Override public void tap(String e) { dismissAlt(); insert(e); recent(e); tick(g); }
                @Override public void hold(String e, RectF c) { tick(g); showSkins(g, e, c); }
            });
            panel.addView(g, new LinearLayout.LayoutParams(-1, cell * rows));
        }

        // bottom bar: ABC | search | categories | delete | hide
        LinearLayout b = new LinearLayout(a);
        b.setGravity(Gravity.CENTER_VERTICAL);
        b.addView(barBtn("ABC", () -> { page = 0; build(); }), new LinearLayout.LayoutParams(dp(48), -1));
        b.addView(barIcon("magnifyingglass", () -> { emSearch = true; searchBuf.setLength(0); page = 0; build(); }), new LinearLayout.LayoutParams(dp(36), -1));
        HorizontalScrollView cs = new HorizontalScrollView(a);
        cs.setHorizontalScrollBarEnabled(false);
        LinearLayout cl = new LinearLayout(a);
        for (int i = 0; i < CAT_ICON.length; i++) {
            final int k = i;
            int tint = i == emCat ? cText() : 0xFF8E8E93;
            View ic = i == 9 ? sfImg("person_crop_circle", tint) : res(CAT_ICON[i], tint);
            FrameLayout t = iconBox(ic, 20);
            if (i == emCat) t.setBackground(keyBg(dark() ? 0x44FFFFFF : 0x22000000));
            t.setOnClickListener(v -> { emCat = k; build(); });
            cl.addView(t, new LinearLayout.LayoutParams(dp(38), dp(32)));
        }
        cs.addView(cl);
        b.addView(cs, new LinearLayout.LayoutParams(0, -1, 1f));
        b.addView(delBarKey(), new LinearLayout.LayoutParams(dp(44), -1));
        b.addView(barIcon("keyboard_chevron_compact_down", this::hide), new LinearLayout.LayoutParams(dp(44), -1));
        panel.addView(b, new LinearLayout.LayoutParams(-1, dp(38)));
    }

    /** Backspace in the emoji panel bar; holding it repeats. */
    View delBarKey() {
        final FrameLayout t = iconBox(sfImg("delete_left", cText()), 22);
        final Runnable rep = new Runnable() { @Override public void run() { backspace(); tick(t); h.postDelayed(this, 55); } };
        t.setOnTouchListener((v, e) -> {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN: backspace(); tick(v); h.postDelayed(rep, 420); break;
                case MotionEvent.ACTION_UP: case MotionEvent.ACTION_CANCEL: h.removeCallbacks(rep); break;
            }
            return true;
        });
        return t;
    }

    void memojiGrid(LinearLayout grid, int rows, int cell) {
        String faces = "\uD83D\uDE00\uD83D\uDE0D\uD83E\uDD29\uD83D\uDE0E\uD83E\uDD14\uD83E\uDD73\uD83D\uDE02\uD83D\uDE2D\uD83D\uDE21\uD83E\uDD7A\uD83D\uDE34\uD83D\uDE18\uD83E\uDD2A\uD83D\uDE07\uD83E\uDD2F\uD83E\uDD76\uD83E\uDD75\uD83E\uDD2B\uD83E\uDD17";
        int[] pastel = {0xFFFFD6E0, 0xFFD6E8FF, 0xFFDFF7D8, 0xFFFFE9C7, 0xFFE6D9FF, 0xFFD3F4F2};
        List<String> fs = split(faces);
        int cols = (fs.size() + rows - 1) / rows;
        for (int c = 0; c < cols; c++) {
            LinearLayout col = new LinearLayout(a);
            col.setOrientation(LinearLayout.VERTICAL);
            for (int r = 0; r < rows; r++) {
                int i = c * rows + r;
                FrameLayout f = new FrameLayout(a);
                if (i < fs.size()) {
                    final String e = fs.get(i);
                    GradientDrawable g = new GradientDrawable();
                    g.setShape(GradientDrawable.OVAL);
                    g.setColor(pastel[i % pastel.length]);
                    TextView t = new TextView(a);
                    t.setText(e);
                    t.setTextSize(26);
                    t.setGravity(Gravity.CENTER);
                    t.setTypeface(Emoji.font(false));
                    t.setBackground(g);
                    t.setOnClickListener(v -> { insert(e); recent(e); tick(v); });
                    f.addView(t, new FrameLayout.LayoutParams(cell - dp(8), cell - dp(8), Gravity.CENTER));
                }
                col.addView(f, new LinearLayout.LayoutParams(cell, cell));
            }
            grid.addView(col);
        }
    }

    File stickerDir() { File d = new File(a.getFilesDir(), "stickers"); d.mkdirs(); return d; }

    void stickerGrid(LinearLayout grid, int rows, int cell) {
        List<File> fs = new ArrayList<>();
        File[] ls = stickerDir().listFiles();
        if (ls != null) { java.util.Arrays.sort(ls); for (File f : ls) fs.add(f); }
        int total = fs.size() + 1;
        int cols = (total + rows - 1) / rows;
        for (int c = 0; c < cols; c++) {
            LinearLayout col = new LinearLayout(a);
            col.setOrientation(LinearLayout.VERTICAL);
            for (int r = 0; r < rows; r++) {
                int i = c * rows + r;
                FrameLayout f = new FrameLayout(a);
                if (i == 0) {
                    FrameLayout plus = new FrameLayout(a);
                    plus.addView(res("kb_add_photo", cText()), new FrameLayout.LayoutParams(dp(26), dp(26), Gravity.CENTER));
                    plus.setBackground(keyBg(dark() ? 0x33FFFFFF : 0x14000000));
                    plus.setOnClickListener(v -> addSticker());
                    f.addView(plus, new FrameLayout.LayoutParams(cell - dp(8), cell - dp(8), Gravity.CENTER));
                } else if (i < total) {
                    final File sf = fs.get(i - 1);
                    android.widget.ImageView iv = new android.widget.ImageView(a);
                    iv.setImageBitmap(android.graphics.BitmapFactory.decodeFile(sf.getPath()));
                    iv.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
                    iv.setOnClickListener(v -> copySticker(sf));
                    iv.setOnLongClickListener(v -> { sf.delete(); build(); return true; });
                    f.addView(iv, new FrameLayout.LayoutParams(cell - dp(6), cell - dp(6), Gravity.CENTER));
                }
                col.addView(f, new LinearLayout.LayoutParams(cell, cell));
            }
            grid.addView(col);
        }
    }

    void addSticker() {
        if (ime) { if (svc != null) svc.startBridge("sticker"); return; }
        act.pick("image/*", false, us -> saveSticker(us.get(0)));
    }

    /** Saves a picked image as a personal sticker (max 512 px) and opens the sticker tab. */
    public void saveSticker(Uri u) {
        try {
            java.io.InputStream in = a.getContentResolver().openInputStream(u);
            android.graphics.Bitmap b = android.graphics.BitmapFactory.decodeStream(in);
            in.close();
            int mx = 512;
            float sc = Math.min(1f, mx / (float) Math.max(b.getWidth(), b.getHeight()));
            android.graphics.Bitmap o = android.graphics.Bitmap.createScaledBitmap(b, Math.max(1, (int) (b.getWidth() * sc)), Math.max(1, (int) (b.getHeight() * sc)), true);
            java.io.FileOutputStream fo = new java.io.FileOutputStream(new File(stickerDir(), "s" + System.currentTimeMillis() + ".png"));
            o.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, fo);
            fo.close();
            host.post(() -> { if (showing) { page = 3; emCat = 10; build(); } });
        } catch (Exception e) { }
    }

    void copySticker(File f) {
        if (ime && svc != null) { svc.commitSticker(f); return; }
        try {
            ClipboardManager cm = (ClipboardManager) a.getSystemService(Context.CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newUri(a.getContentResolver(), "sticker", FileProv.uri(f)));
            Toast.makeText(a, L.t("Sticker copied"), Toast.LENGTH_SHORT).show();
        } catch (Exception e) { }
    }
}
