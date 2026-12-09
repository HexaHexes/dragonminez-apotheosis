package org.bitwisemadness.dragonminezapotheosis.stats;

//? if forge {
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

/**
 * Pins the writer's pure seams (issue #8): the quest-copy guard tags
 * and the LORE bridge's ruled fallback (the lore lookup API is absent
 * in this environment, exactly like a pack where the follow-up has not
 * shipped yet).
 */
class BossStatWriterTest {

    private static final List<Double> DEFAULT_TRIPLE =
            List.of(225.0, 11.0, 20.0);

    @Test
    void anyQuestTagMarksTheEntityAsACopy() {
        assertTrue(BossStatWriter.isQuestCopy(questTag("dmz_quest_key")));
        assertTrue(BossStatWriter.isQuestCopy(questTag("dmz_saga_id")));
        assertTrue(BossStatWriter.isQuestCopy(
                questTag("dmz_quest_objective_index")));
        assertFalse(BossStatWriter.isQuestCopy(new CompoundTag()),
                "a plain entity is not a quest copy");
        CompoundTag other = new CompoundTag();
        other.putString("apoth.boss", "x");
        assertFalse(BossStatWriter.isQuestCopy(other),
                "unrelated tags do not trigger the skip");
    }

    @Test
    void theLoreBridgeFallsBackToDefaultWhenTheApiIsAbsent() {
        assertEquals(DEFAULT_TRIPLE,
                LoreBossStats.resolve("dmzsparking:saga_jiren_fp",
                        DEFAULT_TRIPLE),
                "no lore mod / no API = the ruled DEFAULT fallback");
    }

    private static CompoundTag questTag(String key) {
        CompoundTag tag = new CompoundTag();
        tag.putString(key, "quest");
        return tag;
    }
}
//?}
