# GMS Native Lab

An isolated research branch for evaluating whether genuine Google Mobile Services can run inside an Android app-virtualization container.

## Device target
- Huawei nova 7 SE
- Android 10 / API 29
- ARM64

## Non-negotiable constraints
- Do not bundle proprietary Google APKs from unofficial sources.
- Do not forge Google package signatures or claim a spoofed signature is genuine.
- Do not bypass Play Integrity, device certification, licensing, or account security.
- Do not silently replace genuine GMS with microG.
- Clearly distinguish build success, package installation, service initialization, sign-in, and app compatibility.

## Architecture investigation
The existing BlackBox host is an app-level virtualization framework. It does not provide the privileged system image, platform signing keys, system permissions, or certified device environment that a normal GMS installation expects.

The prototype must first establish which GMS components can legally and technically be installed and started in the virtual user space, and which capabilities require host-OS integration. No GMS APKs are bundled at this stage.

## Validation gates
1. Build reproducibly for ARM64 and Android 10.
2. Verify the container launches and installs a harmless test APK.
3. Verify package manager visibility and process/service startup for each permitted GMS component.
4. Test Google account sign-in only through supported, genuine flows.
5. Test dependent apps individually; do not infer compatibility from a successful install.
6. Record logs and explicit pass/fail results for each gate.

## Initial status
Research scaffold only. No claim that genuine GMS is operational.
