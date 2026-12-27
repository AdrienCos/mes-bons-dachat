{
  description = "Mes bons d'achat";

  inputs.nixpkgs.url = "github:NixOS/nixpkgs/nixos-unstable";

  outputs =
    { nixpkgs, ... }:
    let
      system = "x86_64-linux";
      pkgs = import nixpkgs {
        inherit system;
        config = {
          allowUnfree = true;
          android_sdk.accept_license = true;
        };
      };
      buildToolsVersion = "36.0.0";
      androidSdk =
        (pkgs.androidenv.composeAndroidPackages {
          platformVersions = [ "37.2" ];
          buildToolsVersions = [ buildToolsVersion ];
          includeCmake = false;
        }).androidsdk;
      sdkRoot = "${androidSdk}/libexec/android-sdk";
    in
    {
      devShells.${system}.default = pkgs.mkShell {
        packages = [
          pkgs.jdk21
          androidSdk
        ];
        JAVA_HOME = pkgs.jdk21.home;
        ANDROID_HOME = sdkRoot;
        # Gradle fails if an inherited value differs from ANDROID_HOME.
        ANDROID_SDK_ROOT = sdkRoot;
        # The aapt2 that Gradle downloads from Maven does not run on NixOS.
        GRADLE_OPTS = "-Dorg.gradle.project.android.aapt2FromMavenOverride=${sdkRoot}/build-tools/${buildToolsVersion}/aapt2";
      };

      packages.${system} = {
        # Kept out of the dev shell: the system image is a large download.
        emulator = pkgs.androidenv.emulateApp {
          name = "emulator";
          platformVersion = "36";
          abiVersion = "x86_64";
          systemImageType = "google_apis";
          androidAvdFlags = "-d pixel_6";
        };

        dummy-vouchers = pkgs.writers.writePython3Bin "dummy-vouchers" {
          libraries = [ pkgs.python3Packages.reportlab ];
        } ./scripts/dummy_vouchers.py;
      };
    };
}
