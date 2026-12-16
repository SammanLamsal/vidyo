{ pkgs, ... }:

{
  android = {
    enable = true;
    # 36 is only here for its emulator image: surfaceflinger in the 37.0 image
    # crash-loops on emulator 37.3.9 (hasReadColorBufferDma assertion).
    platforms.version = [ "37.0" "36" ];
    buildTools.version = [ "36.0.0" ];
    # 30.0.16248370 must match v_ndk_n in buildscripts/include/depinfo.sh and
    # ndkVersion in app/build.gradle.kts. If nixpkgs' androidenv doesn't offer
    # it yet, install it with sdkmanager instead.
    ndk.version = [ "30.0.16248370" ];
    abis = [ "x86_64" ];
  };

  # Host tools for the native libmpv build in buildscripts/.
  packages = with pkgs; [
    meson
    ninja
    nasm
    autoconf
    automake
    libtool
    gperf
    pkg-config
    wget
    unzip
  ];

  # Matches toolchainVersion in gradle/gradle-daemon-jvm.properties, so Gradle
  # doesn't auto-download a JDK from foojay (those binaries don't run on NixOS).
  languages.java.jdk.package = pkgs.jdk25;

  scripts.create-avd.exec = ''
    avdmanager create avd --force --name vidyo --device pixel_7 \
      --package "system-images;android-36;google_apis_playstore;x86_64"
  '';

  # The android module puts the build-tools and NDK libc++ on LD_LIBRARY_PATH,
  # which shadows the emulator's bundled libc++ and crashes it on startup.
  scripts.start-emulator.exec = ''
    env -u LD_LIBRARY_PATH emulator -avd vidyo "$@"
  '';
}
