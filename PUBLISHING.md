# GitHub publishing checklist

## Commit to the source repository

The following source and project files should be committed:

```text
.github/workflows/android.yml
.gitattributes
.gitignore
LICENSE
PUBLISHING.md
README.md
THIRD_PARTY_NOTICES.md
build.gradle
settings.gradle
gradle.properties
gradlew
gradlew.bat
gradle/wrapper/gradle-wrapper.jar
gradle/wrapper/gradle-wrapper.properties
app/build.gradle
app/proguard-rules.pro
app/src/main/AndroidManifest.xml
app/src/main/assets/README.md
app/src/main/assets/*.bin  (recommended firmware only)
app/src/main/java/**
app/src/main/res/**
```

## Do not commit

```text
*.apk
*.aab
local.properties
keystore.properties
*.jks
*.keystore
.gradle/
**/build/
hs_err_pid*.log
replay_pid*.log
captures/
```

| Recommended asset | SHA-256 |
|---|---|
| `DIS_WMDLB25FKA0960_v601_blueEncrypt.bin` | `7B1FE3E991E46BD17AE0F5BFD817EFCAA00B94A4C895B58752C1E3742321E6F5` |
| `DIS_WMDLB25FKA0960_v601_speed.bin` | `896707ACFF852BA2C8902AD6C9B424690130E72B3B2F5094EA0F0B3939B99973` |
| `DIS_WMDLB25FKA0960_v601_time_voltage_v1_blueEncrypt.bin` | `406B2D3BC67CA73159D2308975D3DB827D80671427859FBF133C3147034D803A` |
| `DIS_WMDLB25FKA0960_v601_display_full_v4_time_voltage_v1_blueEncrypt.bin` | `AA3F4C55AAB061A9B5F76FC685369572C4E5A19D352325501C93997C66763260` |
| `DIS_WMDLB25FKA0960_v601_time_voltage_v2_index33_blueEncrypt.bin` | `9374BE930B5C176270A3C2E0001A9FBFE8B1AC5095C890A1DB170822BEAF23E5` |
| `DIS_WMDLB25FKA0960_v601_display_full_v4_time_voltage_v2_index33_blueEncrypt.bin` | `EEFCB3C7A4A13F295E041A79B0FF09AC0CC434E37A0F8DB7102446C5AE1C74DC` |
| `TFT_Z019CYX25E8C8297_v341_blueEncrypt.bin` | `6610F143CC2C11B0EDE7815DB923E775F0751AEA42653995B7EB063C02583BFA` |
| `TFT_Z019CYX25E8C8297_v341_custom_eye_blueEncrypt.bin` | `7888E9B90254DF5E74BFEF99E1C44C8EA9A76759CCF09DA804AF137222BF1929` |

These paths are covered by `.gitignore`.

## Suggested commands

```bash
git init
git add .
git status
git commit -m "Initial open-source release"
git branch -M main
git remote add origin https://github.com/USERNAME/NinebotDebug.git
git push -u origin main
```

Before pushing, run:

```bash
git status --ignored
git grep -n -I -E "password|secret|keystore|token|api[_-]?key"
```

## Releases

Source code can be committed normally. If distributing a compiled APK through
GitHub Releases:

- use a dedicated release signing key;
- never upload the signing keystore or passwords;
- include only the recommended firmware binaries listed above;
- publish hashes next to release artifacts.
