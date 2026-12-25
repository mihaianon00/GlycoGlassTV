// SPDX-License-Identifier: GPL-3.0-only
// GlycoGlass TV: glicemia din Nightscout pe televizor. Design: docs/superpowers/specs/2026-12-25-glycoglass-tv-design.md
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "glycoglass-tv"
include(":app")
