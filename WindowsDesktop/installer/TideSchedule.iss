; TideSchedule Windows 安装器（Inno Setup 6）
; 应用本体由 jpackage 生成 app-image，本脚本只负责安装引导、升级、路径与卸载。
; 版本号必须由 ISCC /DAppVersion=... 传入，脚本不写死任何版本。

#ifndef AppVersion
  #error AppVersion is required (pass /DAppVersion=...)
#endif
#ifndef AppImageDir
  #error AppImageDir is required (pass /DAppImageDir=...)
#endif

#define AppName "TideSchedule"
#define AppExe "TideSchedule.exe"
#define AppPublisher "TideSchedule"
#define AppId "{{B2B0C3B4-6F1A-4C2E-9D77-8A5F0E1C2D3A}"
#define DefaultInstallDir "{localappdata}\TideSchedule"
#define UserDataDir "{userappdata}\TideSchedule"
; 旧版 jpackage MSI 的稳定 UpgradeCode；它只标识应用，不随版本变化。
#define LegacyMsiUpgradeCode "{{BA5D6B5B-B0C4-3543-9F25-4411926C24F0}"

[Setup]
AppId={#AppId}
AppName={#AppName}
AppVersion={#AppVersion}
AppVerName={#AppName} {#AppVersion}
AppPublisher={#AppPublisher}
VersionInfoVersion={#AppVersion}
VersionInfoCompany={#AppPublisher}
VersionInfoDescription=潮汐课表 Windows 桌面端
VersionInfoProductName={#AppName}
DefaultDirName={code:GetDefaultInstallDir}
DisableDirPage=no
UsePreviousAppDir=no
DirExistsWarning=no
DisableProgramGroupPage=yes
DefaultGroupName=潮汐
PrivilegesRequired=lowest
OutputDir=..\build\compose\binaries\main\exe
OutputBaseFilename=Windows_X64_{#AppVersion}
SetupIconFile=..\icons\app-icon.ico
UninstallDisplayIcon={app}\{#AppExe}
UninstallDisplayName={#AppName}
UninstallFilesDir={app}
WizardStyle=modern dynamic
WizardSizePercent=110
Compression=lzma2/max
SolidCompression=yes
ArchitecturesAllowed=x64compatible
ArchitecturesInstallIn64BitMode=x64compatible
CloseApplications=yes
CloseApplicationsFilter={#AppExe}
RestartApplications=no

[Languages]
Name: "chinesesimplified"; MessagesFile: "ChineseSimplified.isl"

[Tasks]
Name: "desktopicon"; Description: "创建桌面快捷方式"; GroupDescription: "附加图标:"; Flags: checkedonce

[Files]
Source: "{#AppImageDir}\*"; DestDir: "{app}"; Flags: ignoreversion recursesubdirs createallsubdirs

[Icons]
Name: "{group}\潮汐"; Filename: "{app}\{#AppExe}"
Name: "{group}\卸载潮汐"; Filename: "{app}\Uninstall.exe"
Name: "{autodesktop}\潮汐"; Filename: "{app}\{#AppExe}"; Tasks: desktopicon

[Run]
Filename: "{app}\{#AppExe}"; Description: "启动潮汐"; Flags: nowait postinstall skipifsilent

[UninstallDelete]
Type: files; Name: "{app}\Uninstall.exe"
Type: files; Name: "{app}\Uninstall.dat"
Type: files; Name: "{app}\unins000.exe"
Type: files; Name: "{app}\unins000.dat"

[Code]
const
  UninstallKey = 'Software\Microsoft\Windows\CurrentVersion\Uninstall';
  AppDisplayName = 'TideSchedule';

var
  OldInstallDir: String;
  OldUninstaller: String;
  LegacyProductCode: String;
  OldDetected: Boolean;
  DeleteUserData: Boolean;

function RegReadString(Root: Integer; const Key, ValueName: String): String;
var
  Value: String;
begin
  Result := '';
  if RegQueryStringValue(Root, Key, ValueName, Value) then
    Result := Trim(Value);
end;

procedure DetectOldInstall();
var
  Roots: array[0..3] of Integer;
  Names: TArrayOfString;
  i, j: Integer;
  Key, DisplayName, Location, UninstallString, KeyName: String;
begin
  if OldDetected then
    Exit;
  OldDetected := True;
  OldInstallDir := '';
  OldUninstaller := '';
  LegacyProductCode := '';

  Roots[0] := HKCU;
  Roots[1] := HKLM;
  if IsWin64 then
  begin
    Roots[2] := HKCU64;
    Roots[3] := HKLM64;
  end
  else
  begin
    Roots[2] := HKCU;
    Roots[3] := HKLM;
  end;

  for i := 0 to 3 do
  begin
    if not RegGetSubkeyNames(Roots[i], UninstallKey, Names) then
      Continue;
    for j := 0 to GetArrayLength(Names) - 1 do
    begin
      KeyName := Names[j];
      Key := UninstallKey + '\' + KeyName;
      DisplayName := RegReadString(Roots[i], Key, 'DisplayName');
      if CompareText(DisplayName, AppDisplayName) <> 0 then
        Continue;

      Location := RegReadString(Roots[i], Key, 'InstallLocation');
      if Location = '' then
        Location := RegReadString(Roots[i], Key, 'Inno Setup: App Path');
      UninstallString := RegReadString(Roots[i], Key, 'UninstallString');

      if (Location <> '') and (OldInstallDir = '') then
        OldInstallDir := Location;

      if (Copy(KeyName, 1, 1) = '{') and
         (Pos('msiexec', Lowercase(UninstallString)) > 0) then
        LegacyProductCode := KeyName;

      if (Location <> '') and FileExists(Location + '\unins000.exe') then
      begin
        OldInstallDir := Location;
        OldUninstaller := Location + '\unins000.exe';
      end;
    end;
  end;
end;

function GetDefaultInstallDir(Param: String): String;
begin
  DetectOldInstall();
  if OldInstallDir <> '' then
    Result := OldInstallDir
  else
    Result := ExpandConstant('{#DefaultInstallDir}');
end;

function ValidateInstallDir(const Dir: String; var ErrorMessage: String): Boolean;
var
  Path, TestFile: String;
begin
  Result := False;
  Path := Trim(Dir);
  if Path = '' then
  begin
    ErrorMessage := '安装路径不能为空。';
    Exit;
  end;
  if ExtractFileDrive(Path) = '' then
  begin
    ErrorMessage := '请输入带盘符的完整路径，例如 D:\Apps\TideSchedule。';
    Exit;
  end;
  if CompareText(Path, ExtractFileDrive(Path) + '\') = 0 then
  begin
    ErrorMessage := '不能直接安装到磁盘根目录，请选择子目录。';
    Exit;
  end;
  if not ForceDirectories(Path) then
  begin
    ErrorMessage := '无法创建安装目录，请检查父目录是否存在且可写。';
    Exit;
  end;
  TestFile := Path + '\.tide_write_test';
  if not SaveStringToFile(TestFile, 'tide', False) then
  begin
    ErrorMessage := '该目录不可写，请换一个目录或使用管理员权限。';
    Exit;
  end;
  DeleteFile(TestFile);
  Result := True;
end;

function NextButtonClick(CurPageID: Integer): Boolean;
var
  ErrorMessage: String;
begin
  Result := True;
  if CurPageID = wpSelectDir then
  begin
    if not ValidateInstallDir(WizardDirValue, ErrorMessage) then
    begin
      MsgBox(ErrorMessage, mbError, MB_OK);
      Result := False;
    end;
  end;
end;

function IsAppRunning(): Boolean;
var
  TempFile, Command, Text: String;
  Code: Integer;
  Data: AnsiString;
begin
  TempFile := ExpandConstant('{tmp}\tide_tasklist.txt');
  Command := '/C tasklist /FI "IMAGENAME eq {#AppExe}" /NH > "' + TempFile + '"';
  Exec(ExpandConstant('{cmd}'), Command, '', SW_HIDE, ewWaitUntilTerminated, Code);
  Result := False;
  if LoadStringFromFile(TempFile, Data) then
  begin
    Text := Data;
    Result := Pos(Lowercase('{#AppExe}'), Lowercase(Text)) > 0;
  end;
  DeleteFile(TempFile);
end;

function StopOldApp(): Boolean;
var
  Code, I: Integer;
begin
  Exec(
    ExpandConstant('{cmd}'),
    '/C taskkill /F /IM "{#AppExe}" /T >NUL 2>&1',
    '', SW_HIDE, ewWaitUntilTerminated, Code);
  for I := 1 to 20 do
  begin
    Sleep(250);
    if not IsAppRunning() then
    begin
      Result := True;
      Exit;
    end;
  end;
  Result := not IsAppRunning();
end;

procedure CopyIfMissing(const Source, Destination: String);
begin
  if FileExists(Source) and not FileExists(Destination) then
    CopyFile(Source, Destination, False);
end;

function NormalizeDir(const Dir: String): String;
var
  S: String;
begin
  S := Trim(Dir);
  while (Length(S) > 0) and (S[Length(S)] = '\') do
    S := Copy(S, 1, Length(S) - 1);
  Result := Lowercase(S);
end;

function WaitForOldAppRemoved(const OldDir: String): Boolean;
var
  I: Integer;
begin
  for I := 1 to 60 do
  begin
    if not FileExists(OldDir + '\TideSchedule.exe') then
    begin
      Result := True;
      Exit;
    end;
    Sleep(500);
  end;
  Result := False;
end;

procedure MigrateLegacyData(const OldDir: String);
var
  DataDir, FileName: String;
  FindRec: TFindRec;
begin
  if OldDir = '' then
    Exit;
  DataDir := ExpandConstant('{#UserDataDir}');
  ForceDirectories(DataDir);
  CopyIfMissing(OldDir + '\accounts.json', DataDir + '\accounts.json');
  CopyIfMissing(OldDir + '\session.json', DataDir + '\session.json');
  CopyIfMissing(OldDir + '\settings.json', DataDir + '\settings.json');
  CopyIfMissing(OldDir + '\timetable_cache.json', DataDir + '\timetable_cache.json');
  if FindFirst(OldDir + '\timetable_cache_*.json', FindRec) then
  begin
    repeat
      FileName := FindRec.Name;
      CopyIfMissing(OldDir + '\' + FileName, DataDir + '\' + FileName);
    until not FindNext(FindRec);
    FindClose(FindRec);
  end;
end;

procedure RemoveOldInstall(const OldDir, ProductCode, Uninstaller: String);
var
  Code: Integer;
  SameDir: Boolean;
begin
  SameDir := NormalizeDir(OldDir) = NormalizeDir(WizardDirValue);
  if ProductCode <> '' then
  begin
    // 旧版为 jpackage MSI：按稳定 UpgradeCode 找到的 ProductCode 卸载。
    Exec(
      ExpandConstant('{sys}\msiexec.exe'),
      '/x ' + ProductCode + ' /qn /norestart',
      '', SW_HIDE, ewWaitUntilTerminated, Code);
    WaitForOldAppRemoved(OldDir);
  end
  else if (Uninstaller <> '') and (not SameDir) then
  begin
    // 旧版为 Inno Setup 且安装到了不同目录：先静默卸载旧程序文件。
    Exec(
      Uninstaller,
      '/VERYSILENT /SUPPRESSMSGBOXES /NORESTART',
      '', SW_HIDE, ewWaitUntilTerminated, Code);
    // Inno 卸载器会复制自身到临时目录后立即返回，必须等旧程序文件真正消失。
    WaitForOldAppRemoved(OldDir);
  end;
  // 若新旧路径相同，Inno 直接覆盖；用户数据始终在 %APPDATA%\TideSchedule，不会被删。
  if (OldDir <> '') and (not SameDir) then
  begin
    // 只清理已知程序目录，不对 OldDir 做整目录删除，避免误删用户数据。
    DelTree(OldDir + '\app', True, True, True);
    DelTree(OldDir + '\runtime', True, True, True);
    DeleteFile(OldDir + '\TideSchedule.exe');
    DeleteFile(OldDir + '\Uninstall.exe');
    DeleteFile(OldDir + '\Uninstall.dat');
    DeleteFile(OldDir + '\unins000.exe');
    DeleteFile(OldDir + '\unins000.dat');
    RemoveDir(OldDir);
  end;
end;

function PrepareToInstall(var NeedsRestart: Boolean): String;
begin
  Result := '';
  if not StopOldApp() then
  begin
    Result := '潮汐仍在运行，且无法自动关闭。请手动退出潮汐后再继续安装。';
    Exit;
  end;
  DetectOldInstall();
  if OldInstallDir <> '' then
    MigrateLegacyData(OldInstallDir);
  RemoveOldInstall(OldInstallDir, LegacyProductCode, OldUninstaller);
end;

procedure CreateUninstallAlias();
var
  Source, Destination: String;
begin
  Source := ExpandConstant('{app}\unins000.exe');
  Destination := ExpandConstant('{app}\Uninstall.exe');
  if FileExists(Source) then
    CopyFile(Source, Destination, False);
  Source := ExpandConstant('{app}\unins000.dat');
  Destination := ExpandConstant('{app}\Uninstall.dat');
  if FileExists(Source) then
    CopyFile(Source, Destination, False);
end;

procedure CurStepChanged(CurStep: TSetupStep);
begin
  if CurStep = ssDone then
    CreateUninstallAlias();
end;

function InitializeSetup(): Boolean;
begin
  DetectOldInstall();
  Result := True;
end;

function HasCommandLineParam(const Name: String): Boolean;
var
  I: Integer;
begin
  Result := False;
  for I := 1 to ParamCount do
    if CompareText(ParamStr(I), Name) = 0 then
    begin
      Result := True;
      Exit;
    end;
end;

function InitializeUninstall(): Boolean;
var
  DataDir: String;
begin
  Result := True;
  DataDir := ExpandConstant('{#UserDataDir}');
  if UninstallSilent then
    // 静默卸载默认保留数据；只有显式传 /DELETEUSERDATA 才删除。
    DeleteUserData := HasCommandLineParam('/DELETEUSERDATA')
  else
    DeleteUserData := MsgBox(
      '是否同时删除用户数据和课表缓存？' + #13#10 + #13#10 +
      '选择“否”将保留账号、设置和课表缓存，重新安装后仍可直接使用。' + #13#10 +
      '选择“是”将永久删除：' + #13#10 + DataDir,
      mbConfirmation, MB_YESNO or MB_DEFBUTTON2) = IDYES;
end;

procedure CurUninstallStepChanged(CurUninstallStep: TUninstallStep);
begin
  if CurUninstallStep = usUninstall then
  begin
    if DeleteUserData then
      StopOldApp();
  end
  else if CurUninstallStep = usPostUninstall then
  begin
    if DeleteUserData then
      DelTree(ExpandConstant('{#UserDataDir}'), True, True, True);
  end;
end;
