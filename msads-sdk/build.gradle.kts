plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
    `maven-publish`
    signing
}

val sdkVersion = (findProperty("msadsSdkVersion") as String?) ?: "0.1.0"

android {
    namespace = "com.msads.sdk"
    compileSdk = 34
    defaultConfig {
        minSdk = 21
        consumerProguardFiles("consumer-rules.pro")
        buildConfigField("String", "SDK_VERSION", "\"$sdkVersion\"")
    }
    buildFeatures { buildConfig = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }
    kotlinOptions { jvmTarget = "1.8" }
    testOptions { unitTests.isReturnDefaultValues = true }
    publishing { singleVariant("release") { withSourcesJar(); withJavadocJar() } }
}

dependencies {
    // Optional: when present, the SDK reads the Advertising ID (and Limit Ad Tracking) through reflection.
    compileOnly("com.google.android.gms:play-services-ads-identifier:18.0.1")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303") // real org.json for JVM unit tests (android.jar only has stubs)
}

// Local Maven publication: ./gradlew :msads-sdk:publishReleasePublicationToLocalRepoRepository -> build/repo/.
// Maven Central: scripts/publish-central.sh (signs with the GPG key from env, zips the bundle, uploads to the Central Portal).
publishing {
    publications {
        register<MavenPublication>("release") {
            groupId = "com.msadsnetwork"
            artifactId = "msads-sdk"
            version = sdkVersion
            afterEvaluate { from(components["release"]) }
            pom {
                name.set("MS Ads Network Android SDK")
                description.set("Banner, interstitial and rewarded ads for MS Ads Network app inventory.")
                url.set("https://docs.msadsnetwork.com/publishers/android-sdk.html")
                licenses { license { name.set("Apache-2.0"); url.set("https://www.apache.org/licenses/LICENSE-2.0") } }
                developers { developer { id.set("msadsnetwork"); name.set("MS Ads Network"); email.set("partner@msadsnetwork.com"); organization.set("MS TECH IT (PRIVATE) LIMITED") } }
                scm {
                    url.set("https://github.com/msadsnetwork/msads-android-sdk")
                    connection.set("scm:git:https://github.com/msadsnetwork/msads-android-sdk.git")
                    developerConnection.set("scm:git:ssh://git@github.com/msadsnetwork/msads-android-sdk.git")
                }
            }
        }
    }
    repositories { maven { name = "localRepo"; url = uri(layout.buildDirectory.dir("repo")) } }
}

// Signs only when a key is provided (MSADS_SIGNING_KEY = ASCII-armored private key, MSADS_SIGNING_PASSWORD), e.g. in CI or the publish script.
signing {
    val key = System.getenv("MSADS_SIGNING_KEY")
    val pass = System.getenv("MSADS_SIGNING_PASSWORD")
    isRequired = key != null
    if (key != null) {
        useInMemoryPgpKeys(key, pass)
        sign(publishing.publications)
    }
}
