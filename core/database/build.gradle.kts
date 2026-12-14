plugins {
    id("kmptest.kmp.library")
    alias(libs.plugins.ksp)
    alias(libs.plugins.room3)
    alias(libs.plugins.metro)
}

kotlin {
    android {
        namespace = "com.example.kmptest.core.database"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()
    }

    sourceSets {
        commonMain.dependencies {
            // RoomDatabase.Builder を DI グラフの入口 (:shared) に渡すので api にする
            api(libs.androidx.room3.runtime)
            api(libs.kotlinx.coroutines.core)
            // SQLite 本体を同梱するドライバ (Android / iOS / macOS で同じ SQLite が使える)
            implementation(libs.androidx.sqlite.bundled)
        }
    }
}

room3 {
    // DB スキーマの JSON をここに出力する (マイグレーションの差分確認に使う。git に入れる)
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    // Room のコンパイラはターゲットごとに KSP を走らせる
    // (計測モードでは Apple ターゲットを減らしているので、存在する構成にだけ足す)
    listOf(
        "kspAndroid",
        "kspIosArm64",
        "kspIosSimulatorArm64",
        "kspMacosArm64",
    ).filter { configurations.findByName(it) != null }
        .forEach { add(it, libs.androidx.room3.compiler) }
}
