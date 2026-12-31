package ru.javaroot.jquests.service;

import org.junit.jupiter.api.Test;
import ru.javaroot.jquests.model.Quest;
import ru.javaroot.jquests.model.QuestType;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class TestModeServiceTest {

    @Test
    void requiresExplicitStartBeforeCompletingTestQuest() {
        TestModeService service = new TestModeService();
        UUID id = UUID.randomUUID();
        Quest eat = service.questOfType(QuestType.EAT);
        Quest mine = service.questOfType(QuestType.MINE);

        service.enable(id);
        assertFalse(service.isActive(id));
        assertFalse(service.isActiveQuest(id, eat.id()));

        service.setActiveQuest(id, eat.id());
        assertTrue(service.isActive(id));
        assertTrue(service.isActiveQuest(id, eat.id()));
        assertFalse(service.isActiveQuest(id, mine.id()));

        assertTrue(service.markCompleted(id, eat.id()));
        assertFalse(service.isActive(id));
        assertTrue(service.isCompleted(id, eat.id()));
        assertEquals(1, service.completedCount(id));

        service.reset(id);
        assertEquals(0, service.completedCount(id));
        assertFalse(service.isCompleted(id, eat.id()));
    }
}
