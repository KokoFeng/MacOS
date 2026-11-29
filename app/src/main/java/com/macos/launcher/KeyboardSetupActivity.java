package com.macos.launcher;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.InputMethodInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Turns the macOS keyboard on as the system keyboard and lets the person try it. Opened from keyboard settings. */
public class KeyboardSetupActivity extends Activity {
    TextView s1, s2;

    @Override protected void onCreate(android.os.Bundle b) {
        super.onCreate(b);
        Emoji.init(this);
        L.init(this);
        Theme.load(this);
        if (!Guard.ok(this)) { finish(); return; }
        final int bg = Theme.dark ? 0xFF000000 : 0xFFF2F2F7, fg = Theme.fg();
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(bg);
        sv.setFillViewport(true);
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        int p = Ui.dp(this, 20);
        c.setPadding(p, Ui.dp(this, 36), p, p);
        sv.addView(c);
        setContentView(sv);

        TextView t = Ui.tv(this, "macOS Keyboard", 26, fg, true);
        c.addView(t);
        TextView d = Ui.tv(this, "Use the keyboard from the launcher in every app.", 14, Theme.sub(), false);
        d.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 18));
        c.addView(d);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(Ui.rr(Theme.card(), Ui.dp(this, 14)));
        card.setPadding(Ui.dp(this, 16), Ui.dp(this, 12), Ui.dp(this, 16), Ui.dp(this, 12));
        c.addView(card);

        s1 = Ui.tv(this, "", 14, Theme.sub(), false);
        card.addView(step("1. Turn on the keyboard", s1, "Enable", v -> startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))));
        s2 = Ui.tv(this, "", 14, Theme.sub(), false);
        card.addView(step("2. Choose it as your keyboard", s2, "Switch", v -> ((InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE)).showInputMethodPicker()));

        TextView tip = Ui.tv(this, "Try it here", 13, Theme.sub(), true);
        tip.setPadding(Ui.dp(this, 4), Ui.dp(this, 22), 0, Ui.dp(this, 6));
        c.addView(tip);
        EditText et = new EditText(this);
        et.setHint(L.t("Search"));
        et.setTextColor(fg);
        et.setHintTextColor(Theme.sub());
        et.setTypeface(Emoji.tf(this, false));
        et.setBackground(Ui.rr(Theme.card(), Ui.dp(this, 12)));
        et.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
        c.addView(et);
    }

    View step(String title, TextView status, String btn, View.OnClickListener go) {
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 8));
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.addView(Ui.tv(this, title, 15, Theme.fg(), true));
        l.addView(status);
        r.addView(l, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView b = Ui.tv(this, btn, 14, Color.WHITE, true);
        b.setGravity(Gravity.CENTER);
        GradientDrawable g = new GradientDrawable();
        g.setColor(Theme.accent);
        g.setCornerRadius(Ui.dp(this, 15));
        b.setBackground(g);
        b.setPadding(Ui.dp(this, 16), Ui.dp(this, 7), Ui.dp(this, 16), Ui.dp(this, 7));
        b.setOnClickListener(go);
        r.addView(b);
        return r;
    }

    @Override protected void onResume() {
        super.onResume();
        boolean on = false, current = false;
        InputMethodManager im = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        for (InputMethodInfo i : im.getEnabledInputMethodList()) if (i.getPackageName().equals(getPackageName())) on = true;
        String def = Settings.Secure.getString(getContentResolver(), Settings.Secure.DEFAULT_INPUT_METHOD);
        if (def != null && def.startsWith(getPackageName() + "/")) current = true;
        s1.setText(L.t(on ? "On" : "Off"));
        s2.setText(L.t(current ? "In use" : "Not selected"));
    }
}
