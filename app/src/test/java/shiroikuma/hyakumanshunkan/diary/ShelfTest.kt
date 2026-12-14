package shiroikuma.hyakumanshunkan.diary

import org.junit.Assert.assertEquals
import org.junit.Test

class ShelfTest {
    @Test fun withoutAnOrderByHandTheBooksStandAsTheyDo() {
        assertEquals(listOf("all", "today", "j9"), ShelfOrder.arrange(listOf("all", "today", "j9"), emptyList()))
    }

    @Test fun theOrderByHandIsKeptAndABookThatIsGoneLeavesNoGap() {
        assertEquals(listOf("j9", "all", "today"), ShelfOrder.arrange(listOf("all", "today", "j9"), listOf("j9", "b4", "all", "today")))
    }

    @Test fun aNewBookStandsBehindTheOneItFollowsByItself() {
        // "j12" is new and follows "b1" by itself; "n3" is new and first.
        assertEquals(listOf("n3", "j9", "b1", "j12", "all"), ShelfOrder.arrange(listOf("n3", "all", "b1", "j12", "j9"), listOf("j9", "b1", "all")))
        // Two new ones in a row keep their own order.
        assertEquals(listOf("b1", "j12", "j11", "all"), ShelfOrder.arrange(listOf("all", "b1", "j12", "j11"), listOf("b1", "all")))
    }

    @Test fun moving() {
        assertEquals(listOf("b", "c", "a", "d"), ShelfOrder.moved(listOf("a", "b", "c", "d"), 0, 2))
        assertEquals(listOf("d", "a", "b", "c"), ShelfOrder.moved(listOf("a", "b", "c", "d"), 3, 0))
        assertEquals(listOf("a", "b", "c", "d"), ShelfOrder.moved(listOf("a", "b", "c", "d"), 1, 1))
        assertEquals(listOf("a", "c", "d", "b"), ShelfOrder.moved(listOf("a", "b", "c", "d"), 1, 9))
    }
}
