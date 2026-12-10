# MHD Tunnel

MHD Tunnel is a minimal Android VPN client built around Xray, a single built-in subscription, and a simple connect/disconnect interface. Its Android application is derived from v2rayNG and retains the applicable upstream license and copyright notices.

## Features

- VPN-only operation. Root and local-proxy start modes are not exposed.
- Minimum Android version: Android 7.0 (API 24).
- Application ID: `com.mhdlabs.tunnel`.
- One built-in HTTPS subscription, refreshed when the app starts.
- JSON-array parsing that selects the single aggregate Xray configuration containing balancers and observatory settings.
- Validation of outbound tags, balancer selectors, fallback tags, and routing balancer references before replacing the cached configuration.
- The selected aggregate is used as the runtime custom configuration. Its local mixed/SOCKS inbound must listen on `127.0.0.1:10808` with UDP enabled for the HEV VPN adapter.
- Existing routing, DNS, transport, outbound, and UDP rules are not intentionally rewritten. The VPN service adds its own TUN inbound only when the HEV adapter is disabled.
- The last valid configuration is cached locally so a temporary subscription outage does not erase the working configuration.

## Repository layout

The Android Gradle project lives at the repository root. Application sources and resources are in `app/`; the Gradle wrapper, build scripts, and version catalog are also at the root.

The required native/core dependencies are checked out as root-level submodules:

- `AndroidLibXrayLite`: Xray Android library source and version reference.
- `hev-socks5-tunnel`: HEV VPN adapter source.

These are build dependencies, not optional project links. The workflows use the checked-out HEV source to build native libraries and download the Xray Android AAR matching the submodule's selected release tag.

## Build with GitHub Actions

Add this repository Actions secret:

| Secret | Purpose |
| --- | --- |
| `MHD_SUBSCRIPTION_URL` | HTTPS URL returning the subscription JSON array |

No Android signing secrets are needed. Every workflow run generates a fresh random Android signing keystore and random passwords on the temporary GitHub Actions runner. All APK variants from that run share that run's key. The keystore is stored outside the checkout, is not included in the artifact, and is deleted at the end of the job.

**A new workflow run has a different signing identity.** Android cannot install its APK over a build signed by an earlier run. Uninstall the previous MHD Tunnel build before installing a newly built APK. Uninstalling also deletes the previous installation's local data and cached subscription.

The signed sideload build workflow runs automatically on pushes to `master`. You can also start it manually from **Actions → Build MHD Tunnel (sideload) → Run workflow**. The sideload APK artifacts are temporary and are retained for seven days.

The subscription response must be a JSON array containing exactly one aggregate Xray configuration. That object must contain a non-empty `outbounds` array, `routing.balancers`, and an `observatory` object. Every balancer selector and fallback tag must resolve to an aggregate outbound; routing `balancerTag` and `outboundTag` references must resolve to declared balancers and outbounds respectively.

## Security notes

- GitHub Actions Secrets keep values out of the public repository source, but they do not make values embedded in a delivered APK secret.
- `MHD_SUBSCRIPTION_URL` is compiled into the application. Anyone who obtains the APK can inspect it and recover the URL. If the URL grants access to the subscription, treat it as exposed to APK recipients.
- The downloaded Xray configuration is stored on the device so the client can reuse the last valid configuration while offline. Server credentials inside that configuration are therefore available to a sufficiently capable device owner.
- Android 17 and newer may request the local-network permission because the HEV adapter hands VPN traffic to the loopback Xray inbound.
- This repository is public. Artifacts produced by workflows in a public repository must not be treated as private downloads. Make the repository private before relying on GitHub Actions artifacts for private distribution.
- A new random signing key is generated for every build. APKs from different workflow runs cannot update one another. The temporary keystore is not included in the uploaded artifact.

## Build and tests

Run these commands from the repository root:

```bash
./gradlew test
./gradlew assembleSideloadDebug
```

The build workflow runs JVM unit tests, assembles signed sideload release APKs, and uploads the APKs and test reports as temporary Actions artifacts. It does not publish a GitHub Release. The subscription parser has JVM regression tests.

A successful compile or APK assembly does not prove that the VPN starts correctly on a physical Android device. The final connection flow still requires a device test with a valid subscription endpoint and an authorized network configuration.

## License and attribution

This project is distributed under GNU GPL-3.0. The repository retains the applicable upstream source notices and the in-app open-source license information. See [LICENSE](LICENSE).
