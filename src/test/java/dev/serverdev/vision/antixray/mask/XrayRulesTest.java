package dev.serverdev.vision.antixray.mask;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class XrayRulesTest {
    @Test
    void visibleOreIsNeverHidden() {
        assertFalse(XrayRules.shouldHide(10, 70, 5, true));
    }

    @Test
    void surfaceBandStaysReal() {
        assertFalse(XrayRules.shouldHide(66, 70, 5, false));
        assertTrue(XrayRules.shouldHide(65, 70, 5, false));
        assertTrue(XrayRules.shouldHide(64, 70, 5, false));
    }

    @Test
    void deepOreIsHiddenWhenOccluded() {
        assertTrue(XrayRules.shouldHide(-20, 70, 5, false));
    }

    @Test
    void zeroLayersKeepsOnlyTheSurfaceBlockReal() {
        assertFalse(XrayRules.shouldHide(70, 70, 0, false));
        assertTrue(XrayRules.shouldHide(69, 70, 0, false));
        assertFalse(XrayRules.shouldHide(71, 70, 0, false));
    }

    @Test
    void visibleSurfaceOreStaysRealEvenWithZeroLayers() {
        assertFalse(XrayRules.shouldHide(70, 70, 0, true));
        assertFalse(XrayRules.shouldHide(10, 70, 0, true));
    }
}