import com.android.build.gradle.internal.cxx.configure.gradleLocalProperties
import java.io.FileInputStream
import java.util.Properties
import org.gradle.testing.jacoco.plugins.JacocoTaskExtension

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.jetbrains.kotlin.serialization)
    alias(libs.plugins.ksp)
    jacoco
}

val keystoreProperties = Properties()
val keystorePropertiesFile = rootProject.file("keystore.properties")
if (keystorePropertiesFile.exists()) {
    keystoreProperties.load(FileInputStream(keystorePropertiesFile))
}

android {
    namespace = "com.davi.dev.scannermlkit"
    compileSdk = 36
    ndkVersion = "28.0.12433566"

    defaultConfig {
        applicationId = "com.davi.dev.scannermlkit"
        minSdk = 34
        targetSdk = 36
        // the release pipeline passes the next free Play versionCode
        versionCode = System.getenv("VERSION_CODE")?.toInt() ?: 9
        versionName = "1.7.1"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        externalNativeBuild {
            // For ndk-build, instead use the ndkBuild block.
            cmake {
                // Passes optional arguments to CMake.
                arguments += listOf("-DANDROID_SUPPORT_FLEXIBLE_PAGE_SIZES=ON")
            }
        }
    }

    // Opcional: Garante que as libs não sejam comprimidas no APK
    packaging {
        jniLibs {
            useLegacyPackaging = false
        }
    }

    signingConfigs {
        create("release") {
            keyAlias = System.getenv("RELEASE_KEY_ALIAS")
                ?: keystoreProperties["keyAlias"] as? String

            keyPassword = System.getenv("RELEASE_KEY_PASSWORD")
                ?: keystoreProperties["keyPassword"] as? String

            storePassword = System.getenv("RELEASE_STORE_PASSWORD")
                ?: keystoreProperties["storePassword"] as? String

            // O arquivo JKS no GitHub Actions será decodificado na raiz do app/
            val storeFilePath = System.getenv("RELEASE_STORE_FILE")
                ?: keystoreProperties["storeFile"] as? String

            if (storeFilePath != null) {
                storeFile = file(storeFilePath)
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = false
            signingConfig = signingConfigs.getByName("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )

            val localProps = gradleLocalProperties(rootDir, providers)
            val supabaseUrl: String = System.getenv("SUPABASE_URL") ?: localProps.getProperty("SUPABASE_URL") ?: ""
            buildConfigField("String", "supabaseUrl", "\"$supabaseUrl\"")
            val supabaseKey: String = System.getenv("SUPABASE_KEY") ?: localProps.getProperty("SUPABASE_KEY") ?: ""
            buildConfigField("String", "supabaseKey", "\"$supabaseKey\"")
            val googleClientId: String = System.getenv("GOOGLE_CLIENT_ID") ?: localProps.getProperty("GOOGLE_CLIENT_ID") ?: ""
            buildConfigField("String", "googleClientId", "\"$googleClientId\"")
        }
        debug {
            signingConfig = signingConfigs.getByName("debug")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )

            val localProps = gradleLocalProperties(rootDir, providers)
            val supabaseUrl: String = System.getenv("SUPABASE_URL") ?: localProps.getProperty("SUPABASE_URL") ?: ""
            buildConfigField("String", "supabaseUrl", "\"$supabaseUrl\"")
            val supabaseKey: String = System.getenv("SUPABASE_KEY") ?: localProps.getProperty("SUPABASE_KEY") ?: ""
            buildConfigField("String", "supabaseKey", "\"$supabaseKey\"")
            val googleClientId: String = System.getenv("GOOGLE_CLIENT_ID") ?: localProps.getProperty("GOOGLE_CLIENT_ID") ?: ""
            buildConfigField("String", "googleClientId", "\"$googleClientId\"")
        }
    }
    testOptions {
        // PdfManager logs through android.util.Log, which does not exist on the JVM
        unitTests.isReturnDefaultValues = true
        // view models read string resources
        unitTests.isIncludeAndroidResources = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    composeOptions {
        kotlinCompilerExtensionVersion = "1.1.1"
    }

    buildFeatures {
        compose = true
        viewBinding = true
        buildConfig = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)

    implementation(libs.androidx.compose.material)

    implementation(libs.androidx.compose.material.icons.extended)

    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material3.window.size.class1)
    implementation(libs.androidx.compose.material3.adaptive.navigation.suite)

    implementation(libs.accompanist.permissions)

    implementation(libs.play.services.mlkit.document.scanner)

    implementation(libs.itextpdf.kernel.android)
    implementation(libs.itextpdf.io.android)
    implementation(libs.itextpdf.layout.android)
    implementation(libs.itextpdf.bouncy.castle.adapter.android)
    implementation(libs.itextpdf.bouncy.castle.connector.android)

    implementation(libs.barcode.scanning)
    // CameraX Dependencies
    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)

    implementation(libs.lottie.compose)

    implementation(platform(libs.bom))
    implementation(libs.auth.kt)

    implementation(libs.postgrest.kt)
    implementation(libs.billing.ktx)
    implementation(libs.ktor.client.android)

    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.googleid)

    implementation(libs.pdfbox.android)

    implementation(libs.androidx.datastore.preferences)

    implementation(libs.app.update.ktx)

    implementation(libs.coil.compose)
    implementation(libs.androidx.paging.compose)
    implementation(libs.coil.network.okhttp)

    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.fragment.compose)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.navigation.fragment.ktx)
    implementation(libs.androidx.navigation.ui.ktx)
    implementation(libs.androidx.compose.ui.text.google.fonts)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    testImplementation(libs.junit)
    testImplementation(libs.ktor.client.mock)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.paging.testing)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}

// Robolectric loads the app classes in its own class loader; without these options JaCoCo skips them and reports 0%
tasks.withType<Test>().configureEach {
    extensions.configure<JacocoTaskExtension> {
        isIncludeNoLocationClasses = true
        excludes = listOf("jdk.internal.*")
    }
}

// ./gradlew :app:jacocoTestReport -> app/build/reports/jacoco/jacocoTestReport/html/index.html
tasks.register<JacocoReport>("jacocoTestReport") {
    dependsOn("testDebugUnitTest")
    reports {
        xml.required = true
        html.required = true
    }
    classDirectories.setFrom(
        fileTree(layout.buildDirectory.dir("intermediates/built_in_kotlinc/debug/compileDebugKotlin/classes")) {
            // generated code that has no logic worth measuring
            exclude("**/R.class", "**/R$*.class", "**/BuildConfig.*", "**/ComposableSingletons*", "**/*\$\$*")
        },
    )
    sourceDirectories.setFrom("src/main/java")
    executionData.setFrom(layout.buildDirectory.file("jacoco/testDebugUnitTest.exec"))
}

// ./gradlew :app:jacocoTestCoverageVerification
tasks.register<JacocoCoverageVerification>("jacocoTestCoverageVerification") {
    dependsOn("jacocoTestReport")
    classDirectories.setFrom(
        fileTree(layout.buildDirectory.dir("intermediates/built_in_kotlinc/debug/compileDebugKotlin/classes")) {
            exclude(
                "**/R.class",
                "**/R$*.class",
                "**/BuildConfig.*",
                "**/Manifest*.*",
                "**/ComposableSingletons*",
                "**/*_Impl*",
                "**/*\$\$*",
                "**/*\$*",
                // Hardware, Play Services, PdfRenderer, live Supabase client, and generated theme/route tables
                "**/MainActivity*",
                "**/presentation/components/camera/**",
                "**/PlayBillingRepository*",
                "**/SupabaseAuthRepository*",
                "**/UpdateChecker*",
                "**/BarcodeAnalizer*",
                "**/ScannerDocumentKt*",
                "**/ScannerQrCodeKt*",
                "**/ScannerDocumentViewModel*",
                "**/presentation/theme/**",
                "**/presentation/navigation/Routes*",
                "**/presentation/navigation/AppNavHost*",
                "**/presentation/screens/home/HomeKt*",
                "**/presentation/screens/home/PDFItem*",
                "**/presentation/screens/home/ImagePdfPreview*",
                "**/presentation/screens/history/HistoryScreen*",
                "**/presentation/screens/allPdf/**",
                "**/presentation/screens/viewDocumentPdf/**",
                "**/presentation/screens/selectDocumentPdf/**",
                "**/presentation/components/PdfOptionsButton*",
                "**/presentation/components/PDFSimpleItem*",
                "**/presentation/screens/mergePdf/PDFItemMerged*",
                "**/presentation/screens/splitPdf/SplitPdfScreen*",
                "**/presentation/screens/protectPdf/ProtectPdfScreen*",
                "**/presentation/screens/compressPdf/CompressPdfScreen*",
                "**/presentation/screens/watermarkPdf/WatermarkPdfScreen*",
                "**/presentation/components/appBar/**",
                "**/presentation/components/PdfOperationAnimation*",
                "**/presentation/screens/signaturepad/SignaturePadScreen*",
            )
        },
    )
    sourceDirectories.setFrom("src/main/java")
    executionData.setFrom(layout.buildDirectory.file("jacoco/testDebugUnitTest.exec"))
    violationRules {
        rule {
            element = "CLASS"
            limit {
                counter = "LINE"
                value = "COVEREDRATIO"
                minimum = "0.70".toBigDecimal()
            }
        }
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}
