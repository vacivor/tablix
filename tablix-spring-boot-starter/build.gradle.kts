dependencies {
    api(project(":tablix-spring-boot-autoconfigure"))
}

publishing {
    publications {
        named<MavenPublication>("mavenJava") {
            artifactId = "tablix-spring-boot-starter"
        }
    }
}
