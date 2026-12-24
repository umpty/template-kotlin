package umpty.templatekotlin

import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.io.PrintStream
import java.lang.management.ManagementFactory
import kotlin.io.path.Path
import kotlin.io.path.pathString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MainTest {
    @Test
    fun `answers its arguments`() {
        assertEquals(Triple(0, "hello, umpty\n", ""), answer("umpty"))
        assertEquals(Triple(0, "development\n", ""), answer("--version"))
        assertEquals(Triple(0, "hello, -x\n", ""), answer("--", "-x"))
        assertEquals(0, answer("--help", "extra").first)
        for (option in listOf("--help", "-h")) {
            val (code, output) = answer(option)
            assertEquals(0, code)
            assertTrue(output.startsWith("usage: template-kotlin"))
        }
    }

    @Test
    fun `refuses wrong usage`() {
        for (arguments in listOf(arrayOf("--nope"), arrayOf("one", "two"))) {
            val (code, output, errors) = answer(*arguments)
            assertEquals(2, code)
            assertEquals("", output)
            assertTrue(errors.contains(": unexpected argument ${arguments.last()}\n"))
        }
    }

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

        assertEquals(1, PrintStream(closed).use { run(emptyList(), it, System.err) })
    }

    private fun answer(vararg arguments: String): Triple<Int, String, String> {
        val output = ByteArrayOutputStream()
        val errors = ByteArrayOutputStream()
        val code =
            PrintStream(output).use { out ->
                PrintStream(errors).use { err -> run(arguments.toList(), out, err) }
            }
        return Triple(code, output.toString().replace("\r\n", "\n"), errors.toString().replace("\r\n", "\n"))
    }

    // Starts the entry point in its own JVM, with the coverage agent of the test JVM so it is measured too.
    private fun mainCommand(): List<String> {
        val java = Path(System.getProperty("java.home"), "bin", "java").pathString
        val agents = ManagementFactory.getRuntimeMXBean().inputArguments.filter { it.startsWith("-javaagent:") }
        val classpath = System.getProperty("java.class.path")
        return listOf(java) + agents + listOf("-cp", classpath, "umpty.templatekotlin.MainKt")
    }
}
