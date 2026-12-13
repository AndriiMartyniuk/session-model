plugins {
	`java-library`
}

group = "ua.kpi.iot"
version = "0.0.1-SNAPSHOT"
description = "Session-state model and disturbance calculator (article 1, sections 4-5)"

java {
	toolchain {
		languageVersion = JavaLanguageVersion.of(25)
	}
}

repositories {
	mavenCentral()
}

dependencies {
	testImplementation(platform("org.junit:junit-bom:6.1.3"))
	testImplementation("org.junit.jupiter:junit-jupiter")
	testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.withType<Test> {
	useJUnitPlatform()
}

// predictions for experiment E3 as CSV on stdout: ./gradlew -q predictions
tasks.register<JavaExec>("predictions") {
	classpath = sourceSets["main"].runtimeClasspath
	mainClass = "ua.kpi.iot.session.PredictionTable"
	javaLauncher = javaToolchains.launcherFor(java.toolchain)
}
