; The Windows installer: installs the app together with its tunnel core (xray.exe, wintun.dll
; and the geo files), a Start Menu entry and an uninstaller. Built by
; .github/workflows/release.yml:
;   ISCC.exe /DAppVersion=2.8.0 windows\installer.iss
#define AppName "Ralysnd"
#define AppPublisher "Raalysnd"
#define AppUrl "https://github.com/Raalysnd/ralysnd"
#ifndef AppVersion
  #define AppVersion "0.0.0"
#endif
; Prepared by the workflow: the Flutter bundle (build\windows\x64\runner\Release) plus the
; tunnel core, which the installer puts next to Ralysnd.exe.
#define BundleDir "..\dist\bundle"

[Setup]
; Ralysnd's own AppId (distinct from upstream MiliConfig, so both can coexist). Keep it:
; Windows uses it to update an installed copy instead of adding another.
AppId={{8CE8AD1F-B3A2-4C77-A929-7B4487A3C285}
AppName={#AppName}
AppVersion={#AppVersion}
AppVerName={#AppName} {#AppVersion}
AppPublisher={#AppPublisher}
AppPublisherURL={#AppUrl}
AppSupportURL={#AppUrl}
AppUpdatesURL={#AppUrl}/releases
DefaultDirName={autopf}\{#AppName}
DefaultGroupName={#AppName}
DisableProgramGroupPage=yes
; A whole-system tunnel needs administrator rights: the installer needs them to write to
; Program Files, and the app asks Windows for them itself at launch.
PrivilegesRequired=admin
LicenseFile=..\LICENSE
OutputDir=..\dist
OutputBaseFilename=ralysnd-{#AppVersion}-windows-x64-setup
SetupIconFile=runner\resources\app_icon.ico
UninstallDisplayIcon={app}\{#AppName}.exe
Compression=lzma2/max
SolidCompression=yes
WizardStyle=modern
CloseApplications=yes

[Languages]
Name: "english"; MessagesFile: "compiler:Default.isl"

[Tasks]
Name: "desktopicon"; Description: "{cm:CreateDesktopIcon}"; GroupDescription: "{cm:AdditionalIcons}"

[Files]
Source: "{#BundleDir}\*"; DestDir: "{app}"; Excludes: "portable.mode"; Flags: ignoreversion recursesubdirs createallsubdirs

[Icons]
Name: "{group}\{#AppName}"; Filename: "{app}\{#AppName}.exe"
Name: "{autodesktop}\{#AppName}"; Filename: "{app}\{#AppName}.exe"; Tasks: desktopicon

[Run]
Filename: "{app}\{#AppName}.exe"; Description: "{cm:LaunchProgram,{#AppName}}"; Flags: nowait postinstall skipifsilent

[UninstallDelete]
; Clean up all user settings, nodes, engine runtimes and caches on uninstall
Type: filesandordirs; Name: "{userappdata}\com.ralysnd\Ralysnd"
Type: dirifempty; Name: "{userappdata}\com.ralysnd"
Type: filesandordirs; Name: "{userappdata}\Ralysnd"
Type: filesandordirs; Name: "{localappdata}\Ralysnd"
Type: filesandordirs; Name: "{commonappdata}\Ralysnd"

[UninstallRun]
; Remove saved Windows Credential Manager entries created by flutter_secure_storage
Filename: "powershell.exe"; Parameters: "-NoProfile -NonInteractive -WindowStyle Hidden -Command ""cmdkey /list | Select-String -Pattern 'Target:' | ForEach-Object {{ ($_.Line -split 'Target:\s*',2)[1].Trim() } | Where-Object {{ $_ -match 'ralysnd|mili_vpn' } | ForEach-Object {{ cmdkey /delete:$_ | Out-Null }"""; Flags: runhidden waituntilterminated; RunOnceId: "RalysndCleanCreds"
