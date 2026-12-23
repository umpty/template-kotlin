COVERAGE ?= 90

.PHONY: check setup fmt lint test audit lock build

OSV_VERSION := 2.8.1
OSV_SHA256_darwin_amd64 := a4c9f489224ef5e0696fb7bb4d85bacdf24b668107af0c072f91298d68662c45
OSV_SHA256_darwin_arm64 := 93c32a5854767fe0d99a5065ee082d9d9f62a20499b3dae2d0d7d21e62d84fe5
OSV_SHA256_linux_amd64 := 57f5f728d1d2e5fe74c38e9e900d3ce707316b206360cfc3a798eb997d183b1f
OSV_SHA256_linux_arm64 := 883a9bd165b837e92a745ec87d7a307d663420009f553d1a78415a399a7d63fc
OSV_SHA256_windows_amd64.exe := aa70d283726977941ff7a0f227601f763b359b68d81f24e8514e7fe7b90809af
OSV_SHA256_windows_arm64.exe := b69ad6146847a06e01047dd1f67512745fd725289b67394235608943f6a087d9
OSV_PLATFORM := $(shell uname -sm | tr 'A-Z ' 'a-z_' | sed -e 's/x86_64/amd64/' -e 's/aarch64/arm64/' -e 's/^[a-z0-9]*_nt[^_]*_\(.*\)/windows_\1.exe/')
OSV := .tools/osv-scanner-$(OSV_VERSION)-$(OSV_PLATFORM)

check: lint test audit

setup: $(OSV)

$(OSV):
	mkdir -p .tools
	curl -fsSL -o $@.part https://github.com/google/osv-scanner/releases/download/v$(OSV_VERSION)/osv-scanner_$(OSV_PLATFORM)
	echo "$(OSV_SHA256_$(OSV_PLATFORM))  $@.part" | shasum -a 256 -c
	chmod +x $@.part
	mv $@.part $@

fmt:
	./gradlew ktlintFormat

lint:
	./gradlew ktlintCheck detektMain detektTest projectHealth classes testClasses

test:
	./gradlew test koverVerify -Pcoverage=$(COVERAGE)

audit:
	version=$$(sed -n 's/^distributionUrl=.*gradle-\(.*\)-bin\.zip$$/\1/p' gradle/wrapper/gradle-wrapper.properties) && echo "$$(curl -fsSL https://services.gradle.org/distributions/gradle-$$version-wrapper.jar.sha256)  gradle/wrapper/gradle-wrapper.jar" | shasum -a 256 -c
	$(OSV) scan source $$(find . -name gradle.lockfile -o -name buildscript-gradle.lockfile | sed 's/^/--lockfile=/')

lock:
	find . -name '*.lockfile' -not -path './.git/*' -delete
	perl -0pi -e 's|\s*<components>.*</components>||s' gradle/verification-metadata.xml
	./gradlew --write-locks --refresh-dependencies --rerun-tasks --write-verification-metadata sha256 :build-logic:dependencies lockDependencies ktlintCheck detektMain detektTest projectHealth test koverVerify dist

build:
	rm -rf build/dist
	./gradlew dist

-include project.mk
