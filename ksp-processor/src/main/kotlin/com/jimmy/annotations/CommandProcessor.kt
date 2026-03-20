package com.jimmy.annotations

import com.google.devtools.ksp.processing.*
import com.google.devtools.ksp.symbol.KSAnnotated
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSFunctionDeclaration

class CommandProcessor(
    private val codeGenerator: CodeGenerator,
    private val logger: KSPLogger
) : SymbolProcessor {

    override fun process(resolver: Resolver): List<KSAnnotated> {

        val symbols = resolver
            .getSymbolsWithAnnotation(SlashCommand::class.qualifiedName!!)
            .filterIsInstance<KSClassDeclaration>()

        val buttonSymbols = resolver
            .getSymbolsWithAnnotation(ButtonHandler::class.qualifiedName!!)
            .filterIsInstance<KSFunctionDeclaration>()

        if (!symbols.iterator().hasNext()) {
            logger.info("empty list, no commands found")
            return emptyList()
        }

        val file = codeGenerator.createNewFile(
            Dependencies(false),
            "generated",
            "GeneratedCommands"
        )

        file.bufferedWriter().use { writer ->
            writer.appendLine("package generated")
            writer.appendLine()
            writer.appendLine("import com.jimmy.commands.CommandModule")
            writer.appendLine()
            writer.appendLine("object GeneratedCommands {")
            writer.appendLine("    val bySlashName: Map<String, CommandModule> = mapOf(")

            val usedKeys = mutableSetOf<String>()
            symbols.forEach { clazz ->
                val name = clazz.qualifiedName!!.asString()
                val root = clazz.superTypes.first().resolve().declaration.simpleName.asString().lowercase()
                    .removePrefix("base").removeSuffix("command")
                val sub = clazz.simpleName.asString().lowercase()
                val key = "$root:$sub"
                if (!usedKeys.add(key)) throw IllegalStateException("Duplicate key Detected : [$key]")
                writer.appendLine("        \"$key\" to $name(),")
            }

            val usedButtonKeys = mutableSetOf<String>()
            buttonSymbols.forEach { clazz ->

            }

            writer.appendLine("    )")
            writer.appendLine("}")
        }

        return emptyList()
    }
}