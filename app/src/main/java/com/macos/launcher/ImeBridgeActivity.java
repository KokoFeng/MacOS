package com.macos.launcher;

import android.app.Activity;
import android.content.Intent;
import android.speech.RecognizerIntent;
import android.widget.Toast;
import java.util.ArrayList;

/** Invisible helper for the system keyboard: runs speech recognition or the image picker and hands the result back. */
public class ImeBridgeActivity extends Activity {
    @Override protected void onCreate(android.os.Bundle b) {
        super.onCreate(b);
        String mode = getIntent().getStringExtra("mode");
        try {
            if ("sticker".equals(mode)) {
                Intent i = new Intent(Intent.ACTION_GET_CONTENT);
                i.setType("image/*");
                i.addCategory(Intent.CATEGORY_OPENABLE);
                startActivityForResult(Intent.createChooser(i, "Choose"), 2);
            } else {
                Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
                i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
                i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, MacKeyboard.LANG_TAGS[getSharedPreferences("mac", 0).getInt("kb_lang", 0)]);
                startActivityForResult(i, 1);
            }
        } catch (Exception e) {
            Toast.makeText(this, L.t("Dictation is not available"), Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (res == RESULT_OK && data != null) {
            if (req == 1) {
                ArrayList<String> r = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
                if (r != null && !r.isEmpty()) MacIme.deliverText(r.get(0));
            } else if (req == 2 && data.getData() != null) {
                MacIme.deliverSticker(data.getData());
            }
        }
        finish();
    }
}
