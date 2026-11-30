plugins {
	java
	id("org.springframework.boot") version "4.2.0"
	id("io.spring.dependency-management") version "1.1.7"
}

group = "com.example"
version = "0.0.1-SNAPSHOT"

java {
	toolchain {
		languageVersion = JavaLanguageVersion.of(17)
	}
}

repositories {
	mavenCentral()
}

dependencies {
	implementation("org.springframework.boot:spring-boot-starter-web")
	implementation("org.springframework.boot:spring-boot-starter-data-jpa")
	implementation("org.springframework.boot:spring-boot-starter-validation")
	implementation("org.springdoc:springdoc-openapi-starter-webmvc-ui:3.2.0")
	runtimeOnly("org.postgresql:postgresql")
	testImplementation("org.springframework.boot:spring-boot-starter-test")
	testImplementation("org.springframework.boot:spring-boot-starter-data-jpa-test")
	testRuntimeOnly("org.junit.platform:junit-platform-launcher")
	testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
}

val dotEnv: Map<String, String> = rootProject.file(".env").takeIf { it.exists() }
	?.readLines()
	?.filter { it.contains('=') && !it.startsWith('#') }
	?.associate { it.substringBefore('=').trim() to it.substringAfter('=').trim() }
	?: emptyMap()

tasks.withType<Test> {
	useJUnitPlatform()
	environment("SPRING_PROFILES_ACTIVE", "test")
	dotEnv.forEach { (k, v) -> environment(k, v) }
}

tasks.named<org.springframework.boot.gradle.tasks.run.BootRun>("bootRun") {
	dotEnv.forEach { (k, v) -> environment(k, v) }
}
