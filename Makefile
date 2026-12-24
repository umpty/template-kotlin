COVERAGE ?= 90
SHELL := bash
GRADLE := sh ./gradlew
SHA256 := $(shell command -v shasum > /dev/null && echo shasum -a 256 || echo sha256sum)

.PHONY: check setup fmt lint test audit lock build sbom notices verify-wrapper verify-locks

OSV_VERSION := 2.8.0
OSV_SHA256_darwin_amd64 := 50661472be93586c427e9bcb285663570e1498f1fa6524e3de539cf6fe23b784
OSV_SHA256_darwin_arm64 := 43dae2cfd45e3ccddeef50218a098a89b35e6f72aad500b94095cea58fad3ee8
OSV_SHA256_linux_amd64 := 8ef2f8645e489d8801cfa658c6e7baca2a51e8972170a09e80bedd4ccb768494
OSV_SHA256_linux_arm64 := ec0fa80a543d7d932b9dbc2e8dab5ccf683a10ca236dde51070509bb04a43f63
OSV_SHA256_windows_amd64.exe := ab2fb619a98d3288f99d275e4076054abf70d0acdc79b27a88c083533d2aed47
OSV_SHA256_windows_arm64.exe := ad51a823ef7550f29cd6d7d31167ee4943e1f97d8acfdcc6864334381aa4fd1e
OSV_PLATFORM := $(shell uname -sm | tr 'A-Z ' 'a-z_' | sed -e 's/x86_64/amd64/' -e 's/aarch64/arm64/' -e 's/^[a-z0-9]*_nt[^_]*_\(.*\)/windows_\1.exe/')
OSV := .tools/osv-scanner-$(OSV_VERSION)-$(OSV_PLATFORM)

check: lint test audit

setup: verify-wrapper $(OSV)

$(OSV):
	mkdir -p .tools
	curl -fsSL -o $@.part https://github.com/google/osv-scanner/releases/download/v$(OSV_VERSION)/osv-scanner_$(OSV_PLATFORM)
	echo "$(OSV_SHA256_$(OSV_PLATFORM))  $@.part" | $(SHA256) -c
	chmod +x $@.part
	mv $@.part $@

verify-wrapper:
	version=$$(sed -n 's/^distributionUrl=.*gradle-\(.*\)-bin\.zip$$/\1/p' gradle/wrapper/gradle-wrapper.properties) && echo "$$(curl -fsSL https://services.gradle.org/distributions/gradle-$$version-wrapper.jar.sha256)  gradle/wrapper/gradle-wrapper.jar" | $(SHA256) -c

verify-locks:
	rm -rf build/locks
	mkdir -p build/locks
	tar -cf - --exclude=.git --exclude=.gradle --exclude=.kotlin --exclude=.tools --exclude=build --exclude='*.lockfile' . | tar -xf - -C build/locks
	cd build/locks && $(GRADLE) --write-locks :build-logic:dependencies lockDependencies > /dev/null
	cat $$(find . -name '*.lockfile' -not -path '*/build/*' | sort) > build/locks.txt
	cd build/locks && cat $$(find . -name '*.lockfile' -not -path '*/build/*' | sort) | diff ../locks.txt - || { echo "The lockfiles do not match the build files. Run make lock." >&2; exit 1; }

fmt:
	$(GRADLE) --no-build-cache ktlintFormat

lint: verify-locks
	$(GRADLE) --continue ktlintCheck detektSources projectHealth classes testClasses

test:
	$(GRADLE) test koverVerify -Pcoverage=$(COVERAGE)

audit: verify-wrapper sbom $(OSV)
	$(OSV) scan source $$(find . \( -name gradle.lockfile -o -name buildscript-gradle.lockfile \) -not -path '*/build/*' | sed 's/^/--lockfile=/')
	set -o pipefail; jq --slurp --slurpfile checked gradle/licenses.json --from-file gradle/licenses.jq build/dist/*.cdx.json | jq --from-file .github/licenses.jq
	$(GRADLE) shipped
	gradle/notices.sh build/NOTICES

lock:
	find . -name '*.lockfile' -not -path './.git/*' -delete
	perl -0pi -e 's|\s*<components>.*</components>||s' gradle/verification-metadata.xml
	$(GRADLE) --write-locks --refresh-dependencies --write-verification-metadata sha256 :build-logic:dependencies lockDependencies cyclonedxDirectBom > /dev/null

build: notices
	rm -rf build/dist
	$(GRADLE) dist

sbom:
	rm -f build/dist/*.cdx.json
	$(GRADLE) sbom

notices: sbom
	$(GRADLE) shipped
	gradle/notices.sh NOTICES

-include project.mk
