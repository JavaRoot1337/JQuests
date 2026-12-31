package ru.javaroot.jquests.update;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class VersionComparatorTest {

    @Test
    void comparesSemverAndPrefixes() {
        assertEquals(0, VersionComparator.compare("1.0.0", "v1.0.0"));
        assertEquals(0, VersionComparator.compare("1.2", "1.2.0"));
        assertTrue(VersionComparator.isNewer("1.0.1", "1.0.0"));
        assertTrue(VersionComparator.isNewer("v1.10.0", "1.2.9"));
        assertFalse(VersionComparator.isNewer("1.0.0", "1.0.0"));
        assertFalse(VersionComparator.isNewer("0.9.9", "1.0.0"));
    }

    @Test
    void handlesPrereleaseAndBuildMetadata() {
        assertTrue(VersionComparator.isNewer("1.0.0", "1.0.0-beta.1"));
        assertTrue(VersionComparator.isNewer("1.0.0-beta.2", "1.0.0-beta.1"));
        assertTrue(VersionComparator.isNewer("1.0.0-rc.1", "1.0.0-beta.9"));
        assertEquals(0, VersionComparator.compare("1.0.0+build.12", "v1.0.0"));
    }
}
