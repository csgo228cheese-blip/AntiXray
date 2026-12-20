package dev.serverdev.vision.antixray.mask;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ReplacementPickerTest {
    @Test
    void pickIsDeterministicAndRespectsCumulativeWeights() {
        ReplacementPicker picker = new ReplacementPicker(new int[]{10, 20, 30}, new int[]{1, 3, 2});
        assertEquals(6, picker.totalWeight());
        assertEquals(3, picker.size());
        // Boundaries: target 0 -> state 10, targets 1..3 -> 20, targets 4..5 -> 30.
        assertEquals(10, picker.pick(0));
        assertEquals(20, picker.pick(1));
        assertEquals(20, picker.pick(3));
        assertEquals(30, picker.pick(4));
        assertEquals(30, picker.pick(5));
        // same hash always gives the same block (stable across chunk resends)
        long h = ReplacementPicker.hashBlock(123, 45, -67, 99L);
        assertEquals(picker.pick(h), picker.pick(ReplacementPicker.hashBlock(123, 45, -67, 99L)));
    }

    @Test
    void distributionFollowsWeights() {
        ReplacementPicker picker = new ReplacementPicker(new int[]{1, 2}, new int[]{2, 3});
        int first = 0;
        int second = 0;
        for (int x = 0; x < 100; x++) {
            int state = picker.pick(ReplacementPicker.hashBlock(x, 64, 0, 1L));
            if (state == 1) first++;
            else if (state == 2) second++;
            else fail("unexpected state " + state);
        }
        assertEquals(100, first + second);
        assertTrue(first > 25 && first < 55, "2/5 weight should be roughly 40%, got " + first);
        assertTrue(second > 45 && second < 75, "3/5 weight should be roughly 60%, got " + second);
    }

    @Test
    void layerHashIsConstantAcrossTheWholeLayer() {
        long a = ReplacementPicker.hashLayer(5, 64, -3, 7L);
        long b = ReplacementPicker.hashLayer(5, 64, -3, 7L);
        long otherY = ReplacementPicker.hashLayer(5, 65, -3, 7L);
        long otherChunk = ReplacementPicker.hashLayer(6, 64, -3, 7L);
        assertEquals(a, b);
        assertNotEquals(a, otherY);
        assertNotEquals(a, otherChunk);
    }

    @Test
    void invalidInputIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new ReplacementPicker(new int[0], new int[0]));
        assertThrows(IllegalArgumentException.class, () -> new ReplacementPicker(new int[]{1, 2}, new int[]{1}));
        assertThrows(IllegalArgumentException.class, () -> new ReplacementPicker(new int[]{1}, new int[]{0}));
        assertThrows(IllegalArgumentException.class, () -> new ReplacementPicker(new int[]{1, 2}, new int[]{-1, 2}));
    }
}
