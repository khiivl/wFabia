// SPDX-License-Identifier: GPL-3.0-or-later
package de.wfabia.app;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.switchmaterial.SwitchMaterial;
import de.wfabia.R;
import de.wfabia.core.MaxidotPixels;
import de.wfabia.core.Modules;
import java.util.ArrayList;
import java.util.List;

/** One screen: the live 2x10 preview and one card per module with its switch, status chip and options. */
public class MainActivity extends AppCompatActivity implements Modules.Listener {

    private static final class Card {
        String key;
        SwitchMaterial sw;
        LinearLayout body;
        TextView chip, detail;
        final List<String> subKeys = new ArrayList<>();
        final List<SwitchMaterial> subSwitches = new ArrayList<>();
    }

    private final Handler main = new Handler(Looper.getMainLooper());
    private final List<Card> cards = new ArrayList<>();
    private MaxidotView maxidot;
    private TextView previewNote, helpText;
    private EditText allowEdit;
    private SwitchMaterial wrightSwitch;
    /** the CAN card's folded part: its options, the adapter's diagnostics and the adapter's tools */
    private LinearLayout canMore;
    private TextView canDiag;
    private boolean canExpanded;
    private static final String STATE_CAN_EXPANDED = "can_expanded";
    private VehicleWhitelist whitelist;
    private Modules mods;
    private StateHub hub;
    private boolean refreshing;

    private final Runnable poll = new Runnable() {
        @Override public void run() {
            refresh();
            main.postDelayed(this, 500);
        }
    };

    /** the preview follows the display's own rate (text scrolls at about 5 Hz), the cards the slower poll */
    private final Runnable previewPoll = new Runnable() {
        @Override public void run() {
            refreshPreview();
            main.postDelayed(this, 200);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        hub = StateHub.get();
        mods = hub.modules(this);
        whitelist = new VehicleWhitelist(new PrefsStore(this));
        // a switch between light and dark mode recreates the screen: the CAN card stays as it was
        canExpanded = savedInstanceState != null && savedInstanceState.getBoolean(STATE_CAN_EXPANDED);
        buildUi();
        ContextCompat.startForegroundService(this, new Intent(this, FabiaService.class));
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putBoolean(STATE_CAN_EXPANDED, canExpanded);
    }

    @Override protected void onStart() {
        super.onStart();
        mods.addListener(this);
        main.post(poll);
        main.post(previewPoll);
    }

    @Override protected void onStop() {
        main.removeCallbacks(poll);
        main.removeCallbacks(previewPoll);
        super.onStop();
    }

    @Override public void onModulesChanged() { main.post(this::refresh); }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        refresh();
    }

    // ------------------------------------------------------------------------------------------------------
    private int dp(float v) { return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()); }

    private int color(int res) { return ContextCompat.getColor(this, res); }

    private TextView text(String s, float sp, int colorRes, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color(colorRes));
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(16), dp(16), dp(24));
        scroll.addView(root);
        setContentView(scroll);

        root.addView(text("wFabia", 28, R.color.text, true));
        root.addView(text("Zlink tap, Maxidot display, CAN link and adb bridge, each with its own switch.", 14, R.color.muted, false));

        // preview
        LinearLayout panel = panel();
        panel.addView(text("Maxidot preview  (2 × 10 cells)", 14, R.color.muted, false));
        // the display in its black surround, only as large as its dots need
        LinearLayout cluster = new LinearLayout(this);
        cluster.setBackgroundColor(color(R.color.cluster_bg));
        cluster.setPadding(dp(14), dp(12), dp(14), dp(12));
        maxidot = new MaxidotView(this);
        cluster.addView(maxidot, new LinearLayout.LayoutParams(dp(8) * MaxidotPixels.WIDTH, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams clusterLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clusterLp.gravity = Gravity.CENTER_HORIZONTAL;
        clusterLp.topMargin = dp(8);
        clusterLp.bottomMargin = dp(8);
        panel.addView(cluster, clusterLp);
        previewNote = text("", 14, R.color.muted, false);
        panel.addView(previewNote);
        root.addView(panel, margin());

        addCard(root, Modules.ZLINK, "Zlink tap", "Navigation and media from the phone, 127.0.0.1:1555", R.color.g1, false);
        addCard(root, Modules.OHU, "Open Headunit source", "Navigation and media from Open Headunit (with the frame forwarder) instead of Zlink", R.color.g2, false);
        addCard(root, Modules.MSESS, "MediaSession media", "The track that is playing on the head unit now, from any app", R.color.g3, false);
        addCard(root, Modules.DISPLAY, "Maxidot display", "Two rows on the instrument cluster", R.color.g4, false,
            new String[][]{{Modules.NAV, "Navigation"}, {Modules.LANES, "Lanes"}, {Modules.EXIT, "Exit names"}, {Modules.MEDIA, "Media"}, {Modules.SPEED, "GPS speed"}});
        Card can = addCard(root, Modules.CAN, "CAN link", "CANable (16D0:117E), comfort bus, 100 kbit/s", R.color.g5, false,
            new String[][]{{Modules.NOTX, "Receive only, but acknowledge frames (sends nothing)"}, {Modules.LISTEN, "Listen only, silent: no ACK, nothing sent"},
                {Modules.DIAG, "Diagnostics: query the adapter (V, F)"}, {Modules.RECOVER, "Auto-recovery: reset / reopen when silent"}});
        foldCanCard(can);
        Card bridge = addCard(root, Modules.BRIDGE, "adb CAN bridge", "Sniff and send from the PC: adb forward tcp:7788 tcp:7788", R.color.g1, false,
            new String[][]{{Modules.SNIFF, "Sniff stream"}, {Modules.SEND, "Allow send"}});
        LinearLayout allowRow = new LinearLayout(this);
        allowRow.setOrientation(LinearLayout.HORIZONTAL);
        allowEdit = new EditText(this);
        allowEdit.setHint("allowed ids, hex: 5A0, 2E8   (empty = nothing may be sent)");
        allowEdit.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
        allowEdit.setTextSize(13);
        allowEdit.setText(mods.allowlistText());
        allowRow.addView(allowEdit, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Button apply = new MaterialButton(this);
        apply.setText("Apply");
        apply.setOnClickListener(v -> {
            mods.setAllowlist(allowEdit.getText().toString());
            allowEdit.setText(mods.allowlistText());
        });
        allowRow.addView(apply);
        ((LinearLayout) bridge.detail.getParent()).addView(allowRow);
        Card vehicle = addCard(root, Modules.VEHICLE, "Vehicle pipe", "Lights and dimmer level from the CAN bus for wRight. Receive only, nothing is sent", R.color.g2, false);
        wrightSwitch = new SwitchMaterial(this);
        wrightSwitch.setText("Allow wRight (" + VehicleWhitelist.WRIGHT + ")");
        wrightSwitch.setTextSize(14);
        wrightSwitch.setChecked(whitelist.isListed(VehicleWhitelist.WRIGHT));
        wrightSwitch.setOnCheckedChangeListener((b, on) -> {
            if (refreshing) return;
            if (on) {
                if (!whitelist.allow(getPackageManager(), VehicleWhitelist.WRIGHT)) {
                    android.widget.Toast.makeText(this, "wRight is not installed", android.widget.Toast.LENGTH_LONG).show();
                    b.setChecked(false);
                }
            } else {
                whitelist.revoke(VehicleWhitelist.WRIGHT);
            }
        });
        ((LinearLayout) vehicle.detail.getParent()).addView(wrightSwitch);
        addCard(root, "auto", "Automations", "Rules, for example windows up when parked (later)", R.color.g3, true);

        Button stop = new MaterialButton(this);
        stop.setText("Stop service");
        stop.setOnClickListener(v -> startService(new Intent(this, FabiaService.class).setAction(FabiaService.ACTION_STOP)));
        root.addView(stop, margin());

        final java.io.File crash = App.crashFile(this);
        if (crash.exists()) {
            String trace;
            try {
                trace = new String(java.nio.file.Files.readAllBytes(crash.toPath()), java.nio.charset.StandardCharsets.UTF_8);
            } catch (java.io.IOException e) {
                trace = "unreadable: " + e;
            }
            final TextView t = text("Last crash (send me this):\n" + trace, 11, R.color.bad, false);
            t.setTypeface(Typeface.MONOSPACE);
            t.setTextIsSelectable(true);
            root.addView(t, margin());
            Button clear = new MaterialButton(this);
            clear.setText("Clear crash report");
            clear.setOnClickListener(v -> {
                crash.delete();
                t.setVisibility(View.GONE);
                clear.setVisibility(View.GONE);
            });
            root.addView(clear, margin());
        }

        helpText = text("PC tool: python wfabia.py candump | cansend ID#DATA | zlink --serve 1555 | log file.jsonl", 12, R.color.muted, false);
        root.addView(helpText, margin());
    }

    private LinearLayout.LayoutParams margin() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(12);
        return lp;
    }

    private LinearLayout panel() {
        LinearLayout p = new LinearLayout(this);
        p.setOrientation(LinearLayout.VERTICAL);
        p.setPadding(dp(14), dp(14), dp(14), dp(14));
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setColor(color(R.color.card_bg));
        bg.setStroke(dp(1), color(R.color.line));
        bg.setCornerRadius(dp(5));
        p.setBackground(bg);
        return p;
    }

    /** Keeps the CAN card small: the head shows the state and the counters; everything else opens on demand. */
    private void foldCanCard(Card card) {
        canMore = new LinearLayout(this);
        canMore.setOrientation(LinearLayout.VERTICAL);
        for (SwitchMaterial s : card.subSwitches) {
            card.body.removeView(s);
            canMore.addView(s);
        }
        canDiag = text("", 12, R.color.muted, false);
        canDiag.setTypeface(Typeface.MONOSPACE);
        canDiag.setTextIsSelectable(true);
        canMore.addView(canDiag, margin());

        LinearLayout tools = new LinearLayout(this);
        tools.setOrientation(LinearLayout.HORIZONTAL);
        tool(tools, "USB permission", v -> startService(new Intent(this, FabiaService.class).setAction(FabiaService.ACTION_ASK_USB)));
        tool(tools, "Exit DFU mode", v -> new Thread(() -> {
            String msg = new UsbWireFactory(this).leaveDfu();
            runOnUiThread(() -> android.widget.Toast.makeText(this, msg, android.widget.Toast.LENGTH_LONG).show());
        }, "leave-dfu").start());
        tool(tools, "Serial test", v -> startActivity(new Intent(this, SerialTestActivity.class)));
        canMore.addView(tools, margin());

        MaterialButton toggle = new MaterialButton(this, null, com.google.android.material.R.attr.borderlessButtonStyle);
        toggle.setTextColor(color(R.color.accent));
        toggle.setOnClickListener(v -> {
            canExpanded = !canExpanded;
            showCanMore(toggle);
            refresh();
        });
        card.body.addView(toggle, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        card.body.addView(canMore);
        showCanMore(toggle);
    }

    private void showCanMore(Button toggle) {
        toggle.setText(canExpanded ? "Hide options and tools  ▴" : "Options and tools  ▾");
        canMore.setVisibility(canExpanded ? View.VISIBLE : View.GONE);
    }

    private void tool(LinearLayout row, String label, View.OnClickListener onClick) {
        Button b = new MaterialButton(this);
        b.setText(label);
        b.setOnClickListener(onClick);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMarginStart(dp(4));
        lp.setMarginEnd(dp(4));
        row.addView(b, lp);
    }

    private Card addCard(LinearLayout root, String key, String title, String sub, int accent, boolean planned, String[]... subs) {
        Card card = new Card();
        card.key = key;
        MaterialCardView mc = new MaterialCardView(this);
        // as in wRight: a see-through fill over the background and a thin outline in the card's colour
        mc.setCardBackgroundColor(color(R.color.card_bg));
        mc.setStrokeColor(color(accent));
        mc.setStrokeWidth(dp(1));
        mc.setRadius(dp(5));
        mc.setCardElevation(0);

        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(14), dp(12), dp(14), dp(12));
        card.body = body;

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout names = new LinearLayout(this);
        names.setOrientation(LinearLayout.VERTICAL);
        names.addView(text(title, 17, R.color.text, true));
        names.addView(text(sub, 12, R.color.muted, false));
        top.addView(names, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        card.chip = text("", 11, R.color.muted, false);
        card.chip.setTypeface(Typeface.MONOSPACE);
        card.chip.setPadding(dp(8), dp(3), dp(8), dp(3));
        top.addView(card.chip);
        card.sw = new SwitchMaterial(this);
        card.sw.setContentDescription(title);
        top.addView(card.sw);
        body.addView(top);

        card.detail = text("", 12, R.color.muted, false);
        card.detail.setTypeface(Typeface.MONOSPACE);
        body.addView(card.detail);

        if (planned) {
            card.sw.setEnabled(false);
        } else {
            card.sw.setOnCheckedChangeListener((b, on) -> {
                if (!refreshing) mods.set(key, on);
            });
        }
        for (String[] s : subs) {
            SwitchMaterial ss = new SwitchMaterial(this);
            ss.setText(s[1]);
            ss.setTextSize(14);
            final String sk = s[0];
            ss.setOnCheckedChangeListener((b, on) -> {
                if (!refreshing) mods.set(sk, on);
            });
            body.addView(ss);
            card.subKeys.add(sk);
            card.subSwitches.add(ss);
        }
        mc.addView(body);
        root.addView(mc, margin());
        cards.add(card);
        return card;
    }

    // ------------------------------------------------------------------------------------------------------
    private String statusOf(Card c) {
        if (c.key.equals("auto")) return "planned";
        if (!mods.wanted(c.key)) return "off";
        String need = mods.blockedBy(c.key);
        if (need != null) return "needs " + need;
        switch (c.key) {
            case Modules.ZLINK: return hub.zlinkUp ? "connected" : "waiting";
            case Modules.OHU: return hub.ohuFrames > 0 && hub.ohuLastMs >= 0 && hub.ohuLastMs < 5000 ? "receiving" : "waiting";
            case Modules.MSESS: return hub.msessInfo.startsWith("playing") ? "playing" : hub.msessInfo.startsWith("needs") ? "needs access" : "listening";
            case Modules.CAN: return hub.canUp ? "connected" : hub.accOn ? "waiting" : "paused";
            case Modules.DISPLAY: return hub.displayLinked ? "linked" : "not linked";
            case Modules.BRIDGE: return hub.bridgeRunning ? hub.bridgeClients + " client(s)" : "not listening";
            case Modules.VEHICLE: return hub.vehicleClients + " app(s) connected";
            default: return "";
        }
    }

    private String detailOf(Card c) {
        switch (c.key) {
            case Modules.ZLINK: return hub.zlinkState + (hub.zlinkUp ? "  frames " + hub.zlinkFrames + "\n" + hub.navSummary : "");
            case Modules.CAN:
                if (!mods.wanted(c.key)) return "";
                return hub.canState + (hub.canUp ? "\nrx " + hub.canRx + "  tx " + hub.canTx + "  dropped " + hub.canDropped : "");
            case Modules.OHU: return hub.ohuInfo;
            case Modules.MSESS: return hub.msessInfo;
            case Modules.DISPLAY: return hub.displayState + (mods.effective(Modules.SPEED) ? "\n" + hub.speedInfo : "");
            case Modules.BRIDGE: return hub.bridgeState + (mods.effective(Modules.SEND) ? "\nSEND ARMED (resets to off when the service restarts)" : "");
            case Modules.VEHICLE: {
                de.wfabia.core.VehiclePipe.State s = hub.vehicle.current();
                return (s.valid ? "lights " + (s.lightsOn ? "on, dimmer " + s.level + " %" : "off") : "no illumination signal")
                    + (hub.vehicleInfo.isEmpty() ? "" : "\n" + hub.vehicleInfo);
            }
            default: return "";
        }
    }

    private void refresh() {
        refreshing = true;
        try {
            for (Card c : cards) {
                boolean planned = c.key.equals("auto");
                c.sw.setChecked(!planned && mods.wanted(c.key));
                c.chip.setText(statusOf(c));
                c.detail.setText(detailOf(c));
                c.detail.setVisibility(c.detail.getText().length() == 0 ? View.GONE : View.VISIBLE);
                boolean parentOn = mods.wanted(c.key);
                for (int i = 0; i < c.subKeys.size(); i++) {
                    String k = c.subKeys.get(i);
                    SwitchMaterial s = c.subSwitches.get(i);
                    s.setChecked(mods.wanted(k));
                    s.setEnabled(parentOn && mods.blockedBy(k) == null);
                }
            }
            // on only when the installed wRight really is allowed: a wRight signed with another key than the one that was allowed
            // is rejected, so the switch shows off and switching it on pins the installed certificate again
            if (wrightSwitch != null) wrightSwitch.setChecked(whitelist.isAllowed(getPackageManager(), VehicleWhitelist.WRIGHT));
            if (canExpanded) {
                String diag = "opened " + hub.canOpens + "x\n" + hub.txInfo + "\nusb: " + hub.usbInfo + (hub.usbEvents.isEmpty() ? "" : "  [" + hub.usbEvents + "]")
                    + "\nadapter: " + hub.adapterInfo + "\n" + hub.lastCan;
                // only on a change, so that a text selection survives the poll
                if (!diag.contentEquals(canDiag.getText())) canDiag.setText(diag);
            }
            refreshPreview();
        } finally {
            refreshing = false;
        }
    }

    /** the two rows: what the cluster shows, or, with no cluster linked, what it would show */
    private void refreshPreview() {
        String[] rows = hub.rows;
        maxidot.show(rows[0], rows[1]);
        String note;
        if (hub.displayLinked) note = hub.displayState;
        else if (!mods.wanted(Modules.DISPLAY)) note = "Preview only: the display module is off, so the cluster stays blank.";
        else if (mods.blockedBy(Modules.DISPLAY) != null) note = "Preview only: the display module needs " + mods.blockedBy(Modules.DISPLAY) + ", so the cluster stays blank.";
        else note = "Preview only, no cluster linked: " + hub.displayState;
        if (!note.equals(previewNote.getText().toString())) previewNote.setText(note);
    }
}
