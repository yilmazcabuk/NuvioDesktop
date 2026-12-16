plugins {
    java
    alias(libs.plugins.sentry.jvm.gradle)
}

val sentryAuthToken = providers.environmentVariable("SENTRY_AUTH_TOKEN")
    .orNull
    ?.trim()
    ?.takeIf { it.isNotBlank() }

sentry {
    includeSourceContext.set(true)
    autoUploadSourceContext.set(sentryAuthToken != null)
    additionalSourceDirsForSourceContext.set(
        setOf(
            "../composeApp/src/main/kotlin",
            "../domain/src/main/kotlin",
            "../application/src/main/kotlin",
            "../data/src/main/kotlin",
            "../presentation/src/main/kotlin",
        ),
    )
    includeDependenciesReport.set(false)
    telemetry.set(false)
    org.set("nuviomedia")
    projectName.set("nuvio-desktop")
    sentryAuthToken?.let(authToken::set)
    autoInstallation {
        enabled.set(false)
    }
}
