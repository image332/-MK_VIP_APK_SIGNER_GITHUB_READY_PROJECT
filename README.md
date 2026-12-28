# MK VIP APK SIGNER

A Java Android project with GitHub Actions build support.

## Build automatically with GitHub

1. Create a new GitHub repository.
2. Upload **all files and folders from this project** to the repository root.
3. Open the repository's **Actions** tab.
4. Select **Android APK Build** and tap **Run workflow**, or push a commit to `main` / `master`.
5. Open the completed workflow run.
6. Under **Artifacts**, download `MK-VIP-APK-SIGNER-debug`.
7. Extract the ZIP to get `app-debug.apk`.

The workflow uses Java 17 and Gradle 8.7. It builds the debug APK and stores it as a downloadable GitHub Actions artifact for 14 days.

## App use

1. Select an APK you own or are authorized to sign.
2. Select the matching JKS keystore.
3. Enter the key alias, keystore password, and key password.
4. Tap **SIGN APK** and choose the output folder in the Android file picker.

## Important

- This project signs APKs; it does not inject the earlier MK VIP runtime integrity guard into arbitrary APKs.
- The keystore must contain a private key and matching certificate under the chosen alias.
- Signing changes the APK signature. An app installed with a different signing key cannot be updated using this output.
- Keep the keystore and passwords private.
- The project has not been compiled or device-tested in this environment.
