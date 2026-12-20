package dev.serverdev.vision.antixray.mask;

/**
 * Deterministic weighted block picker, modelled after Orebfuscator's random block lists.
 *
 * <p>The pick is derived from a stable hash of the block position (or of a chunk layer when
 * layer obfuscation is enabled), so a chunk resent to a player always contains the same decoy
 * blocks. A truly random choice per packet would make hidden ores flicker between resends.</p>
 */
public final class ReplacementPicker {
    private final int[] states;
    private final int[] cumulative;
    private final int totalWeight;

    public ReplacementPicker(int[] states, int[] weights) {
        if (states == null || weights == null || states.length == 0 || states.length != weights.length) {
            throw new IllegalArgumentException("states and weights must be non-empty and of equal length");
        }
        this.states = states.clone();
        this.cumulative = new int[weights.length];
        int sum = 0;
        for (int i = 0; i < weights.length; i++) {
            if (weights[i] <= 0) {
                throw new IllegalArgumentException("weight must be positive at index " + i);
            }
            sum = Math.addExact(sum, weights[i]);
            cumulative[i] = sum;
        }
        this.totalWeight = sum;
    }

    public int totalWeight() {
        return totalWeight;
    }

    public int size() {
        return states.length;
    }

    public int stateAt(int index) {
        return states[index];
    }

    /** Picks a state id for the given stable hash. */
    public int pick(long hash) {
        int target = (int) Long.remainderUnsigned(hash, totalWeight);
        int lo = 0;
        int hi = cumulative.length - 1;
        while (lo < hi) {
            int mid = (lo + hi) >>> 1;
            if (cumulative[mid] > target) {
                hi = mid;
            } else {
                lo = mid + 1;
            }
        }
        return states[lo];
    }

    /** Stable per-block hash (coordinates + world salt). */
    public static long hashBlock(int x, int y, int z, long salt) {
        long h = mix(salt ^ 0xA0761D6478BD642FL);
        h = mix(h ^ ((long) x * 0x9E3779B97F4A7C15L));
        h = mix(h ^ ((long) y * 0xC2B2AE3D27D4EB4FL));
        return mix(h ^ ((long) z * 0x165667B19E3779F9L));
    }

    /** Stable per-chunk-layer hash: every block of the same Y layer in a chunk picks the same decoy. */
    public static long hashLayer(int chunkX, int y, int chunkZ, long salt) {
        return hashBlock(chunkX, y, chunkZ, salt ^ 0xD6E8FEB86659FD93L);
    }

    private static long mix(long value) {
        long z = value + 0x9E3779B97F4A7C15L;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }
}
