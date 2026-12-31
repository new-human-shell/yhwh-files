.PHONY: build
build:
	./gradlew assembleDebug


.PHONY: db
db: ; @cat -- EDITING.md

.PHONY: apk-publish publish-apk
apk-publish publish-apk:
	gh workflow run update-apps.yml --repo thedynamiclinker/thedynamiclinker.com --ref master -f app=Files
