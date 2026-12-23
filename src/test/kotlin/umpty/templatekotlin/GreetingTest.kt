package umpty.templatekotlin

import kotlin.test.Test
import kotlin.test.assertEquals

class GreetingTest {
    @Test
    fun `greets by name`() {
        assertEquals("hello, world", greet("world"))
    }
}
