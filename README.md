# Thetext3

Thetext3 is an Android IDE project focused on Pawn and open.mp development.

## Direction

The project is being rebuilt around the Android implementation and Code-OSS workbench architecture used by [VSCodroid](https://github.com/rmyndharis/VSCodroid), rather than a minimal text editor. Planned adaptation includes:

- VS Code workbench and editor experience
- Android-friendly keyboard row and touch interaction
- Local workspace and file management
- Integrated terminal and development tools
- Pawn / open.mp language support and workflows

## Upstream and licensing

VSCodroid is distributed under the MIT License. Any VSCodroid source incorporated into Thetext3 must retain its original copyright and license notices. Thetext3 branding and application identity are separate from the upstream project's name and artwork.

Upstream source: https://github.com/rmyndharis/VSCodroid

## Build status

The current repository is not yet a complete VSCodroid source import. The full upstream build also relies on its Code-OSS server build, patches, scripts, native binaries, and toolchain assets. Do not treat the current APK as a complete VS Code-based IDE until those components have been integrated and the Android build has passed.
