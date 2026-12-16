package com.nuvio.app

import java.io.File
import java.lang.classfile.ClassFile
import kotlin.test.Test
import kotlin.test.assertTrue

class GlobalAccessTest {
    @Test
    fun productionModulesDoNotPublishGlobalServices() {
        val root = File(System.getProperty("nuvio.projectRoot"))
        val reader = ClassFile.of()
        val violations = sortedSetOf<String>()
        val service = Regex("""\(\)Lcom/nuvio/app/(?:.*/)?(?:\w*Workflow|\w*Store|ApplicationGraph|ApplicationAdapters|DesktopServices|RemoteServices|TrackingProviders);""")
        for (module in listOf("domain", "application", "data", "presentation", "composeApp")) {
            val classes = root.resolve("$module/build/classes/kotlin/main/com/nuvio")
            assertTrue(classes.isDirectory, "Missing compiled classes for $module")
            for (file in classes.walkTopDown().filter { it.name.endsWith("Kt.class") }) {
                for (method in reader.parse(file.toPath()).methods()) {
                    val name = method.methodName().stringValue()
                    if (name in setOf("installDesktopGraph", "getWorkflows", "getAdapters") ||
                        name.startsWith("get") && service.matches(method.methodType().stringValue())
                    ) {
                        violations += "$module/$file.$name"
                    }
                }
            }
        }
        assertTrue(violations.isEmpty(), violations.joinToString("\n"))
    }
}
