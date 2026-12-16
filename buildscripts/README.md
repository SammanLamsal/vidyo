# Native build (libmpv)

These scripts build libmpv and its dependencies (FFmpeg, libass, libplacebo, …) for Android.
Gradle only builds the small JNI glue in `app/src/main/jni`, linking it against the libraries
produced here, so run these scripts once before the first app build and again whenever a pinned
version in `include/depinfo.sh` changes.

Vendored from [mpv-android](https://github.com/mpv-android/mpv-android) at commit
`2353421a51399e751780e90ef594dd72f781ef26` (MIT, see `LICENSE`). Changes from upstream:
mpv, FFmpeg, libass, libplacebo and dav1d are pinned to release tags, and the step that built
mpv-android's own APK is removed.

The resulting FFmpeg is configured with `--enable-gpl --enable-version3`, so an APK that bundles
it is effectively GPL-3.0-or-later.

## Prerequisites

Linux or macOS, with `meson ninja nasm autoconf automake libtool gperf pkg-config wget unzip` and
a JDK (`javac`) on `PATH`. `devenv.nix` provides all of these. On Fedora without nix:

```sh
sudo dnf install meson ninja-build nasm autoconf automake libtool gperf pkgconf wget unzip
```

To reuse an existing Android SDK instead of downloading one, link it first:

```sh
mkdir -p sdk && ln -s "$ANDROID_HOME" sdk/android-sdk-linux
```

## Build

```sh
./download.sh
./buildall.sh --arch arm64
./buildall.sh --arch x86_64
```

The libraries land in `prefix/<arch>/lib`, where `app/build.gradle.kts` picks them up.
