package ru.javaroot.jquests.model;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class RewardMetaTest {

    @Test
    void roundTripsFireworkAndEnchantMetaThroughJson() {
        RewardMeta fw = new RewardMeta(1, true, Map.of(), "");
        RewardMeta fwParsed = RewardMeta.fromJson(fw.toJson());
        assertEquals(1, fwParsed.fireworkPower());
        assertTrue(fwParsed.noExplosion());

        RewardMeta book = new RewardMeta(0, false, Map.of("MENDING", 1, "UNBREAKING", 3), "&6Книга");
        RewardMeta bookParsed = RewardMeta.fromJson(book.toJson());
        assertEquals(1, bookParsed.storedEnchants().get("MENDING"));
        assertEquals(3, bookParsed.storedEnchants().get("UNBREAKING"));
        assertEquals("&6Книга", bookParsed.customName());

        assertTrue(RewardMeta.fromJson("{}").isEmpty());
        assertTrue(RewardMeta.fromJson("").isEmpty());
    }
}
