package umpty.templatekotlin

import java.io.OutputStream
import java.io.PrintStream
import java.lang.management.ManagementFactory
import kotlin.io.path.Path
import kotlin.io.path.pathString
import kotlin.test.Test
import kotlin.test.assertEquals

class MainTest {
    @Test
    fun `prints the greeting`() {
        val process = ProcessBuilder(mainCommand()).redirectErrorStream(true).start()
        val output = process.inputReader().readText()

        assertEquals(0, process.waitFor())
        assertEquals("hello, world" + System.lineSeparator(), output)
    }

    @Test
    fun `reports output that could not be written`() {
        val closed = OutputStream.nullOutputStream().apply { close() }

        assertEquals(1, PrintStream(closed).use(::run))
    }

    // Starts the entry point in its own JVM, with the coverage agent of the test JVM so it is measured too.
    private fun mainCommand(): List<String> {
        val java = Path(System.getProperty("java.home"), "bin", "java").pathString
        val agents = ManagementFactory.getRuntimeMXBean().inputArguments.filter { it.startsWith("-javaagent:") }
        val classpath = System.getProperty("java.class.path")
        return listOf(java) + agents + listOf("-cp", classpath, "umpty.templatekotlin.MainKt")
    }
}
