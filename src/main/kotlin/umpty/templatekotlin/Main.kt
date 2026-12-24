package umpty.templatekotlin

import java.io.PrintStream
import kotlin.system.exitProcess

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
    val argument = arguments.firstOrNull() ?: "world"
    val answer =
        when {
            arguments.size > 1 -> null
            argument == "--help" || argument == "-h" -> USAGE
            argument == "--version" -> Program::class.java.`package`.implementationVersion ?: "development"
            argument.startsWith("-") -> null
            else -> greet(argument)
        }
    if (answer == null) {
        err.println("template-kotlin: unexpected argument ${arguments.last()}\n$USAGE")
        return 2
    }
    out.println(answer)
    return if (out.checkError()) 1 else 0
}
