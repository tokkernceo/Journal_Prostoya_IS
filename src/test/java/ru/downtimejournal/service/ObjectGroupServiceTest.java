package ru.downtimejournal.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.downtimejournal.storage.JsonObjectGroupStorage;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;

class ObjectGroupServiceTest {
    @TempDir Path temp;

    private ObjectGroupService service() {
        return new ObjectGroupService(new JsonObjectGroupStorage(temp.resolve("groups.json")));
    }

    @Test void trimsGroupNamesAndRejectsDuplicatesIgnoringCase() {
        ObjectGroupService groups = service();
        groups.add("  ГИС  ");
        assertEquals("ГИС", groups.all().get(0));
        assertThrows(IllegalArgumentException.class, () -> groups.add("гис"));
    }

    @Test void renameRejectsExistingGroupName() {
        ObjectGroupService groups = service();
        groups.add("ГИС");
        groups.add("ЛВС");
        assertThrows(IllegalArgumentException.class, () -> groups.rename("ЛВС", "гис"));
        assertEquals(2, groups.all().size());
    }

    @Test void cannotDeleteLastGroupAndCanReloadChanges() {
        ObjectGroupService groups = service();
        groups.add("ГИС");
        assertThrows(IllegalArgumentException.class, () -> groups.delete("ГИС"));
        groups.add("ЛВС");
        groups.delete("ЛВС");
        assertEquals(java.util.List.of("ГИС"), service().all());
    }
}
