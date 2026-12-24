COVERAGE ?= 90
SHELL := bash
GRADLE := sh ./gradlew
SHA256 := $(shell command -v shasum > /dev/null && echo shasum -a 256 || echo sha256sum)

.PHONY: check setup fmt lint test audit lock build sbom notices verify-wrapper verify-locks

OSV_VERSION := 2.7.1
OSV_SHA256_darwin_amd64 := b8420d5485ba792626315f1bf9a5a2046e971d38eea75bf9090c38852dbc3b1b
OSV_SHA256_darwin_arm64 := b22c02877a811c8f78956e8643efa554932b7378f590d13f8e97d4e9448a29f3
OSV_SHA256_linux_amd64 := fb7dab19a8bd9bbe5c3189f09d4b7ee1820c9553a23bac202648a56efd2f6ee8
OSV_SHA256_linux_arm64 := 983d22fbad9724514e3fcc6acc83b5fa64c5ffa6b0d9f510028f22c1b223ff81
OSV_SHA256_windows_amd64.exe := 7121dcf420aefbbf89a7f0050c4d3094e079ff93afd334dfc96f16b02ec85800
OSV_SHA256_windows_arm64.exe := 5f3998b55c9268f8468502bbcb60645038fd5b145ee5e685e6ae2a32e923afc7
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
