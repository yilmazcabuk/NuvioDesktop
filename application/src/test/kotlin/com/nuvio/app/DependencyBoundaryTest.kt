package com.nuvio.app

import java.io.File
import java.lang.classfile.ClassFile
import java.lang.classfile.constantpool.ClassEntry
import java.lang.classfile.constantpool.MethodRefEntry
import kotlin.test.Test
import kotlin.test.assertTrue

class DependencyBoundaryTest {
    @Test
    fun workflowsUseConstructorInputsAndHaveNoDesktopDependencies() {
        val root = File(ApplicationGraph::class.java.protectionDomain.codeSource.location.toURI())
        val workflows = root.walkTopDown().filter {
            it.extension == "class" && it.name.substringBefore('$').removeSuffix(".class").endsWith("Workflow")
        }.toList()
        assertTrue(workflows.isNotEmpty(), "No workflow classes found in $root")
        val forbidden = listOf(
            "androidx/compose/", "org/jetbrains/compose/", "coil3/", "java/awt/", "javax/swing/",
            "com/sun/jna/", "io/sentry/", "io/ktor/client/", "okhttp3/", "io/github/jan/supabase/",
        )
        val violations = sortedSetOf<String>()
        val reader = ClassFile.of()
        for (file in workflows) {
            val owner = file.name.substringBefore('$').removeSuffix(".class")
            for (entry in reader.parse(file.toPath()).constantPool()) {
                when (entry) {
                    is ClassEntry -> {
                        val target = entry.asInternalName()
                        if (target in setOf("com/nuvio/app/ApplicationGraph", "com/nuvio/app/ApplicationAdapters") ||
                                forbidden.any { target.startsWith(it) }
                            ) violations += "$owner uses $target"
                    }
                    is MethodRefEntry -> {
                        val target = entry.owner().asInternalName()
                        if (!target.startsWith("com/nuvio/app/") || !target.endsWith("Kt")) continue
                        val method = entry.name().stringValue()
                        val type = entry.type().stringValue()
                        if (method in setOf("getAdapters", "getWorkflows", "getTrackingProviderRegistry") ||
                            (type.startsWith("()") && (type.endsWith("Workflow;") || type.endsWith("Store;")))
                        ) {
                            violations += "$owner calls $method on $target"
                        }
                    }
                    else -> Unit
                }
            }
        }
        assertTrue(violations.isEmpty(), violations.joinToString("\n"))
    }
}
