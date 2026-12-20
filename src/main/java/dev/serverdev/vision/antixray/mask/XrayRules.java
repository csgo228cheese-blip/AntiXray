package dev.serverdev.vision.antixray.mask;

/**
 * Pure decision rule for one ore block.
 */
public final class XrayRules {
    private XrayRules() {
    }

    /**
     * @param worldY       ore block Y
     * @param surfaceY     highest landscape block of the column (water/leaves/logs excluded)
     * @param surfaceLayers protected band height; 0 keeps only the surface block itself real
     * @param visible      AntiCore visibility snapshot (the player can see the block)
     */
    public static boolean shouldHide(int worldY, int surfaceY, int surfaceLayers, boolean visible) {
        if (visible) {
            return false;
        }
        int protectedLayers = Math.max(0, surfaceLayers - 1);
        return worldY < surfaceY - protectedLayers;
    }
}