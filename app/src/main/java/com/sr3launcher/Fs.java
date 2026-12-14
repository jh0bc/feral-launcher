package com.sr3launcher;

import android.content.pm.PackageManager;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.Method;

import rikka.shizuku.Shizuku;

/** Access to the game folder (Android/data) via Shizuku or root: reading, writing, and shell commands. */
final class Fs {
    private static final int REQ = 4711;
    private static Runnable onReady;
    private static String problem = "Initializing access to game files…";
    private static boolean listening;
    /** 0 - not checked yet, 1 - root granted, -1 - root unavailable or denied. */
    private static volatile int root = 0;
    private static volatile boolean rootChecking;

    private static final Shizuku.OnRequestPermissionResultListener PERM = new Shizuku.OnRequestPermissionResultListener() {
        @Override public void onRequestPermissionResult(int requestCode, int grantResult) {
            if (requestCode == REQ && grantResult == PackageManager.PERMISSION_GRANTED && onReady != null) onReady.run();
        }
    };
    private static final Shizuku.OnBinderReceivedListener BINDER = new Shizuku.OnBinderReceivedListener() {
        @Override public void onBinderReceived() {
            try { check(); } catch (Throwable ignored) { }
            if (ready() && onReady != null) onReady.run();
        }
    };

    static void init(Runnable ready) {
        onReady = ready;
        try {
            if (!listening) {
                Shizuku.addRequestPermissionResultListener(PERM);
                Shizuku.addBinderReceivedListener(BINDER);
                listening = true;
            }
            check();
        } catch (Throwable t) {
            problem = "Shizuku unavailable: " + t.getMessage();
        }
        if (!shizukuReady() && root == 0) tryRoot();
    }

    /** Whether root access (su) has already been granted to the launcher. */
    static boolean rootOk() { return root == 1; }

    static boolean rootChecking() { return rootChecking; }

    /** Re-check root (for example, after granting access in Magisk/KernelSU). */
    static void retryRoot() { if (root != 1) { root = 0; tryRoot(); } }

    private static void tryRoot() {
        if (rootChecking) return;
        rootChecking = true;
        new Thread(new Runnable() {
            @Override public void run() {
                int r = -1;
                try {
                    Process p = Runtime.getRuntime().exec(new String[] {"su", "-c", "id"});
                    p.getOutputStream().close();
                    String out = new String(drain(p.getInputStream()));
                    if (p.waitFor() == 0 && out.contains("uid=0")) r = 1;
                } catch (Throwable ignored) { }
                root = r;
                rootChecking = false;
                if (r == 1 && onReady != null) onReady.run();
                else if (onReady != null) onReady.run();
            }
        }, "root-check").start();
    }

    static void release() {
        try {
            if (listening) {
                Shizuku.removeRequestPermissionResultListener(PERM);
                Shizuku.removeBinderReceivedListener(BINDER);
                listening = false;
            }
        } catch (Throwable ignored) { }
    }

    /** Checks Shizuku and requests permission if needed. */
    private static void check() {
        if (!Shizuku.pingBinder()) {
            problem = "Shizuku is not running. Open Shizuku, start it, and return to the launcher.";
            return;
        }
        if (Shizuku.isPreV11()) {
            problem = "Shizuku version is too old.";
            return;
        }
        if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
            problem = "Allow launcher access in the Shizuku dialog (it just appeared).";
            if (!Shizuku.shouldShowRequestPermissionRationale()) Shizuku.requestPermission(REQ);
            else problem = "Access denied. Enable it for the launcher in the Shizuku app.";
            return;
        }
        problem = "";
    }

    /** Whether the Shizuku service is running. */
    static boolean running() {
        try { return Shizuku.pingBinder(); } catch (Throwable t) { return false; }
    }

    /** Shows the Shizuku permission prompt if the service is running and access isn't granted yet. */
    static void requestAccess() {
        try {
            if (Shizuku.pingBinder() && Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
                Shizuku.requestPermission(REQ);
            }
        } catch (Throwable ignored) { }
    }

    private static boolean shizukuReady() {
        try {
            return Shizuku.pingBinder() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED;
        } catch (Throwable t) {
            return false;
        }
    }

    static boolean ready() { return shizukuReady() || root == 1; }

    static String problem() {
        try { if (!ready()) check(); } catch (Throwable ignored) { }
        if (root == 1) return "";
        return problem.length() == 0 ? "No access to game files." : problem;
    }

    private static Process spawn(String[] cmd) throws Exception {
        if (!shizukuReady() && root == 1) {
            return Runtime.getRuntime().exec(new String[] {"su", "-c", cmd[cmd.length - 1]});
        }
        Method m = Shizuku.class.getDeclaredMethod("newProcess", String[].class, String[].class, String.class);
        m.setAccessible(true);
        return (Process) m.invoke(null, cmd, null, null);
    }

    private static byte[] drain(InputStream in) throws Exception {
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        byte[] b = new byte[16384];
        int n;
        while ((n = in.read(b)) > 0) bo.write(b, 0, n);
        return bo.toByteArray();
    }

    private static String q(String s) { return "'" + s.replace("'", "'\\''") + "'"; }

    /** Executes a command and returns exit code (or -1). */
    static int sh(String cmd) {
        if (!ready()) return -1;
        try {
            Process p = spawn(new String[] {"sh", "-c", cmd});
            p.getOutputStream().close();
            drain(p.getInputStream());
            return p.waitFor();
        } catch (Throwable t) {
            return -1;
        }
    }

    /** Executes a command as root (su) and returns stdout+stderr or null. Requires root. */
    static String suOut(String cmd) {
        if (root != 1) return null;
        try {
            Process p = Runtime.getRuntime().exec(new String[] {"su", "-c", "(" + cmd + ") 2>&1"});
            p.getOutputStream().close();
            byte[] d = drain(p.getInputStream());
            p.waitFor();
            return new String(d);
        } catch (Throwable t) {
            return null;
        }
    }

    /** Runs a root script in the background so it outlives the launcher. */
    static void suDetached(String script) {
        if (root != 1) return;
        try {
            Runtime.getRuntime().exec(new String[] {"su", "-c", "nohup sh -c " + q(script) + " >/dev/null 2>&1 &"});
        } catch (Throwable ignored) { }
    }

    static boolean exists(String path) {
        return sh("test -f " + q(path)) == 0;
    }

    static byte[] read(String path) {
        if (!ready()) return null;
        try {
            Process p = spawn(new String[] {"sh", "-c", "cat " + q(path)});
            p.getOutputStream().close();
            byte[] d = drain(p.getInputStream());
            int rc = p.waitFor();
            return rc == 0 && d.length > 0 ? d : null;
        } catch (Throwable t) {
            return null;
        }
    }

    /** Overwrites an existing file in place (preserves owner and permissions so the game can read it). */
    static boolean write(String path, byte[] data) {
        if (!ready()) return false;
        try {
            Process p = spawn(new String[] {"sh", "-c", "cat > " + q(path)});
            OutputStream o = p.getOutputStream();
            o.write(data);
            o.flush();
            o.close();
            drain(p.getInputStream());
            return p.waitFor() == 0;
        } catch (Throwable t) {
            return false;
        }
    }
}
