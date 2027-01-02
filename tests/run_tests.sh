#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
CP=$(printf ':%s' libs/*.jar)
mkdir -p build/testclasses
[[ -f build/test-resources.jar ]] || cp tools/test-resources.jar build/test-resources.jar
java -jar tools/ecj-3.38.0.jar -encoding UTF-8 -1.8 -proc:none -classpath "build/classes${CP}" -d build/testclasses tests/ImportTest.java tests/SyncPlanTest.java tests/DropboxLoopbackTest.java tests/DocumentPlanTest.java tests/FolderDiscoveryTest.java tests/ForegroundSyncTest.java tests/ServiceDataTest.java tests/StageFitTest.java tests/YandexReadPolicyTest.java tests/ConcertPartsTest.java tests/ListScrollAnchorTest.java tests/StageFontPlanTest.java tests/ConcertExportTest.java tests/SectionSwipeTest.java tests/ListOrderTest.java tests/SongSortPlanTest.java tests/NetworkRecoveryGateTest.java tests/StageNavigationTest.java tests/CloudSwitchPlanTest.java tests/RevisionMergeTest.java tests/StagePagePlanTest.java tests/InstallPlanTest.java tests/SyncFingerprintTest.java tests/FreeSongOrderTest.java tests/DragPlanTest.java tests/SyncProgressPlanTest.java tests/SyncVisualPlanTest.java tests/CrossingPlanTest.java
java -cp "build/testclasses:build/shrunk.jar:build/test-resources.jar" ru.myconcert.stage.ImportTest
java -cp "build/testclasses:build/shrunk.jar:build/test-resources.jar" ru.myconcert.stage.SyncPlanTest
java -cp "build/testclasses:build/shrunk.jar:build/test-resources.jar" ru.myconcert.stage.DropboxLoopbackTest
java -cp "build/testclasses:build/shrunk.jar:build/test-resources.jar" ru.myconcert.stage.DocumentPlanTest
java -cp "build/testclasses:build/shrunk.jar:build/test-resources.jar" ru.myconcert.stage.FolderDiscoveryTest
java -cp "build/testclasses:build/shrunk.jar:build/test-resources.jar" ru.myconcert.stage.ForegroundSyncTest
java -cp "build/testclasses:build/shrunk.jar:build/test-resources.jar" ru.myconcert.stage.ServiceDataTest
java -cp "build/testclasses:build/shrunk.jar:build/test-resources.jar" ru.myconcert.stage.StageFitTest
java -cp "build/testclasses:build/shrunk.jar:build/test-resources.jar" ru.myconcert.stage.YandexReadPolicyTest
java -cp "build/testclasses:build/shrunk.jar:build/test-resources.jar" ru.myconcert.stage.ConcertPartsTest
java -cp "build/testclasses:build/shrunk.jar:build/test-resources.jar" ru.myconcert.stage.ListScrollAnchorTest
java -cp "build/testclasses:build/shrunk.jar:build/test-resources.jar" ru.myconcert.stage.StageFontPlanTest
java -cp "build/testclasses:build/shrunk.jar:build/test-resources.jar" ru.myconcert.stage.ConcertExportTest
java -cp "build/testclasses:build/shrunk.jar:build/test-resources.jar" ru.myconcert.stage.SectionSwipeTest
java -cp "build/testclasses:build/shrunk.jar:build/test-resources.jar" ru.myconcert.stage.ListOrderTest

java -cp "build/testclasses:build/shrunk.jar:build/test-resources.jar" ru.myconcert.stage.SongSortPlanTest
java -cp "build/testclasses:build/shrunk.jar:build/test-resources.jar" ru.myconcert.stage.NetworkRecoveryGateTest

python3 tests/ui_layout_regression.py

java -cp "build/testclasses:build/shrunk.jar:build/test-resources.jar" ru.myconcert.stage.StageNavigationTest
java -cp "build/testclasses:build/shrunk.jar:build/test-resources.jar" ru.myconcert.stage.CloudSwitchPlanTest
java -cp "build/testclasses:build/shrunk.jar:build/test-resources.jar" ru.myconcert.stage.RevisionMergeTest
java -cp "build/testclasses:build/shrunk.jar:build/test-resources.jar" ru.myconcert.stage.StagePagePlanTest
java -cp "build/testclasses:build/shrunk.jar:build/test-resources.jar" ru.myconcert.stage.InstallPlanTest
java -cp "build/testclasses:build/shrunk.jar:build/test-resources.jar" ru.myconcert.stage.SyncFingerprintTest
java -cp "build/testclasses:build/shrunk.jar:build/test-resources.jar" ru.myconcert.stage.FreeSongOrderTest
java -cp "build/testclasses:build/shrunk.jar:build/test-resources.jar" ru.myconcert.stage.DragPlanTest
java -cp "build/testclasses:build/shrunk.jar:build/test-resources.jar" ru.myconcert.stage.SyncProgressPlanTest

java -cp "build/testclasses:build/shrunk.jar:build/test-resources.jar" ru.myconcert.stage.SyncVisualPlanTest
java -cp "build/testclasses:build/shrunk.jar:build/test-resources.jar" ru.myconcert.stage.CrossingPlanTest

# Host-only URL regression against the freshly compiled production CloudApi.
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-../.android-sdk}}"
PLATFORM="$SDK/platforms/android-35/android.jar"
java -jar tools/ecj-3.38.0.jar -encoding UTF-8 -1.8 -proc:none -classpath "build/classes:$PLATFORM" -d build/testclasses tests/host/android/util/Base64.java tests/OAuthRedirectTest.java
java -cp "build/testclasses:build/shrunk.jar:$PLATFORM" ru.myconcert.stage.OAuthRedirectTest

java -jar tools/ecj-3.38.0.jar -encoding UTF-8 -1.8 -proc:none -classpath build/classes -d build/testclasses tests/RenamePlanTest.java
java -cp "build/testclasses:build/shrunk.jar" ru.myconcert.stage.RenamePlanTest

java -jar tools/ecj-3.38.0.jar -encoding UTF-8 -1.8 -proc:none -classpath build/classes -d build/testclasses tests/StageHeaderPlanTest.java
java -cp "build/testclasses:build/shrunk.jar" ru.myconcert.stage.StageHeaderPlanTest

java -jar tools/ecj-3.38.0.jar -encoding UTF-8 -1.8 -proc:none -classpath build/classes -d build/testclasses tests/StageBlockPlanTest.java tests/MenuTrianglePlanTest.java
java -cp "build/testclasses:build/shrunk.jar" ru.myconcert.stage.StageBlockPlanTest
java -cp "build/testclasses:build/shrunk.jar" ru.myconcert.stage.MenuTrianglePlanTest

java -jar tools/ecj-3.38.0.jar -encoding UTF-8 -1.8 -proc:none -classpath build/classes -d build/testclasses tests/StageDisplayTextTest.java
java -cp "build/testclasses:build/shrunk.jar:build/test-resources.jar" ru.myconcert.stage.StageDisplayTextTest

java -jar tools/ecj-3.38.0.jar -encoding UTF-8 -1.8 -proc:none -classpath build/classes -d build/testclasses tests/StageViewportPlanTest.java
java -cp "build/testclasses:build/shrunk.jar" ru.myconcert.stage.StageViewportPlanTest

java -jar tools/ecj-3.38.0.jar -encoding UTF-8 -1.8 -proc:none -classpath build/classes -d build/testclasses tests/SongPreviewPlanTest.java
java -cp "build/testclasses:build/shrunk.jar" ru.myconcert.stage.SongPreviewPlanTest


java -jar tools/ecj-3.38.0.jar -encoding UTF-8 -1.8 -proc:none -classpath build/classes -d build/testclasses tests/StageTurnPlanTest.java
java -cp "build/testclasses:build/shrunk.jar" ru.myconcert.stage.StageTurnPlanTest

java -jar tools/ecj-3.38.0.jar -encoding UTF-8 -1.8 -proc:none -classpath build/classes -d build/testclasses tests/ThemePaletteTest.java
java -cp "build/testclasses:build/shrunk.jar" ru.myconcert.stage.ThemePaletteTest

java -jar tools/ecj-3.38.0.jar -encoding UTF-8 -1.8 -proc:none -classpath build/classes -d build/testclasses tests/AuthClipboardPlanTest.java
java -cp "build/testclasses:build/shrunk.jar" ru.myconcert.stage.AuthClipboardPlanTest
python3 tests/check_color_sync.py
