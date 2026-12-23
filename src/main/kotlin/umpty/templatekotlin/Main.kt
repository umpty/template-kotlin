package umpty.templatekotlin

import java.io.PrintStream
import kotlin.system.exitProcess

/** Prints the greeting and exits with 0, or with 1 when it could not be written. */
public fun main() {
    exitProcess(run(System.out))
}

internal fun run(out: PrintStream): Int {
    out.println(greet("world"))
    return if (out.checkError()) 1 else 0
}
