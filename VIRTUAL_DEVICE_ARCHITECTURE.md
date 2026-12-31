# Standalone Virtual Device — Architecture Decision

## User goal
Provide a separate Android-like environment that behaves as a second phone: its own app space, app data, accounts, settings, and lifecycle, without mixing those with the Huawei host environment.

## Important platform boundary
The current BlackBox codebase is an application-level virtualization/container framework. It can virtualize application processes and app data within the host Android process/runtime, but it does not boot a second Android kernel or create a fully independent Android OS installation.

The target handset is Huawei nova 7 SE, Android 10 / API 29, ARM64, with a locked bootloader. Android's modern Android Virtualization Framework (AVF) is not a usable route on this target: it depends on newer platform and device support and cannot be added as an ordinary APK feature on Android 10. A true second-phone VM would require OS/hypervisor support from the device firmware or a separate device. Do not claim full OS isolation on this handset.

## Chosen implementation direction
Build the strongest honest app-level virtual-device profile on top of BlackBox, and keep the design modular so a future supported VM backend can replace the runtime.

### Layer A — Host adapter
- Runs as a normal Android app on the host.
- Requests only ordinary app permissions.
- Does not modify host system packages, account store, or system settings.
- Exposes host capability information but never reports host GMS as guest GMS.

### Layer B — Virtual device profile
- A named guest profile with a unique internal ID.
- Separate virtual app install registry and virtual app data roots, managed by the BlackBox runtime.
- Guest-scoped preferences for display/device profile, locale, timezone, and app permissions where the runtime supports them.
- Explicit create / start / stop / reset / delete lifecycle.
- No access to host contacts, SMS, files, accounts, or location unless the user explicitly grants a bridge.
- Clear warning that process, kernel, hardware, and some system services remain shared with the host.

### Layer C — Compatibility and service probe
- Detects whether Google Play services is installed in the host and whether it is visible to the host app.
- Separately reports whether the virtual runtime can see or launch the package inside the guest.
- Does not copy host GMS into the guest or claim that visibility means functional GMS.
- Does not patch signatures, spoof Google identity, bypass Play Integrity, device certification, licensing, or billing.
- Reports each capability as: available, unavailable, or not tested.

### Layer D — Guest diagnostics
- Reports host Android API, ABI, app build, runtime readiness, virtual profile ID, and guest app registry.
- Tests package visibility and intent resolution only.
- Does not inspect or forge signing certificates.
- Test results distinguish host state from guest state.

## Google services policy
Only use Google Play services packages obtained through an authorized official distribution route and permitted for the target environment. Do not bundle APKs scraped from third-party mirrors or copy proprietary system components from another phone. If no authorized route is available, keep the guest GMS state as unavailable and document the limitation.

## Acceptance gates
1. APK builds reproducibly on GitHub Actions.
2. Host app launches on Android 10 / ARM64.
3. A guest profile can be created, started, stopped, reset, and deleted.
4. Installing a test APK into the guest does not install it on the host.
5. Guest app data survives guest stop/start and is removed on guest reset/delete.
6. Host and guest package/app-data observations are reported separately.
7. A Google-services compatibility report is produced without signature spoofing or integrity bypass.
8. On-device testing is required before claiming runtime isolation or compatibility.

## Non-goal for this device
Do not label the result a full virtual Android phone, Android VM, or independent operating system. The accurate product description for this hardware is **isolated virtual app space / virtual device profile**, with documented shared host boundaries.
