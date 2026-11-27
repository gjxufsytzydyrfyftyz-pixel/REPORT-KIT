# ReportKit by Monkey Group

**ReportKit** is a 100% offline Android utility for capturing, trimming, watermarking, compressing, and bundling gameplay proof into shareable reports—with zero internet or storage permissions.

## Download APK from GitHub

1. Open the **Releases** tab on the right side of this GitHub repository and download **`ReportKit-release.apk`** (or **`ReportKit-debug.apk`**).
2. Alternatively, open the **Actions** tab, select the latest **Build & Release ReportKit APK** run, and download the **`ReportKit-APKs`** artifact.
3. On your Android device, tap the downloaded `.apk` to install.

## Publishing Updates & Creating a Release

- Pushing to `main` automatically runs tests and builds downloadable APKs in the **Actions** tab.
- To publish a versioned **GitHub Release**, either:
  - Push a git tag (for example: `git tag v1.0.0 && git push origin v1.0.0`), or
  - Click **Actions → Build & Release ReportKit APK → Run workflow** with **Publish a GitHub Release** checked.
- *(Optional)* To sign release APKs with your own upload keystore in GitHub Actions, add repository secrets `RELEASE_KEYSTORE_BASE64`, `STORE_PASSWORD`, and `KEY_PASSWORD` (alias `upload`). If omitted, CI uses an ephemeral signing key so builds always succeed.

## Privacy & Architecture

- **Zero Permissions**: Uses Android's zero-permission **System Photo Picker** (`PickVisualMedia`) and `FileProvider` sharing. No `INTERNET` or storage permissions are declared.
- **1.00 GB Local Sandbox**: Enforces a strict 1.00 GB storage limit with a live usage meter, auto-delete timer (`1h`–`3d`), and instant purge controls.
- **Lite Editor & Compressor**: Media3 `ExoPlayer` + `Transformer` pipeline supporting trim, playback speed, mute, crop, custom image/text watermarks, and a one-tap **Discord (< 20 MB)** preset.
