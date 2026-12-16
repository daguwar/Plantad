# Dev container

Open the repo in VS Code and run **Dev Containers: Reopen in Container**.
On immutable distros like Fedora Bluefin, point VS Code at the system podman
(`podman machine init && podman machine start`, then set the Docker host to
`unix://$XDG_RUNTIME_DIR/podman/podman.sock`); no system-wide installs needed.

The container preinstalls JDK 17 and the Android SDK (API 35, build-tools,
platform-tools, emulator, x86_64 system image), so inside it you can run:

```bash
./gradlew assembleDebug testDebugUnitTest
```

Notes:
- `local.properties` is gitignored; create it with `PERENUAL_API_KEY=...` if you
  want live care-data fetching. The build also works without it.
- Gradle caches live in a named volume (`plantad-gradle-cache`), so rebuilds
  stay fast across container recreations.
- Instrumented UI/DAO tests (`connectedDebugAndroidTest`) need an emulator or
  phone. KVM is usually not available inside the container, so run them against
  an emulator/device on the host: start it on the host, forward adb
  (`adb connect <host-ip>:5555` after `adb -s emulator-5554 forward tcp:5555 tcp:5555`
  style setups), or simply run `./gradlew connectedDebugAndroidTest` on the host
  with the repo checked out locally.
