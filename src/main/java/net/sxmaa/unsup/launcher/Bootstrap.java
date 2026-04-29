package net.sxmaa.unsup.launcher;

import java.io.File;
import java.io.FileInputStream;
import java.lang.instrument.Instrumentation;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.util.jar.JarFile;

public class Bootstrap {

    public static void premain(String arg, Instrumentation inst)
        throws Exception {
        applyPendingUpdate();
        loadAndRunUnsup(arg, inst);
    }

    private static void applyPendingUpdate() throws Exception {
        File self = resolveUnsupJar();
        File newJar = new File(self.getParentFile(), "unsup.jar.new");
        if (!newJar.exists()) {
            System.out.println("[unsup-launcher] unsup.jar.new does not exist; skipping update");
            return;
        }

        // skip if the files are identical
        if (self.exists() && sha256(self).equals(sha256(newJar))) {
            System.out.println("[unsup-launcher] unsup.jar.new matches current jar; skipping update");
            newJar.delete();
            return;
        }

        File oldJar = new File(self.getParentFile(), "unsup.jar.old");
        // clean up any leftover .old from a previous run
        oldJar.delete();

        // rename current → .old
        if (self.exists() && !self.renameTo(oldJar)) {
            System.err.println("[unsup-launcher] Failed to rename unsup.jar to unsup.jar.old; skipping update");
            return;
        }

        // copy .new → current (preserving .new so unsup can verify it was delivered)
        try {
            Files.copy(newJar.toPath(), self.toPath(), StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception e) {
            // roll back
            if (oldJar.exists()) oldJar.renameTo(self);
            System.err.println("[unsup-launcher] Failed to copy unsup.jar.new to unsup.jar; rolled back: " + e.getMessage());
            return;
        }

        oldJar.delete();
        newJar.delete();
        System.out.println("[unsup-launcher] Applied pending unsup update!");
    }

    private static String sha256(File f) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        try (FileInputStream in = new FileInputStream(f)) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) != -1) digest.update(buf, 0, n);
        }
        StringBuilder sb = new StringBuilder();
        for (byte b : digest.digest()) sb.append(String.format("%02x", b));
        return sb.toString();
    }

    private static void loadAndRunUnsup(String arg, Instrumentation inst)
        throws Exception {
        File unsupJar = resolveUnsupJar();
        if (!unsupJar.exists()) {
            System.err.println("[unsup-launcher] unsup.jar not found at: " + unsupJar.getAbsolutePath());
            return;
        }
        inst.appendToSystemClassLoaderSearch(new JarFile(unsupJar));
        Class<?> bootstrap = Class.forName(
            "com.unascribed.sup.agent.Bootstrap",
            true,
            ClassLoader.getSystemClassLoader()
        );
        Method premain = bootstrap.getMethod("premain", String.class);
        premain.invoke(null, arg);
    }

    private static File resolveUnsupJar() {
        // unsup.jar lives next to unsup-launcher.jar (i.e. in the working directory)
        return new File("unsup.jar");
    }
}
