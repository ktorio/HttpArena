pluginManagement {
    repositories {
        maven("https://cache-redirector.jetbrains.com/plugins.gradle.org/m2")
        gradlePluginPortal()
        mavenLocal()
    }
}

dependencyResolutionManagement {
    repositories {
        maven("https://cache-redirector.jetbrains.com/repo.maven.apache.org/maven2")
        mavenLocal()
    }
    versionCatalogs {
        val ktorVersion = providers.gradleProperty("ktorVersion").getOrElse("3.6.3")
        create("ktorLibs").from("io.ktor:ktor-version-catalog:$ktorVersion")
    }
}

rootProject.name = "ktor-tuned-httparena"
