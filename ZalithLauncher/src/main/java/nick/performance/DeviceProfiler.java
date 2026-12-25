package nick.performance;

/** Picks safe default settings from device specs. No Android imports, so it can be tested on any JVM. */
public final class DeviceProfiler {
    public enum Profile { LOW_END, BALANCED, HIGH_PERFORMANCE }

    public static final class Settings {
        public final Profile profile;
        public final int heapMb;
        public final int renderScalePercent;
        public final boolean uiAnimations;

        Settings(Profile profile, int heapMb, int renderScalePercent, boolean uiAnimations) {
            this.profile = profile;
            this.heapMb = heapMb;
            this.renderScalePercent = renderScalePercent;
            this.uiAnimations = uiAnimations;
        }
    }

    private static final int MIN_HEAP_MB = 512;

    private DeviceProfiler() {}

    /** totalRamMb is what Android reports, which is lower than the advertised size. */
    public static Profile detect(int totalRamMb, int cpuCores, boolean is64Bit) {
        if (!is64Bit || totalRamMb < 4608 || cpuCores < 6) return Profile.LOW_END;
        if (totalRamMb >= 10240 && cpuCores >= 8) return Profile.HIGH_PERFORMANCE;
        return Profile.BALANCED;
    }

    /**
     * @param override the user's chosen profile, or null for automatic
     * @param availableRamMb free RAM right now
     */
    public static Settings recommend(int totalRamMb, int availableRamMb, int cpuCores,
                                     boolean is64Bit, Profile override) {
        if (totalRamMb <= 0 || availableRamMb < 0 || cpuCores <= 0) {
            throw new IllegalArgumentException("Invalid device specs");
        }
        Profile p = override != null ? override : detect(totalRamMb, cpuCores, is64Bit);
        int share, cap, scale;
        switch (p) {
            case LOW_END:  share = 35; cap = 1536; scale = 70;  break;
            case BALANCED: share = 40; cap = 3072; scale = 85;  break;
            default:       share = 40; cap = 4096; scale = 100; break;
        }
        int heap = Math.min((int) ((long) totalRamMb * share / 100), cap);
        // Leave room for Android and native memory: at most 75% of what is free now.
        heap = Math.min(heap, (int) ((long) availableRamMb * 75 / 100));
        if (!is64Bit) heap = Math.min(heap, 1024); // 32-bit address space is limited
        heap = Math.max(MIN_HEAP_MB, heap / 64 * 64);
        return new Settings(p, heap, scale, p != Profile.LOW_END);
    }
}
