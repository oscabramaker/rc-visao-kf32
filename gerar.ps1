param([Parameter(Mandatory=$true)][string]$Apk)
$ErrorActionPreference='Stop'
$Apk=(Resolve-Path -LiteralPath $Apk).Path
Set-Location $PSScriptRoot
function Check-FileHash($file,$sha) {
    if ((Get-FileHash -LiteralPath $file -Algorithm SHA256).Hash -ne $sha) {
        throw "Arquivo diferente do esperado: $file. Confira a versao no README."
    }
}
function Get-VerifiedTool($file,$url,$sha) {
    if (!(Test-Path $file)) { Invoke-WebRequest -UseBasicParsing -Uri $url -OutFile $file }
    Check-FileHash $file $sha
}
function Invoke-Jar {
    & java -jar @args
    if ($LASTEXITCODE -ne 0) {throw "Falha no Java: $($args[0])"}
}
Get-Command java,keytool -ErrorAction Stop | Out-Null
Check-FileHash $Apk '1590B14E1CFEFE99BDA9FB902A13A8C1C0BDE7D53D9BBAB9033E3F477D965106'
Check-FileHash classes4.dex '918A8C8BA713711D57F16163B7936D536EF09C12FD045F0C011B80C2F1679341'
New-Item -ItemType Directory tools -Force | Out-Null
Get-VerifiedTool tools/apk.jar 'https://github.com/iBotPeaches/Apktool/releases/download/v2.11.1/apktool_2.11.1.jar' '56D59C524FC764263BA8D345754D8DAF55B1887818B15CD3B594F555D249E2DB'
Get-VerifiedTool tools/sign.jar 'https://github.com/patrickfav/uber-apk-signer/releases/download/v1.3.0/uber-apk-signer-1.3.0.jar' 'E1299FD6FCF4DA527DD53735B56127E8EA922A321128123B9C32D619BBA1D835'
$build="build-"+[guid]::NewGuid().ToString('N').Substring(0,8)
Invoke-Jar tools/apk.jar d -s $Apk -o "$build/app"
$p="$build/app/AndroidManifest.xml"
(Get-Content $p -Raw -Encoding UTF8).Replace('com.guanxu.technology.video_car','com.guanxu.technology.video_car.advanced').Replace('@string/app_name','RC Vis&#227;o') | Set-Content $p -Encoding UTF8
$p="$build/app/res/layout/activity_control.xml"
(Get-Content $p -Raw -Encoding UTF8).TrimEnd().Replace('android:id="@id/ijk_video_view"','android:layout_gravity="center" android:id="@id/ijk_video_view"') -replace '</FrameLayout>$','    <rc.Lens android:layout_width="88dp" android:layout_height="38dp" android:layout_gravity="bottom|center_horizontal" android:layout_marginBottom="8dp" /></FrameLayout>' | Set-Content $p -Encoding UTF8
Invoke-Jar tools/apk.jar b "$build/app" -o "$build/RC-Visao.apk"
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip=[IO.Compression.ZipFile]::Open((Resolve-Path "$build/RC-Visao.apk").Path,'Update')
try {[IO.Compression.ZipFileExtensions]::CreateEntryFromFile($zip,"$PSScriptRoot/classes4.dex",'classes4.dex') | Out-Null}
finally {$zip.Dispose()}
if (!(Test-Path local.p12)) {
    $pw=[guid]::NewGuid().ToString('N')
    $pw | ConvertTo-SecureString -AsPlainText -Force | ConvertFrom-SecureString | Set-Content local.key
    & keytool -genkeypair -alias rc -keystore local.p12 -storetype PKCS12 -storepass $pw -keyalg RSA -validity 10000 -dname "CN=RC Visao"
    if ($LASTEXITCODE -ne 0) {throw 'Erro ao criar chave'}
}
$pw=[System.Net.NetworkCredential]::new('',((Get-Content local.key -Raw).Trim() | ConvertTo-SecureString)).Password
Invoke-Jar tools/sign.jar -a "$build/RC-Visao.apk" --ks local.p12 --ksAlias rc --ksPass $pw --ksKeyPass $pw --out "$build/signed"
Copy-Item "$build/signed/RC-Visao-aligned-signed.apk" "$build/RC-Visao-KF32.apk"
Write-Host "Pronto: $PSScriptRoot/$build/RC-Visao-KF32.apk"

