package com.jimmy.annotations

import com.google.devtools.ksp.buildApiFeatures
import com.google.devtools.ksp.containingFile
import com.google.devtools.ksp.processing.*
import com.google.devtools.ksp.symbol.KSAnnotated
import com.google.devtools.ksp.symbol.KSAnnotation
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSFunctionDeclaration
import com.google.devtools.ksp.validate

class CommandProcessor(
    private val codeGenerator: CodeGenerator,
    private val logger: KSPLogger
) : SymbolProcessor {

    private data class CommandMeta(
        val key: String,
        val root: String,
        val sub: String,
        val category: String,
        val description: String,
        val varName: String,
        val qualifiedName: String,
        val roles: List<String>,
        val channels: List<String>,
        val autoDefer: Boolean,
        val autoDeferEphemeral: Boolean,
        val cooldownSeconds: Long,
        val cooldownType: String
    )

    private var generated = false

    override fun process(resolver: Resolver): List<KSAnnotated> {

        if (generated) return emptyList()

        val slashSymbols = resolver
            .getSymbolsWithAnnotation(SlashCommand::class.qualifiedName!!)
            .filterIsInstance<KSClassDeclaration>()
            .toList()

        val buttonSymbols = resolver
            .getSymbolsWithAnnotation(ButtonHandler::class.qualifiedName!!)
            .filterIsInstance<KSFunctionDeclaration>()
            .toList()

        val modalSymbols = resolver
            .getSymbolsWithAnnotation(ModalHandler::class.qualifiedName!!)
            .filterIsInstance<KSFunctionDeclaration>()
            .toList()

        val reactionSymbols = resolver
            .getSymbolsWithAnnotation(ReactionHandler::class.qualifiedName!!)
            .filterIsInstance<KSFunctionDeclaration>()
            .toList()

        val allSymbols = buildList<KSAnnotated> {
            addAll(slashSymbols)
            addAll(buttonSymbols)
            addAll(modalSymbols)
            addAll(reactionSymbols)
        }

        val invalidSymbols = allSymbols.filterNot {
            it.validate(
                apiFeatures = buildApiFeatures {
                    enableBackingFields = false
                    enableContextParameters = false
                }
            )
        }

        if (invalidSymbols.isNotEmpty()) {
            logger.info("Deferring ${invalidSymbols.size} unresolved symbols")
            return invalidSymbols
        }

        if (allSymbols.isEmpty()) {
            logger.info("No annotated symbols found")
            return emptyList()
        }

        logger.info("Found ${slashSymbols.size} slash commands: ${slashSymbols.joinToString { it.simpleName.asString() }}")

        val sources = allSymbols
            .mapNotNull { it.containingFile }
            .distinct()
            .toTypedArray()

        val file = codeGenerator.createNewFile(
            Dependencies(true,*sources),
            "generated",
            "GeneratedCommands"
        )

        file.bufferedWriter().use { writer ->
            writer.appendLine("package generated")
            writer.appendLine()
            writer.appendLine("import com.jimmy.commands.CommandModule")
            writer.appendLine("import com.jimmy.commands.ButtonContext")
            writer.appendLine("import com.jimmy.commands.ModalContext")
            writer.appendLine("import com.jimmy.commands.ReactionContext")
            writer.appendLine("import com.jimmy.annotations.CommandDescriptor")
            writer.appendLine("import com.jimmy.annotations.CooldownType")
            writer.appendLine()
            writer.appendLine("object GeneratedCommands {")

            val usedKeys = mutableSetOf<String>()
            val commands = mutableListOf<CommandMeta>()
            val classToVarName = mutableMapOf<String, String>()

            slashSymbols.forEach { clazz ->
                val qualifiedName = clazz.qualifiedName!!.asString()
                val slashAnnotation = clazz.findAnnotation(SlashCommand::class.simpleName!!)

                val rootArg = slashAnnotation?.getArgumentValue<String>("root")
                val subArg = slashAnnotation?.getArgumentValue<String>("sub")
                val descArg = slashAnnotation?.getArgumentValue<String>("description") ?: ""
                var catArg = slashAnnotation?.getArgumentValue<String>("category") ?: ""
                var rolesArg = slashAnnotation?.getStringListArgument("roles") ?: emptyList()
                var channelsArg = slashAnnotation?.getStringListArgument("channels") ?: emptyList()
                var autoDeferArg = slashAnnotation?.getArgumentValue<Boolean>("autoDefer") ?: false
                var autoDeferEphemeralArg = slashAnnotation?.getArgumentValue<Boolean>("autoDeferEphemeral") ?: true
                var cooldownSecondsArg = slashAnnotation?.getArgumentValue<Number>("cooldownSeconds")?.toLong() ?: 0L
                var cooldownTypeArg = "CooldownType.USER"

                val catAnnotation = clazz.findAnnotation(CommandCategory::class.simpleName!!)
                if (catArg.isBlank() && catAnnotation != null) {
                    catArg = catAnnotation.getArgumentValue<String>("name") ?: ""
                }

                val rolesAnnotation = clazz.findAnnotation(RequireRoles::class.simpleName!!)
                if (rolesArg.isEmpty() && rolesAnnotation != null) {
                    rolesArg = rolesAnnotation.getStringListArgument("roles")
                }

                val channelsAnnotation = clazz.findAnnotation(RequireChannels::class.simpleName!!)
                if (channelsArg.isEmpty() && channelsAnnotation != null) {
                    channelsArg = channelsAnnotation.getStringListArgument("channels")
                }

                val deferAnnotation = clazz.findAnnotation(AutoDefer::class.simpleName!!)
                if (deferAnnotation != null) {
                    autoDeferArg = true
                    autoDeferEphemeralArg = deferAnnotation.getArgumentValue<Boolean>("ephemeral") ?: true
                }

                val cooldownAnnotation = clazz.findAnnotation(Cooldown::class.simpleName!!)
                if (cooldownAnnotation != null) {
                    cooldownSecondsArg = cooldownAnnotation.getArgumentValue<Number>("durationSeconds")?.toLong() ?: 0L
                    val typeVal = cooldownAnnotation.arguments.firstOrNull { it.name?.asString() == "type" }?.value
                    if (typeVal != null) {
                        val typeName = typeVal.toString().substringAfterLast(".")
                        cooldownTypeArg = "CooldownType.$typeName"
                    }
                }

                val root = if (!rootArg.isNullOrBlank()) {
                    rootArg.lowercase()
                } else {
                    clazz.superTypes.first().resolve().declaration.simpleName.asString().lowercase()
                        .removePrefix("base").removeSuffix("command")
                }

                val sub = if (!subArg.isNullOrBlank()) {
                    subArg.lowercase()
                } else {
                    clazz.simpleName.asString().lowercase()
                }

                val category = catArg.ifBlank { root.replaceFirstChar { it.uppercase() } }

                val key = "$root:$sub"
                if (!usedKeys.add(key)) logger.error("Duplicate key Detected : [$key]",clazz)

                val varName = "cmd_${root}_${sub}".replace(Regex("[^a-zA-Z0-9_]"), "_")
                commands.add(
                    CommandMeta(
                        key = key,
                        root = root,
                        sub = sub,
                        category = category,
                        description = descArg,
                        varName = varName,
                        qualifiedName = qualifiedName,
                        roles = rolesArg,
                        channels = channelsArg,
                        autoDefer = autoDeferArg,
                        autoDeferEphemeral = autoDeferEphemeralArg,
                        cooldownSeconds = cooldownSecondsArg,
                        cooldownType = cooldownTypeArg
                    )
                )
                classToVarName[qualifiedName] = varName
            }

            val extraClassInstances = mutableMapOf<String, String>()
            listOf(buttonSymbols, modalSymbols, reactionSymbols).flatten().forEach { fn ->
                val parent = fn.parentDeclaration as? KSClassDeclaration
                if (parent != null) {
                    val qName = parent.qualifiedName?.asString() ?: ""
                    if (qName.isNotEmpty() && !classToVarName.containsKey(qName) && !extraClassInstances.containsKey(qName)) {
                        val varName = "instance_${parent.simpleName.asString().lowercase()}_${extraClassInstances.size}"
                        extraClassInstances[qName] = varName
                        classToVarName[qName] = varName
                    }
                }
            }

            commands.forEach { (val varName, val qualifiedName) ->
                writer.appendLine("    val $varName = $qualifiedName()")
            }
            extraClassInstances.forEach { [qualifiedName, varName] ->
                writer.appendLine("    val $varName = $qualifiedName()")
            }

            writer.appendLine()
            writer.appendLine("    val bySlashName: Map<String, CommandModule> = mapOf(")
            commands.forEach { (val key, val varName) ->
                writer.appendLine("        \"$key\" to $varName,")
            }
            writer.appendLine("    )")
            writer.appendLine()

            writer.appendLine("    val descriptorsByKey: Map<String, CommandDescriptor> = mapOf(")
            commands.forEach { (val key, val root, val sub, val category, val description, val roles, val channels, val autoDefer, val autoDeferEphemeral, val cooldownSeconds, val cooldownType) ->
                val rolesList = roles.joinToString(", ") { "\"$it\"" }
                val channelsList = channels.joinToString(", ") { "\"$it\"" }
                val escapedDesc = description.replace("\\", "\\\\").replace("\"", "\\\"")
                writer.appendLine("        \"$key\" to CommandDescriptor(")
                writer.appendLine("            key = \"$key\",")
                writer.appendLine("            root = \"$root\",")
                writer.appendLine("            sub = \"$sub\",")
                writer.appendLine("            category = \"$category\",")
                writer.appendLine("            description = \"$escapedDesc\",")
                writer.appendLine("            requiredRoles = listOf($rolesList),")
                writer.appendLine("            requiredChannels = listOf($channelsList),")
                writer.appendLine("            autoDefer = $autoDefer,")
                writer.appendLine("            autoDeferEphemeral = $autoDeferEphemeral,")
                writer.appendLine("            cooldownSeconds = ${cooldownSeconds}L,")
                writer.appendLine("            cooldownType = $cooldownType")
                writer.appendLine("        ),")
            }
            writer.appendLine("    )")
            writer.appendLine()
            writer.appendLine("    val descriptors: List<CommandDescriptor> = descriptorsByKey.values.toList()")
            writer.appendLine()

            writer.appendLine("    val byCategory: Map<String, List<CommandModule>> = mapOf(")
            commands.groupBy { it.category }.forEach { [category, cmds] ->
                val cmdVars = cmds.joinToString(", ") { it.varName }
                writer.appendLine("        \"$category\" to listOf($cmdVars),")
            }
            writer.appendLine("    )")
            writer.appendLine()

            val usedButtonKeys = mutableSetOf<String>()
            if (buttonSymbols.isEmpty()) {
                writer.appendLine("    val byButtonId: Map<String, suspend (ButtonContext) -> Boolean> = emptyMap()")
            } else {
                writer.appendLine("    val byButtonId: Map<String, suspend (ButtonContext) -> Boolean> = mapOf(")
                for (fn in buttonSymbols) {
                    val annotation = fn.findAnnotation(ButtonHandler::class.simpleName!!)
                    val groupId = annotation?.getArgumentValue<String>("id")
                        ?: run{
                            logger.error("ButtonHandler annotation must have an id parameter",fn)
                            continue
                        }
                    val ids = annotation.getStringListArgument("buttonIds")
                    ids.forEach { rawId ->
                        val id = rawId.split(":").first()
                        val actualId = "${groupId}_$id"
                        if (!usedButtonKeys.add(actualId)) logger.error("Duplicate button handler id Detected : [$id]",fn)

                        val parent = fn.parentDeclaration as? KSClassDeclaration
                        val instanceVar = parent?.qualifiedName?.asString()?.let { classToVarName[it] }

                        val callExpr = generateHandlerCall(fn, instanceVar, "buttonContext")
                        writer.appendLine("        \"$actualId\" to { buttonContext: ButtonContext ->")
                        writer.appendLine("            $callExpr")
                        writer.appendLine("        },")
                    }
                }
                writer.appendLine("    )")
            }
            writer.appendLine()

            val usedModalKeys = mutableSetOf<String>()
            if (modalSymbols.isEmpty()) {
                writer.appendLine("    val byModalId: Map<String, suspend (ModalContext) -> Boolean> = emptyMap()")
            } else {
                writer.appendLine("    val byModalId: Map<String, suspend (ModalContext) -> Boolean> = mapOf(")
                for (fn in modalSymbols) {
                    val annotation = fn.findAnnotation(ModalHandler::class.simpleName!!)
                    val id = annotation?.getArgumentValue<String>("id")
                        ?: run{
                            logger.error("ModalHandler annotation must have an id parameter", fn)
                            continue
                        }

                    if (!usedModalKeys.add(id)) logger.error("Duplicate modal handler id Detected : [$id]", fn)

                    val parent = fn.parentDeclaration as? KSClassDeclaration
                    val instanceVar = parent?.qualifiedName?.asString()?.let { classToVarName[it] }

                    val callExpr = generateHandlerCall(fn, instanceVar, "modalContext")
                    writer.appendLine("        \"$id\" to { modalContext: ModalContext ->")
                    writer.appendLine("            $callExpr")
                    writer.appendLine("        },")
                }
                writer.appendLine("    )")
            }
            writer.appendLine()

            val usedReactionKeys = mutableSetOf<String>()
            if (reactionSymbols.isEmpty()) {
                writer.appendLine("    val byReactionEmoji: Map<String, suspend (ReactionContext) -> Boolean> = emptyMap()")
            } else {
                writer.appendLine("    val byReactionEmoji: Map<String, suspend (ReactionContext) -> Boolean> = mapOf(")
                for (fn in reactionSymbols) {
                    val annotation = fn.findAnnotation(ReactionHandler::class.simpleName!!)
                    val emoji = annotation?.getArgumentValue<String>("emoji")
                        ?: run{
                            logger.error("ReactionHandler annotation must have an emoji parameter", fn)
                            continue
                        }

                    if (!usedReactionKeys.add(emoji)) logger.error("Duplicate reaction handler emoji Detected : [$emoji]", fn)

                    val parent = fn.parentDeclaration as? KSClassDeclaration
                    val instanceVar = parent?.qualifiedName?.asString()?.let { classToVarName[it] }

                    val callExpr = generateHandlerCall(fn, instanceVar, "reactionContext")
                    writer.appendLine("        \"$emoji\" to { reactionContext: ReactionContext ->")
                    writer.appendLine("            $callExpr")
                    writer.appendLine("        },")
                }
                writer.appendLine("    )")
            }

            writer.appendLine("}")
        }

        generateModalIds(modalSymbols)
        generateButtonIds(buttonSymbols)

        generated = true

        return emptyList()
    }

    private fun KSClassDeclaration.findAnnotation(name: String): KSAnnotation? {
        return annotations.firstOrNull {
            it.shortName.asString() == name ||
                    it.annotationType.resolve().declaration.qualifiedName?.asString()?.endsWith(name) == true
        }
    }

    private fun KSFunctionDeclaration.findAnnotation(name: String): KSAnnotation? {
        return annotations.firstOrNull {
            it.shortName.asString() == name ||
                    it.annotationType.resolve().declaration.qualifiedName?.asString()?.endsWith(name) == true
        }
    }

    @Suppress("UNCHECKED_CAST")
    private inline fun <reified T> KSAnnotation.getArgumentValue(name: String): T? {
        return arguments.firstOrNull { it.name?.asString() == name }?.value as? T
    }

    private fun KSAnnotation.getStringListArgument(name: String): List<String> {
        val value = arguments.firstOrNull { it.name?.asString() == name }?.value
        return when (value) {
            is List<*> -> value.mapNotNull { it?.toString() }
            is Array<*> -> value.mapNotNull { it?.toString() }
            else -> emptyList()
        }
    }

    private fun generateHandlerCall(
        fn: KSFunctionDeclaration,
        instanceVarName: String?,
        contextParamName: String
    ): String {
        val fnName = fn.simpleName.asString()
        val receiver = fn.extensionReceiver
        val firstParam = fn.parameters.firstOrNull()
        val returnType = fn.returnType?.resolve()?.declaration?.qualifiedName?.asString()
        val isBooleanReturn = returnType == "kotlin.Boolean"

        val callExpr = when {
            receiver != null -> {
                val receiverTypeName = receiver.resolve().declaration.qualifiedName?.asString() ?: ""
                if (receiverTypeName.endsWith("Context")) {
                    "$contextParamName.$fnName()"
                } else {
                    "$contextParamName.event.$fnName()"
                }
            }
            firstParam != null -> {
                val paramTypeName = firstParam.type.resolve().declaration.qualifiedName?.asString() ?: ""
                if (paramTypeName.endsWith("Context")) {
                    "$fnName($contextParamName)"
                } else {
                    "$fnName($contextParamName.event)"
                }
            }
            else -> {
                "$fnName()"
            }
        }

        val invocation = if (instanceVarName != null) {
            "$instanceVarName.run { $callExpr }"
        } else {
            callExpr
        }

        return if (isBooleanReturn) {
            invocation
        } else {
            "$invocation\n            true"
        }
    }


    private fun generateModalIds(modalSymbols: List<KSFunctionDeclaration>) {
        if (modalSymbols.isEmpty()) return

        val sources = modalSymbols
            .mapNotNull { it.containingFile }
            .distinct()
            .toTypedArray()

        val file = codeGenerator.createNewFile(
            Dependencies(true, *sources),
            "generated",
            "ModalIds"
        )

        file.bufferedWriter().use { writer ->
            writer.appendLine("package generated")
            writer.appendLine()
            writer.appendLine("sealed interface ModalIds {")
            writer.appendLine("    val id: String")
            writer.appendLine("    val title: String")
            writer.appendLine($$"    fun id(extraData: String? = null): String = \"$id${extraData?.let { \"[$it]\" } ?: \"\"}\"\n")

            val usedObjectNames = mutableSetOf<String>()

            for (fn in modalSymbols) {
                val annotation = fn.findAnnotation(
                    ModalHandler::class.simpleName!!
                ) ?: continue

                val id = annotation.getArgumentValue<String>("id")
                    ?: run{
                        logger.error("ModalHandler on ${fn.simpleName.asString()} must have an id", fn)
                        continue
                    }

                val objectName = id.toPascalCase()

                if (!usedObjectNames.add(objectName)) {
                    logger.error("Duplicate generated ModalIds object: $objectName", fn)
                    continue
                }

                val fields = annotation.getStringListArgument("fields")
                val usedFieldNames = mutableSetOf<String>()

                writer.appendLine("    data object $objectName : ModalIds {")
                writer.appendLine("        override val id: String = \"$id\"")
                writer.appendLine("        override val title: String = \"${id.toCapitalCase()}\"")

                for (fieldId in fields) {
                    val fieldName = fieldId.toConstantName()

                    if (!usedFieldNames.add(fieldName)) {
                        logger.error("Duplicate modal field constant: $fieldName in $id", fn)
                        continue
                    }

                    val escapedId = fieldId
                        .replace("\\", "\\\\")
                        .replace("\"", "\\\"")

                    writer.appendLine(
                        "        const val $fieldName = \"$escapedId\""
                    )
                }

                writer.appendLine("    }")
            }

            writer.appendLine("}")
        }
    }

    private fun generateButtonIds(buttonSymbols: List<KSFunctionDeclaration>) {
        if (buttonSymbols.isEmpty()) return

        val sources = buttonSymbols
            .mapNotNull { it.containingFile }
            .distinct()
            .toTypedArray()

        val file = codeGenerator.createNewFile(
            Dependencies(true, *sources),
            "generated",
            "ButtonIds"
        )

        file.bufferedWriter().use { writer ->
            writer.appendLine("package generated")
            writer.appendLine()
            writer.appendLine("sealed interface ButtonIds {")
            writer.appendLine("    val id: String")
            writer.appendLine("    val title: String")
            writer.appendLine("    data class ButtonId(val id: String, val emoji: String?, val title: String, val titleEmoji: String)")
            writer.appendLine()

            buttonSymbols.groupBy {
                it.findAnnotation(ButtonHandler::class.simpleName!!)?.getArgumentValue<String>("id") ?: "unknown"
            }.forEach { [groupId,fns] ->
                val objectName = groupId.toPascalCase()
                writer.appendLine("    data object $objectName : ButtonIds {")
                writer.appendLine("        override val id: String = \"$groupId\"")
                writer.appendLine("        override val title: String = \"${groupId.toCapitalCase()}\"")

                fns.forEach { fn ->
                    val annotation = fn.findAnnotation(ButtonHandler::class.simpleName!!) ?: return@forEach
                    val buttonIds = annotation.getStringListArgument("buttonIds")
                    val usedFieldNames = mutableSetOf<String>()

                    for (id in buttonIds) {
                        val fieldId = id.split(":").first()
                        val emoji = id.split(":").getOrNull(1)
                        val fieldName = fieldId.toConstantName()

                        if (!usedFieldNames.add(fieldName)) {
                            logger.error("Duplicate modal field constant: $fieldName in $id", fn)
                            continue
                        }

                        val escapedId = fieldId
                            .replace("\\", "\\\\")
                            .replace("\"", "\\\"")

                        writer.appendLine("        val $fieldName = ButtonId(\"${groupId}_$escapedId\", ${emoji?.let { "\"$it\"" } ?: "null"}, \"${escapedId.toCapitalCase()}\", \"${escapedId.toCapitalCase()}${emoji?.let { " $it" } ?: ""}\")")
                    }
                }
                writer.appendLine("    }")
            }

            writer.appendLine("}")
        }
    }

    private fun String.toPascalCase(): String {
        val result = split(Regex("[^a-zA-Z0-9]+"))
            .filter { it.isNotEmpty() }
            .joinToString("") {
                it.replaceFirstChar { char -> char.uppercase() }
            }

        return result.ifEmpty { "_" }
    }

    private fun String.toCapitalCase(): String {
        val result = split(Regex("[^a-zA-Z0-9]+"))
            .joinToString(" ") {
                it.replaceFirstChar { char -> char.uppercase() }
            }

        return result.ifEmpty { "_" }
    }

    private fun String.toConstantName(): String {
        var result = uppercase()
            .replace(Regex("[^A-Z0-9_]"), "_")

        if (result.firstOrNull()?.isDigit() == true) {
            result = "_$result"
        }

        return result.ifEmpty { "_" }
    }

}
