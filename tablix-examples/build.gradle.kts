dependencies {
    implementation(project(":tablix-core"))
}

publishing {
    publications {
        named<MavenPublication>("mavenJava") {
            artifactId = "tablix-examples"
        }
    }
}
