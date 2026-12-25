package nick.crash;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Looks for well-known problems in a game log. It only reads; it never changes mods or game files. */
public final class CrashAnalyzer {
    public enum Cause {
        OUT_OF_MEMORY("java.lang.outofmemoryerror"),
        HEAP_TOO_LARGE("could not reserve enough space for", "invalid maximum heap size"),
        WRONG_JAVA("unsupportedclassversionerror", "compiled by a more recent version of the java runtime"),
        MISSING_DEPENDENCY("which is missing!", "missing or unsupported mandatory dependencies", "missingmodsexception"),
        DUPLICATE_MODS("duplicatemodsfoundexception", "found duplicate mods", "duplicate mods found"),
        INCOMPATIBLE_MODS("incompatible mods found", "incompatible mod set"),
        MIXIN_FAILURE("mixin apply failed", "mixintransformererror", "invalidinjectionexception", "mixinapplyerror"),
        GRAPHICS("failed to create the glfw window", "glfw error 65542", "glfw error 65543", "couldn't set pixel format");

        private final String[] signs;

        Cause(String... signs) {
            this.signs = signs;
        }
    }

    public static final class Finding {
        public final Cause cause;
        public final String evidence;

        Finding(Cause cause, String evidence) {
            this.cause = cause;
            this.evidence = evidence;
        }
    }

    private static final int MAX_BYTES = 512 * 1024;
    private static final int MAX_EVIDENCE = 200;

    private CrashAnalyzer() {}

    /** One finding per cause, in the order first seen in the log. */
    public static List<Finding> analyze(String log) {
        List<Finding> findings = new ArrayList<>();
        boolean[] seen = new boolean[Cause.values().length];
        for (String line : log.split("\n")) {
            String lower = line.toLowerCase(Locale.ROOT);
            for (Cause cause : Cause.values()) {
                if (seen[cause.ordinal()]) continue;
                for (String sign : cause.signs) {
                    if (lower.contains(sign)) {
                        String text = line.trim();
                        if (text.length() > MAX_EVIDENCE) text = text.substring(0, MAX_EVIDENCE) + "...";
                        findings.add(new Finding(cause, text));
                        seen[cause.ordinal()] = true;
                        break;
                    }
                }
            }
        }
        return findings;
    }

    /** Reads only the end of the file, so huge logs stay cheap. Returns an empty list if unreadable. */
    public static List<Finding> analyze(File file) {
        try (RandomAccessFile in = new RandomAccessFile(file, "r")) {
            long length = in.length();
            byte[] data = new byte[(int) Math.min(length, MAX_BYTES)];
            in.seek(length - data.length);
            in.readFully(data);
            return analyze(new String(data, StandardCharsets.UTF_8));
        } catch (IOException e) {
            return new ArrayList<>();
        }
    }
}
