// swift-tools-version: 6.0
// Xcode プロジェクト無しで Swift export の結果を試すための macOS CLI。
//   1) リポジトリ直下で ./gradlew :shared:exportDebugSwiftPackage
//   2) cd swift-demo && swift run
import PackageDescription

let package = Package(
    name: "SwiftDemo",
    // Swift export は macOS 15 / iOS 18 以上が必須
    platforms: [.macOS(.v15), .iOS(.v18)],
    dependencies: [
        // Gradle が生成するローカル Swift Package。
        // パス指定のパッケージは「最後のディレクトリ名」がパッケージ ID になるので package: "Debug"
        .package(path: "../shared/SwiftPackage/Debug"),
    ],
    targets: [
        .executableTarget(
            name: "SwiftDemo",
            dependencies: [
                // プロダクト名は moduleName + "Library"、import 名は Shared
                .product(name: "SharedLibrary", package: "Debug"),
            ],
            // Kotlin の型は Sendable ではないので、まずは Swift 5 モードで試す
            swiftSettings: [.swiftLanguageMode(.v5)]
        ),
    ]
)
