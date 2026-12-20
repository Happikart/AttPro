package com.attendancepro.app;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.webkit.*;
import android.widget.*;
import android.Manifest;
import androidx.core.app.ActivityCompat;
import java.net.*;

/**
 * Attendance Pro — one app for both roles.
 * First launch: pick Staff or Supervisor. Then it auto-discovers the shop
 * server over Wi-Fi (UDP broadcast to the server's discovery port) and loads
 * the right screen. Falls back to manual IP entry if not found.
 */
public class MainActivity extends Activity {
    private WebView web;
    private ValueCallback<Uri[]> filePath;
    private SharedPreferences prefs;
    private static final int FILE_REQ = 1;
    private static final int DISCOVERY_PORT = 41234;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("ap", MODE_PRIVATE);
        ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, 9);
        String role = prefs.getString("role", null);
        if (role == null) showRolePicker(); else startDiscovery(role);
    }

    private LinearLayout column() {
        LinearLayout ll = new LinearLayout(this);
        ll.setOrientation(LinearLayout.VERTICAL);
        ll.setGravity(Gravity.CENTER);
        ll.setPadding(60, 120, 60, 60);
        return ll;
    }

    private void showRolePicker() {
        LinearLayout ll = column();
        TextView t = new TextView(this); t.setText("Set this device's role"); t.setTextSize(22);
        t.setPadding(0, 0, 0, 40); t.setGravity(Gravity.CENTER);
        Button staff = new Button(this); staff.setText("STAFF  (mark attendance)");
        Button sup = new Button(this); sup.setText("SUPERVISOR  (monitor)");
        ll.addView(t); ll.addView(staff); ll.addView(sup);
        setContentView(ll);
        staff.setOnClickListener(v -> { prefs.edit().putString("role", "staff").apply(); startDiscovery("staff"); });
        sup.setOnClickListener(v -> { prefs.edit().putString("role", "supervisor").apply(); startDiscovery("supervisor"); });
    }

    private void info(String msg) {
        LinearLayout ll = column();
        TextView t = new TextView(this); t.setText(msg); t.setTextSize(18); t.setGravity(Gravity.CENTER);
        ll.addView(t); setContentView(ll);
    }

    private void startDiscovery(final String role) {
        info("Searching for the Attendance server on Wi-Fi…");
        new Thread(() -> {
            final String base = discover();
            runOnUiThread(() -> { if (base != null) loadApp(base, role); else manualEntry(role); });
        }).start();
    }

    private String discover() {
        try (DatagramSocket ds = new DatagramSocket()) {
            ds.setBroadcast(true);
            ds.setSoTimeout(4000);
            byte[] msg = "ATTENDANCEPRO_DISCOVER".getBytes();
            ds.send(new DatagramPacket(msg, msg.length, InetAddress.getByName("255.255.255.255"), DISCOVERY_PORT));
            byte[] buf = new byte[512];
            DatagramPacket resp = new DatagramPacket(buf, buf.length);
            ds.receive(resp); // throws on timeout
            String ip = resp.getAddress().getHostAddress();
            String json = new String(resp.getData(), 0, resp.getLength());
            int port = 4000;
            try { port = Integer.parseInt(json.replaceAll(".*\"port\"\\s*:\\s*(\\d+).*", "$1")); } catch (Exception e) {}
            prefs.edit().putString("ip", ip).putInt("port", port).apply();
            return "http://" + ip + ":" + port;
        } catch (Exception e) { return null; }
    }

    private void manualEntry(final String role) {
        LinearLayout ll = column();
        TextView t = new TextView(this); t.setText("Server not found automatically.\nEnter the shop PC's IP:");
        t.setTextSize(16); t.setGravity(Gravity.CENTER);
        final EditText ip = new EditText(this); ip.setText(prefs.getString("ip", "192.168.1.8"));
        ip.setGravity(Gravity.CENTER);
        Button retry = new Button(this); retry.setText("Search again");
        Button go = new Button(this); go.setText("Connect");
        ll.addView(t); ll.addView(ip); ll.addView(go); ll.addView(retry);
        setContentView(ll);
        go.setOnClickListener(v -> {
            String a = ip.getText().toString().trim();
            prefs.edit().putString("ip", a).apply();
            loadApp("http://" + a + ":" + prefs.getInt("port", 4000), role);
        });
        retry.setOnClickListener(v -> startDiscovery(role));
    }

    @SuppressWarnings("SetJavaScriptEnabled")
    private void loadApp(String base, String role) {
        String url = base + (role.equals("supervisor") ? "/index.html?view=monitor" : "/kiosk.html");
        web = new WebView(this);
        setContentView(web);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        web.setWebViewClient(new WebViewClient());
        web.setWebChromeClient(new WebChromeClient() {
            @Override public void onPermissionRequest(PermissionRequest r) { r.grant(r.getResources()); }
            @Override public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
                filePath = cb;
                try { startActivityForResult(p.createIntent(), FILE_REQ); }
                catch (Exception e) { filePath = null; return false; }
                return true;
            }
        });
        web.loadUrl(url);
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        if (req == FILE_REQ && filePath != null) {
            filePath.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(res, data));
            filePath = null;
        } else super.onActivityResult(req, res, data);
    }

    @Override public void onBackPressed() {
        if (web != null && web.canGoBack()) web.goBack(); else super.onBackPressed();
    }
}
