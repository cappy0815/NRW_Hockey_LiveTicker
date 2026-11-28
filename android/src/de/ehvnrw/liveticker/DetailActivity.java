package de.ehvnrw.liveticker;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

/**
 * Detailansicht zu einem Floating (lange druecken): alle Ereignisse + Display-Wecker je Spiel.
 * Aktualisiert sich alle 5 s aus dem laufenden Floating; schliesst nur ueber "Schliessen".
 */
public class DetailActivity extends Activity {

    private static final String EX_ID = "id";
    private final Handler ui = new Handler(Looper.getMainLooper());
    private String gameId;
    private LinearLayout streamBox;
    private TextView tvTitle, tvScore, tvPhase, tvWakeHint, tvArena, tvRefs;
    private LinearLayout evList;   // v2.991: Ereignisse als Zeilen statt Festbreitentext
    private String lastEvents = null;
    private Switch swWake;

    private final Runnable refresher = new Runnable() {
        @Override
        public void run() {
            bind();
            ui.postDelayed(this, 5000);
        }
    };

    static void open(Context c, String gameId) {
        Intent i = new Intent(c, DetailActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        i.putExtra(EX_ID, gameId);
        c.startActivity(i);
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        gameId = getIntent().getStringExtra(EX_ID);
        setFinishOnTouchOutside(false); // Stufe 4 schliesst nur ueber den Knopf

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(16), dp(18), dp(12));
        GradientDrawable bgd = new GradientDrawable();
        bgd.setColor(Color.rgb(24, 26, 30));
        bgd.setCornerRadius(dp(18));
        root.setBackground(bgd);

        tvTitle = text(13, Color.rgb(170, 170, 170), false);
        root.addView(tvTitle);
        tvScore = text(26, Color.WHITE, true);
        tvScore.setPadding(0, dp(4), 0, 0);
        root.addView(tvScore);
        tvPhase = text(14, Color.rgb(170, 200, 230), false);
        root.addView(tvPhase);
        // v2.6: Schiedsrichter aus esrw.de
        tvRefs = text(13, Color.rgb(200, 200, 200), false);
        tvRefs.setPadding(0, dp(4), 0, 0);
        root.addView(tvRefs);
        // v2.8: Livestream-Knopf (RED+), wird in bind() einmalig gefüllt
        streamBox = new LinearLayout(this);
        streamBox.setGravity(Gravity.CENTER_HORIZONTAL);
        root.addView(streamBox, new LinearLayout.LayoutParams(-1, -2));
        tvArena = text(13, Color.rgb(127, 211, 255), false);
        tvArena.setPadding(0, dp(4), 0, 0);
        tvArena.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Game g = OverlayService.liveGame(gameId);
                if (g != null) GameSheet.maps(DetailActivity.this, g);
            }
        });
        root.addView(tvArena);

        // Display-Wecker fuer dieses Spiel
        swWake = new Switch(this);
        swWake.setText("Display-Wecker für dieses Spiel");
        swWake.setTextColor(Color.WHITE);
        swWake.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        swWake.setPadding(0, dp(14), 0, 0);
        swWake.setChecked(Prefs.wakeForGame(this, gameId));
        swWake.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton v, boolean on) {
                Prefs.setWakeForGame(DetailActivity.this, gameId, on);
            }
        });
        root.addView(swWake);
        tvWakeHint = text(12, Color.rgb(150, 150, 150), false);
        tvWakeHint.setGravity(Gravity.START);
        root.addView(tvWakeHint);

        TextView head = text(13, Color.rgb(170, 170, 170), true);
        head.setGravity(Gravity.START);
        head.setText("Alle Ereignisse");
        head.setPadding(0, dp(16), 0, dp(4));
        root.addView(head);

        ScrollView sv = new ScrollView(this);
        evList = new LinearLayout(this);
        evList.setOrientation(LinearLayout.VERTICAL);
        sv.addView(evList);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));

        Button close = new Button(this);
        close.setText("Schließen");
        Ui.pill(close, Ui.RED);
        close.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        // Knopfzeile: Tabelle (links) + Schliessen (rechts)
        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER); // Knoepfe mittig
        Button table = new Button(this);
        table.setText("Tabelle");
        Ui.outline(table, Color.WHITE);
        table.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Game g = OverlayService.liveGame(gameId);
                if (g == null || g.divisionId.isEmpty()) {
                    android.widget.Toast.makeText(DetailActivity.this, "Keine Tabelle verfügbar", android.widget.Toast.LENGTH_SHORT).show();
                    return;
                }
                GameSheet.standings(DetailActivity.this, g.divisionId, GameSheet.leagueShort(g));
            }
        });
        bar.addView(table, btnLp());
        // v2.5: Aufstellung auch hier (bisher nur per langem Druck in der Liste)
        Button lineup = new Button(this);
        lineup.setText("Aufstellung");
        Ui.outline(lineup, Color.WHITE);
        lineup.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Game g = OverlayService.liveGame(gameId);
                if (g == null) {
                    android.widget.Toast.makeText(DetailActivity.this, "Keine Aufstellung verfügbar", android.widget.Toast.LENGTH_SHORT).show();
                    return;
                }
                LineupSheet.show(DetailActivity.this, g);
            }
        });
        bar.addView(lineup, btnLp());
        bar.addView(close, btnLp());
        // v2.991: drei Knöpfe gleich breit und einzeilig (vorher brach „Schließen“ auf drei Zeilen um)
        for (Button bt : new Button[]{table, lineup, close}) {
            bt.setSingleLine(true);
            bt.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            bt.setPadding(dp(6), dp(9), dp(6), dp(9));
            bt.setMinWidth(0);
            bt.setMinimumWidth(0);
        }
        LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(-1, -2);
        cl.topMargin = dp(10);
        root.addView(bar, cl);

        setContentView(root);
        // Dialog fast bildschirmbreit, max. 85 % hoch
        getWindow().setLayout((int) (getResources().getDisplayMetrics().widthPixels * 0.94f),
                (int) (getResources().getDisplayMetrics().heightPixels * 0.85f));
        getWindow().setBackgroundDrawableResource(android.R.color.transparent);
    }

    @Override
    protected void onResume() {
        super.onResume();
        ui.post(refresher);
    }

    @Override
    protected void onPause() {
        ui.removeCallbacks(refresher);
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (isFinishing()) OverlayService.compact(gameId); // Floating zurueck auf Stufe 1
        super.onDestroy();
    }

    private void bind() {
        Game g = OverlayService.liveGame(gameId);
        if (g == null) {
            tvScore.setText("Floating geschlossen");
            showEvents(null);
            return;
        }
        tvTitle.setText(g.league);
        tvArena.setText(g.arenaLong.isEmpty() ? "" : "\uD83D\uDCCD " + g.arenaLong + "  ›");
        GameSheet.underlineAfterIcon(tvArena);
        tvArena.setVisibility(g.arenaLong.isEmpty() ? View.GONE : View.VISIBLE);
        tvScore.setText(g.homeShort + "   " + (g.status == 0 ? "– : –" : g.homeScore + " : " + g.awayScore) + "   " + g.awayShort);
        tvPhase.setText(g.phaseText());
        tvRefs.setText(g.refs.isEmpty() ? "" : "\uD83E\uDDD1\u200D\u2696\uFE0F " + g.refs);
        tvRefs.setVisibility(g.refs.isEmpty() ? View.GONE : View.VISIBLE);
        if (streamBox.getChildCount() == 0) {
            View sv = GameSheet.streamView(this, g, true);
            if (sv != null) streamBox.addView(sv, new LinearLayout.LayoutParams(-1, -2));
        }
        tvWakeHint.setText("Standard in den Optionen: " + (Prefs.wakeOn(this) ? "an" : "aus")
                + " – dieser Schalter gilt nur für dieses Spiel (mit Ton, falls in den Optionen an)");
        showEvents(g.events);
    }

    private LinearLayout.LayoutParams btnLp() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
        lp.leftMargin = dp(3);
        lp.rightMargin = dp(3);
        return lp;
    }

    // ------------------------------------------------------------------ v2.991: Ereignisliste
    private static final int C_TEXT = Color.rgb(232, 232, 232);
    private static final int C_SUB = Color.rgb(160, 164, 170);
    private static final int C_LINE = Color.rgb(48, 52, 58);
    private static final int C_PEN = Color.rgb(196, 112, 20);

    /** Erste Zeile eines Ereignisses (Spaltenraster aus Api): Zeit, Art, Team, [Stand], Spieler */
    private static final java.util.regex.Pattern HEAD = java.util.regex.Pattern.compile(
            "^(\\S+)\\s+(\\S+)\\s+(\\S+)\\s*(?:(\\d+:\\d+)\\s+)?(.*)$");
    /** Namen in Großbuchstaben („RÄSÄNEN“), nicht in eckigen Klammern ([PP]) */
    private static final java.util.regex.Pattern CAPS = java.util.regex.Pattern.compile(
            "(?<![\\[\\p{L}])(\\p{Lu}[\\p{Lu}'\\-]+)(?![\\p{L}])");

    private void showEvents(java.util.List<String> evs) {
        String key = evs == null ? "" : android.text.TextUtils.join("\u0001", evs);
        if (key.equals(lastEvents)) return;    // nur neu zeichnen, wenn sich etwas geändert hat
        lastEvents = key;
        evList.removeAllViews();
        if (evs == null) return;
        if (evs.isEmpty()) {
            evList.addView(Ui.text(this, "Noch keine Tore oder Strafen", 14, C_SUB, false));
            return;
        }
        for (int i = 0; i < evs.size(); i++) {
            evList.addView(row(evs.get(i)), new LinearLayout.LayoutParams(-1, -2));
            if (i < evs.size() - 1) {
                View ln = new View(this);
                ln.setBackgroundColor(C_LINE);
                evList.addView(ln, new LinearLayout.LayoutParams(-1, 1));
            }
        }
    }

    private View row(String ev) {
        String[] lines = ev.replace(Api.DETAIL_ONLY, "").split("\n");
        java.util.regex.Matcher m = HEAD.matcher(lines[0].trim());
        LinearLayout row = new LinearLayout(this);
        row.setPadding(0, dp(7), 0, dp(7));
        if (!m.matches()) {   // unerwartetes Format: Text unverändert zeigen
            row.addView(Ui.text(this, ev.replace(Api.DETAIL_ONLY, ""), 14, C_TEXT, false));
            return row;
        }
        boolean goal = m.group(2).equals("TOR");

        TextView time = Ui.text(this, m.group(1), 14, C_SUB, false);
        time.setFontFeatureSettings("tnum");
        row.addView(time, new LinearLayout.LayoutParams(dp(50), -2));

        TextView badge = Ui.text(this, goal ? "TOR" : m.group(2), 12, Color.WHITE, true);
        badge.setGravity(Gravity.CENTER);
        GradientDrawable bd = new GradientDrawable();
        bd.setColor(goal ? Ui.GREEN : C_PEN);
        bd.setCornerRadius(dp(6));
        badge.setBackground(bd);
        badge.setPadding(0, dp(1), 0, dp(1));
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(dp(38), -2);
        bl.rightMargin = dp(10);
        bl.topMargin = dp(1);
        row.addView(badge, bl);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        StringBuilder head = new StringBuilder(m.group(3));
        if (goal && m.group(4) != null) head.append("  ").append(m.group(4));
        String who = names(m.group(5).trim());
        TextView t = Ui.text(this, "", 14, C_TEXT, false);
        android.text.SpannableStringBuilder sb = new android.text.SpannableStringBuilder(head);
        sb.setSpan(new android.text.style.StyleSpan(Typeface.BOLD), 0, head.length(), 0);
        if (!who.isEmpty()) sb.append("  ").append(who);
        t.setText(sb);
        col.addView(t);
        for (int i = 1; i < lines.length; i++) {
            String l = lines[i].trim();
            if (l.isEmpty()) continue;
            col.addView(Ui.text(this, names(l), 13, C_SUB, false));
        }
        row.addView(col, new LinearLayout.LayoutParams(0, -2, 1f));
        return row;
    }

    /** „#86 RÄSÄNEN [PP]“ → „#86 Räsänen [PP]“ (wie in der Spielersuche) */
    private static String names(String s) {
        java.util.regex.Matcher m = CAPS.matcher(s);
        StringBuffer b = new StringBuffer();
        while (m.find()) m.appendReplacement(b, java.util.regex.Matcher.quoteReplacement(PlayersPane.nice(m.group(1))));
        m.appendTail(b);
        return b.toString();
    }

    private TextView text(float sp, int color, boolean bold) {
        TextView t = Ui.text(this, "", sp, color, bold);
        t.setGravity(Gravity.CENTER);
        return t;
    }

    private int dp(int v) {
        return Ui.dp(this, v);
    }
}
