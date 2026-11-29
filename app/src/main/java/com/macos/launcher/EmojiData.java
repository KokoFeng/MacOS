package com.macos.launcher;

import android.content.Context;
import android.graphics.Paint;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Complete Unicode emoji list (assets/emoji.tsv: category, emoji, search keywords, skin-tone variants).
 * Categories use the same numbers as the keyboard panel: 1 smileys & people, 2 animals & nature, 3 food & drink,
 * 4 activity, 5 travel & places, 6 objects, 7 symbols, 8 flags. Emoji the active emoji font cannot draw are dropped,
 * so the panel never shows empty boxes.
 */
final class EmojiData {
    static final class E {
        final int cat;
        final String ch, kw;
        final String[] skins;
        E(int cat, String ch, String kw, String[] skins) { this.cat = cat; this.ch = ch; this.kw = kw; this.skins = skins; }
    }

    static List<E> all;
    static final List<String>[] byCat = newCats();
    static final java.util.Map<String, E> index = new java.util.HashMap<>();

    @SuppressWarnings("unchecked")
    static List<String>[] newCats() {
        List<String>[] l = new List[9];
        for (int i = 0; i < 9; i++) l[i] = new ArrayList<>();
        return l;
    }

    /** Indonesian words people type most when searching, mapped to the English keyword used in the data. */
    static final String[] ID_MAP = {
        "senyum", "smile", "tersenyum", "smile", "tawa", "laugh", "tertawa", "laugh", "sedih", "sad", "menangis", "cry", "nangis", "cry",
        "marah", "angry", "cinta", "love", "sayang", "love", "hati", "heart", "kucing", "cat", "anjing", "dog", "kuda", "horse", "burung", "bird",
        "ikan", "fish", "ular", "snake", "sapi", "cow", "babi", "pig", "ayam", "chicken", "monyet", "monkey", "gajah", "elephant",
        "makan", "food", "makanan", "food", "minum", "drink", "minuman", "drink", "kopi", "coffee", "teh", "tea", "roti", "bread", "nasi", "rice",
        "buah", "fruit", "apel", "apple", "pisang", "banana", "mobil", "car", "motor", "motorcycle", "sepeda", "bicycle", "pesawat", "airplane",
        "kapal", "ship", "kereta", "train", "rumah", "house", "sekolah", "school", "api", "fire", "air", "water", "hujan", "rain", "salju", "snow",
        "matahari", "sun", "bulan", "moon", "bintang", "star", "awan", "cloud", "bunga", "flower", "pohon", "tree", "laut", "sea", "gunung", "mountain",
        "tangan", "hand", "jempol", "thumbs", "doa", "pray", "berdoa", "pray", "mata", "eye", "mulut", "mouth", "telepon", "phone", "uang", "money",
        "waktu", "clock", "jam", "clock", "musik", "music", "buku", "book", "hadiah", "gift", "pesta", "party", "bendera", "flag", "tidur", "sleep",
        "bola", "ball", "sepak", "soccer", "kemenangan", "trophy", "juara", "trophy", "setan", "devil", "hantu", "ghost", "tengkorak", "skull", "malaikat", "angel",
        "wajah", "face", "orang", "person", "anak", "child", "bayi", "baby", "ibu", "woman", "ayah", "man", "keluarga", "family", "kuat", "muscle",
        "lucu", "funny", "keren", "cool", "malu", "shy", "takut", "fear", "kaget", "surprised", "bosan", "bored", "sakit", "sick", "lapar", "hungry"
    };

    static synchronized void load(Context c) {
        if (all != null) return;
        List<E> out = new ArrayList<>();
        try {
            BufferedReader r = new BufferedReader(new InputStreamReader(c.getAssets().open("emoji.tsv"), "UTF-8"));
            String ln;
            Paint p = new Paint();
            p.setTypeface(Emoji.tf(c, false));
            while ((ln = r.readLine()) != null) {
                String[] f = ln.split("\t", -1);
                if (f.length < 3) continue;
                out.add(new E(Integer.parseInt(f[0]), f[1], f[2], f.length > 3 && !f[3].isEmpty() ? f[3].split(",") : null));
            }
            r.close();
            // keep only what the emoji font can draw (fall back to everything if the check misbehaves)
            List<E> ok = new ArrayList<>();
            for (E e : out) if (p.hasGlyph(e.ch)) ok.add(e);
            if (ok.size() > out.size() / 2) out = ok;
        } catch (Throwable t) { }
        for (E e : out) { byCat[e.cat].add(e.ch); index.put(e.ch, e); }
        all = out;
    }

    static String[] skinsOf(String ch, Paint p) {
        E e = index.get(ch);
        if (e == null || e.skins == null) return null;
        List<String> l = new ArrayList<>();
        l.add(ch);
        for (String s : e.skins) if (p == null || p.hasGlyph(s)) l.add(s);
        return l.size() > 1 ? l.toArray(new String[0]) : null;
    }

    static List<String> search(String q, int max) {
        List<String> res = new ArrayList<>();
        if (all == null) return res;
        String lq = q.toLowerCase(Locale.ROOT).trim();
        if (lq.isEmpty()) return res;
        String[] words = lq.split("\\s+");
        List<String> first = new ArrayList<>(), rest = new ArrayList<>();
        for (E e : all) {
            boolean hit = true;
            for (String w : words) {
                String alt = null;
                for (int i = 0; i + 1 < ID_MAP.length; i += 2) if (ID_MAP[i].equals(w)) { alt = ID_MAP[i + 1]; break; }
                if (!(e.kw.contains(w) || (alt != null && e.kw.contains(alt)))) { hit = false; break; }
            }
            if (!hit) continue;
            if (e.kw.startsWith(lq)) first.add(e.ch); else rest.add(e.ch);
            if (first.size() + rest.size() >= max * 3) break;
        }
        res.addAll(first);
        res.addAll(rest);
        return res.size() > max ? new ArrayList<>(res.subList(0, max)) : res;
    }
}
