group = "io.vacivor"
version = "1.0-SNAPSHOT"

subprojects {
    apply(plugin = "java-library")
    apply(plugin = "maven-publish")

    group = rootProject.group
    version = rootProject.version

    repositories {
        mavenCentral()
    }

    extensions.configure<JavaPluginExtension> {
        withSourcesJar()
        withJavadocJar()
    }

    tasks.withType<JavaCompile>().configureEach {
        options.release.set(17)
    }

    tasks.withType<Test>().configureEach {
        useJUnitPlatform()
    }

    extensions.configure<PublishingExtension> {
        publications {
            create<MavenPublication>("mavenJava") {
                from(components["java"])

                pom {
                    name.set(project.name)
                    description.set(
                        when (project.name) {
                            "tablix-core" -> "Core object mapping support for Alibaba TableStore."
                            "tablix-examples" -> "Examples for the Tablix TableStore mapping library."
                            "tablix-spring-boot-autoconfigure" -> "Spring Boot auto-configuration for Tablix."
                            "tablix-spring-boot-starter" -> "Spring Boot starter for Tablix."
                            else -> "Tablix module."
                        }
                    )

                    propertyOrNull("pomUrl")?.let(url::set)

                    licenses {
                        license {
                            name.set(propertyOrDefault("pomLicenseName", "The Apache License, Version 2.0"))
                            url.set(propertyOrDefault("pomLicenseUrl", "https://www.apache.org/licenses/LICENSE-2.0.txt"))
                        }
                    }

                    propertyOrNull("pomDeveloperId")?.let { developerId ->
                        developers {
                            developer {
                                id.set(developerId)
                                propertyOrNull("pomDeveloperName")?.let(name::set)
                                propertyOrNull("pomDeveloperEmail")?.let(email::set)
                            }
                        }
                    }

                    propertyOrNull("pomScmUrl")?.let { scmUrl ->
                        scm {
                            url.set(scmUrl)
                            propertyOrNull("pomScmConnection")?.let(connection::set)
                            propertyOrNull("pomScmDeveloperConnection")?.let(developerConnection::set)
                        }
                    }
                }
            }
        }
    }
}

fun Project.propertyOrNull(name: String): String? = findProperty(name)?.toString()?.takeIf { it.isNotBlank() }

fun Project.propertyOrDefault(name: String, defaultValue: String): String = propertyOrNull(name) ?: defaultValue
