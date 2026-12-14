plugins {
    `kotlin-dsl`
}

dependencies {
    // プラグイン本体はルートの build.gradle.kts で読み込まれるので compileOnly でよい
    compileOnly(libs.kotlin.gradlePlugin)
}

gradlePlugin {
    plugins {
        register("kmpLibrary") {
            id = "kmptest.kmp.library"
            implementationClass = "KmpLibraryConventionPlugin"
        }
    }
}
