package umpty.templatekotlin

import java.io.PrintStream
import kotlin.system.exitProcess

private const val NAME: String = "template-kotlin"
private const val USAGE: String =
    """usage: template-kotlin [--help] [--version] [name]

exit codes: 0 done, 1 failed, 2 wrong usage
example: template-kotlin world"""

private object Program

/** Greets the name in [arguments] and exits with 0, with 1 when it could not be written and with 2 on wrong usage. */
public fun main(arguments: Array<String>) {
    exitProcess(run(arguments.toList(), System.out, System.err))
}

internal fun run(
    arguments: List<String>,
    out: PrintStream,
    err: PrintStream,
): Int {
    val options = arguments.takeWhile { it != "--" }
    val names = options.filterNot { it.startsWith("-") } + arguments.drop(options.size + 1)
    val known = options.firstOrNull { it.startsWith("-") }
    val wrong = if (known == null) names.getOrNull(1) else known.takeIf { it !in setOf("--help", "-h", "--version") }
    if (wrong != null) {
        err.println("$NAME: unexpected argument $wrong\n$USAGE")
        return 2
    }
    val answer =
        when (known) {
            null -> greet(names.firstOrNull() ?: "world")
            "--version" -> Program::class.java.`package`.implementationVersion ?: "development"
            else -> USAGE
        }
    out.println(answer)
    return if (out.checkError()) 1 else 0
}
