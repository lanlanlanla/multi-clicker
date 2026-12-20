# Third-Party Notices

This software incorporates material from third parties.

MultiClicker's own source code, launcher, build scripts and documentation are
licensed under the MIT License. See [LICENSE](LICENSE).

---

## JNativeHook 2.2.2

Source: https://github.com/kwhat/jnativehook (tag `2.2.2`)

Copyright (C) 2006-2021 Alexander Barker and contributors.
See [licenses/JNativeHook-AUTHORS](licenses/JNativeHook-AUTHORS).

License: GNU Lesser General Public License v3.0 or later (LGPL-3.0-or-later).
Upstream is dual-licensed under GPL-3.0 and LGPL-3.0; this project uses it
under the LGPL-3.0 option.

Distributed files (unmodified official release binaries):

- `lib/jnativehook.jar` — SHA-1 `183dd1fb8927b008761802bb402629d5749b15d0`,
  matches Maven Central `com.github.kwhat:jnativehook:2.2.2`
- `lib/JNativeHook-2.2.2.x86_64.dll`

License texts: [licenses/COPYING.md](licenses/COPYING.md) (GPL-3.0),
[licenses/COPYING.LESSER.md](licenses/COPYING.LESSER.md) (LGPL-3.0 additional permissions).

The library is used unmodified as a separate component. To replace or relink it,
replace the two files under `lib/` (source layout) or the corresponding files under
`%LOCALAPPDATA%\MultiClicker\app-1.0.1\app\` (portable exe), or modify them and
rebuild with `scripts/build.ps1`.

---

## OpenJDK 17 Runtime

Bundled with the portable executable `MultiClicker-Portable.exe` only
(created by JDK `jpackage`).

Source: https://openjdk.org/ (builds, e.g. https://github.com/adoptium/temurin17-binaries)

License: GNU General Public License v2 with the Classpath Exception
(SPDX: `GPL-2.0-only WITH Classpath-exception-2.0`).

License texts: [licenses/openjdk/](licenses/openjdk/)
(`GPLv2-LICENSE.txt`, `ASSEMBLY_EXCEPTION.txt`, `ADDITIONAL_LICENSE_INFO.txt`).
The same texts are also included in the extracted runtime under
`runtime/legal/java.base/` in the portable runtime directory.

The runtime is redistributed unmodified.

---

## .NET Framework (launcher, build-time only)

`launcher/launcher.cs` is compiled with `csc.exe` against the .NET Framework
that ships with Windows. The .NET Framework itself is not redistributed; the
launcher source is part of this project and is licensed under the MIT License.

---

## Disclaimer

MultiClicker is a general-purpose desktop automation tool (simulated mouse
input). Use it only in environments you are authorized to operate, and comply
with the terms of service of any software or platform involved and with
applicable laws. The software is provided "AS IS", without warranty of any
kind; see [LICENSE](LICENSE).
