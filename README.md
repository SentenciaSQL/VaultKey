# VaultKey

VaultKey is a premium offline Android password manager. It stores credentials only on your device, encrypts sensitive fields with AES-256-GCM, and never depends on a backend, cloud sync, accounts, analytics, or subscriptions.

## Features

- Friendly onboarding and master-password vault setup
- Biometric unlock via Android Keystore-wrapped vault key
- Home dashboard with security overview, favorites, and recent items
- Full vault browsing with search, category filters, sorting, and favorites
- Credential create / edit / detail flows with strength feedback
- Secure password generator powered by `SecureRandom`
- Light, dark, and system themes
- Auto-lock, manual lock, clipboard auto-clear
- Encrypted local backup export and import
- Screenshot protection (`FLAG_SECURE`) and backup exclusion for vault data

## Architecture

VaultKey follows MVVM with Clean Architecture boundaries:

- `presentation/` — Compose UI, navigation, ViewModels
- `domain/` — models, repository contracts, use cases
- `data/` — Room / DataStore-backed repository implementations
- `core/` — security, encryption, database, datastore, design system, DI

State flows through immutable UI state objects and `StateFlow`. Business logic stays out of composables.

## Technology Stack

- Kotlin
- Jetpack Compose + Material 3
- Navigation Compose
- Hilt
- Room
- DataStore Preferences
- Kotlin Coroutines / Flow
- Android Keystore
- BiometricPrompt
- Gradle Kotlin DSL + Version Catalog

## Security Model

1. A random 256-bit vault key is generated during setup.
2. The master password is stretched with **PBKDF2-HMAC-SHA256** (310,000 iterations) and a per-vault random salt.
3. The vault key is wrapped with the derived key and stored locally.
4. Credential secrets (username, email, password, notes) are encrypted with **AES-256-GCM** before Room persistence.
5. Optional biometric unlock wraps a second copy of the vault key with an Android Keystore key that requires strong biometric authentication.
6. Biometrics never replace the master password. They only unlock a Keystore-protected wrap of the same vault key.
7. The vault locks after configurable inactivity or on demand.
8. Forgotten master passwords cannot be recovered by the app.

## Local Data Storage

| Store | Contents |
| --- | --- |
| Room (`vaultkey.db`) | Credential metadata + ciphertext fields, custom categories |
| DataStore | Theme, timeouts, generator defaults, vault setup flags, wrapped keys, salt |
| Android Keystore | Biometric wrapping key |
| App cache | Temporary encrypted backup files for share/export |

Android auto-backup and device-transfer extraction of vault data are disabled.

## Build and Installation

### Requirements

- Android Studio Ladybug or newer (or JDK 17 + Android SDK 35)
- minSdk 28 / targetSdk 35

### Build

```bash
./gradlew :app:assembleDebug
```

Install the debug APK:

```bash
./gradlew :app:installDebug
```

Release:

```bash
./gradlew :app:assembleRelease
```

## Screenshots

Add device screenshots here after running the app:

- Onboarding / welcome
- Unlock
- Home dashboard
- Vault list
- Credential detail
- Password generator
- Settings

## Package

`dev.andresfrias.vaultkey`
