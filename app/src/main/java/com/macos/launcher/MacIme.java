package com.macos.launcher;

import android.content.ClipData;
import android.content.ClipDescription;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.inputmethodservice.InputMethodService;
import android.net.Uri;
import android.os.Build;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.view.inputmethod.InputContentInfo;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;

/**
 * The launcher's keyboard as a real Android system keyboard. It draws the same keys as the keyboard inside the
 * launcher (MacKeyboard) but sends the text to whatever app is focused through its InputConnection.
 * Enable it in Android Settings > Languages & input > On-screen keyboard, or from the Keyboard page of System Settings.
 */
public class MacIme extends InputMethodService {
    static MacIme cur;
    MacKeyboard kb;
    EditorInfo info;

    @Override public void onCreate() {
        super.onCreate();
        cur = this;
        Emoji.init(this);
        L.init(this);
        Theme.load(this);
    }

    @Override public void onDestroy() {
        if (cur == this) cur = null;
        super.onDestroy();
    }

    @Override public boolean onEvaluateFullscreenMode() { return false; }

    @Override public View onCreateInputView() {
        Theme.load(this);
        L.init(this);
        Emoji.reset();
        if (!Guard.ok(this)) {          // same protection as the launcher: a modified copy must not run
            TextView t = new TextView(this);
            t.setText("This App Has Been Modified. Please get the original version from Feng-Dev / Feng iOS on Droid.");
            t.setTextColor(Color.WHITE);
            t.setBackgroundColor(0xFF1C1C1E);
            t.setGravity(Gravity.CENTER);
            t.setPadding(40, 40, 40, 40);
            kb = null;
            return t;
        }
        kb = new MacKeyboard(this, null, true);
        kb.svc = this;
        kb.io = new IcIo();
        if (info != null) kb.imeStart(info.inputType);
        else kb.build();
        return kb.host;
    }

    @Override public void onStartInputView(EditorInfo ei, boolean restarting) {
        super.onStartInputView(ei, restarting);
        info = ei;
        if (kb == null) return;
        Theme.load(this);
        if (!restarting) kb.imeStart(ei.inputType);
        else kb.imeSelection();
    }

    @Override public void onFinishInputView(boolean finishingInput) {
        super.onFinishInputView(finishingInput);
        if (kb != null) kb.dismissAlt();
    }

    @Override public void onUpdateSelection(int oldSs, int oldSe, int newSs, int newSe, int candStart, int candEnd) {
        super.onUpdateSelection(oldSs, oldSe, newSs, newSe, candStart, candEnd);
        if (kb != null) kb.imeSelection();
    }

    /** Only the keys take touches; the free strip above them (for key bubbles) lets touches through to the app. */
    @Override public void onComputeInsets(Insets out) {
        super.onComputeInsets(out);
        if (kb == null || kb.panel.getHeight() == 0) return;
        int[] loc = new int[2];
        kb.panel.getLocationInWindow(loc);
        out.contentTopInsets = loc[1];
        out.visibleTopInsets = loc[1];
        out.touchableInsets = Insets.TOUCHABLE_INSETS_REGION;
        out.touchableRegion.set(0, loc[1], getWindow().getWindow().getDecorView().getWidth(), getWindow().getWindow().getDecorView().getHeight());
    }

    // ------------------------------------------------------------------ text going into the focused app
    final class IcIo implements MacKeyboard.Io {
        InputConnection ic() { return getCurrentInputConnection(); }

        @Override public CharSequence before(int n) {
            InputConnection c = ic();
            if (c == null) return "";
            CharSequence s = c.getTextBeforeCursor(n, 0);
            return s == null ? "" : s;
        }

        @Override public void insert(String s) {
            InputConnection c = ic();
            if (c != null) c.commitText(s, 1);
        }

        @Override public void replaceBefore(int n, String s) {
            InputConnection c = ic();
            if (c == null) return;
            c.beginBatchEdit();
            c.deleteSurroundingText(n, 0);
            c.commitText(s, 1);
            c.endBatchEdit();
        }

        @Override public void backspace() {
            InputConnection c = ic();
            if (c == null) return;
            CharSequence sel = c.getSelectedText(0);
            if (sel != null && sel.length() > 0) c.commitText("", 1);
            else sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL);
        }

        @Override public void enter() {
            if (!sendDefaultEditorAction(true)) sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER);
        }

        @Override public boolean password() {
            if (info == null) return false;
            int cls = info.inputType & android.text.InputType.TYPE_MASK_CLASS;
            int v = info.inputType & android.text.InputType.TYPE_MASK_VARIATION;
            if (cls == android.text.InputType.TYPE_CLASS_TEXT)
                return v == android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD || v == android.text.InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                        || v == android.text.InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD;
            return cls == android.text.InputType.TYPE_CLASS_NUMBER && (v == android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        }

        @Override public void menu(int id) {
            InputConnection c = ic();
            if (c != null) c.performContextMenuAction(id);
        }

        @Override public int capsMode() {
            InputConnection c = ic();
            if (c == null || info == null) return 0;
            return c.getCursorCapsMode(info.inputType) != 0 ? 1 : 0;
        }
    }

    // ------------------------------------------------------------------ helpers called by the keyboard view
    /** Dictation and sticker picking need an activity (a keyboard window cannot show them itself). */
    void startBridge(String mode) {
        try {
            startActivity(new Intent(this, ImeBridgeActivity.class).putExtra("mode", mode).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (Exception e) { Toast.makeText(this, L.t("Dictation is not available"), Toast.LENGTH_SHORT).show(); }
    }

    void openSettings() {
        try { startActivity(new Intent(this, KeyboardSetupActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); } catch (Exception e) { }
    }

    /** Sends a sticker straight into the app when it accepts images; otherwise copies it so it can be pasted. */
    void commitSticker(File f) {
        try {
            InputConnection ic = getCurrentInputConnection();
            if (ic != null && info != null && Build.VERSION.SDK_INT >= 25 && accepts(info, "image/png")) {
                InputContentInfo ci = new InputContentInfo(FileProv.uri(f), new ClipDescription("sticker", new String[]{"image/png"}));
                if (ic.commitContent(ci, InputConnection.INPUT_CONTENT_GRANT_READ_URI_PERMISSION, null)) return;
            }
        } catch (Throwable t) { }
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newUri(getContentResolver(), "sticker", FileProv.uri(f)));
            Toast.makeText(this, L.t("Sticker copied"), Toast.LENGTH_SHORT).show();
        } catch (Exception e) { }
    }

    static boolean accepts(EditorInfo e, String mime) {
        String[] types = e.contentMimeTypes;
        if (types == null && e.extras != null) {
            types = e.extras.getStringArray("androidx.core.view.inputmethod.EditorInfoCompat.CONTENT_MIME_TYPES");
            if (types == null) types = e.extras.getStringArray("android.support.v13.view.inputmethod.EditorInfoCompat.CONTENT_MIME_TYPES");
        }
        if (types == null) return false;
        for (String t : types) if (ClipDescription.compareMimeTypes(mime, t)) return true;
        return false;
    }

    /** Result of the dictation / sticker activity. */
    static void deliverText(String s) { if (cur != null && cur.kb != null) cur.kb.insertDictation(s); }
    static void deliverSticker(Uri u) { if (cur != null && cur.kb != null) cur.kb.saveSticker(u); }
}
