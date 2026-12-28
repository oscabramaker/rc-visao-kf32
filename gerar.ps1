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
New-Item -ItemType Directory tools -Force | Out-Null
Get-VerifiedTool tools/apk.jar 'https://github.com/iBotPeaches/Apktool/releases/download/v2.11.1/apktool_2.11.1.jar' '56D59C524FC764263BA8D345754D8DAF55B1887818B15CD3B594F555D249E2DB'
Get-VerifiedTool tools/sign.jar 'https://github.com/patrickfav/uber-apk-signer/releases/download/v1.3.0/uber-apk-signer-1.3.0.jar' 'E1299FD6FCF4DA527DD53735B56127E8EA922A321128123B9C32D619BBA1D835'
$build="build-"+[guid]::NewGuid().ToString('N').Substring(0,8)
Get-VerifiedTool tools/ecj.jar 'https://repo.maven.apache.org/maven2/org/eclipse/jdt/ecj/3.38.0/ecj-3.38.0.jar' '97C566B120009C203A2FC8B291F4A9ADBC171CF1CCB70F06F6B4E1828C00CE8E'
Get-VerifiedTool tools/android.jar 'https://repo.maven.apache.org/maven2/com/google/android/android/4.1.1.4/android-4.1.1.4.jar' '84072541CBB711EFF89F7277100FF854929A446DBA7CEB1B195C340E0B4FD3CB'
Get-VerifiedTool tools/r8.jar 'https://storage.googleapis.com/r8-releases/raw/8.3.37/r8.jar' '900DFBC649519969FC5A4C7520D6B7355338E565FA1249874E0190B8D61B1199'
Get-VerifiedTool tools/ssd.tflite 'https://storage.googleapis.com/download.tensorflow.org/models/tflite/task_library/object_detection/android/lite-model_ssd_mobilenet_v1_1_metadata_2.tflite' 'CBDECD08B44C5DEA3821F77C5468E2936ECFBF43CDE0795A2729FDB43401E58B'
Get-VerifiedTool tools/tensorflow-lite.aar 'https://repo.maven.apache.org/maven2/org/tensorflow/tensorflow-lite/2.14.0/tensorflow-lite-2.14.0.aar' '709DB81FBFBA461B1ED27E9C1E83817C2D7CC60469074EAA36C88FB8DBEA4886'
Get-VerifiedTool tools/tensorflow-lite-api.aar 'https://repo.maven.apache.org/maven2/org/tensorflow/tensorflow-lite-api/2.14.0/tensorflow-lite-api-2.14.0.aar' '1D1FFFFE9D15969882C856249A3018CCD2199319E195A63B7B58699FC8CB836F'
Add-Type -AssemblyName System.IO.Compression.FileSystem
foreach($n in 'tensorflow-lite','tensorflow-lite-api'){
    [IO.Compression.ZipFile]::ExtractToDirectory("$PSScriptRoot/tools/$n.aar","$PSScriptRoot/$build/$n")
}
$tf="$build/tensorflow-lite/classes.jar"
$apiJar="$build/tensorflow-lite-api/classes.jar"
$files=(Get-ChildItem src/*.java -Exclude '*Test.java').FullName
Invoke-Jar tools/ecj.jar -8 -encoding UTF-8 -cp "tools/android.jar;$tf;$apiJar" -d "$build/classes" $files
Invoke-Jar tools/ecj.jar -8 -encoding UTF-8 -d "$build/tests" src/Road.java src/Scan.java src/FrameTest.java src/RoadTest.java
foreach($test in 'rc.FrameTest','rc.RoadTest'){
    & java -cp "$build/tests" $test
    if($LASTEXITCODE){throw "Teste falhou: $test"}
}
& java -cp tools/r8.jar com.android.tools.r8.D8 --min-api 21 --lib tools/android.jar (Get-ChildItem "$build/classes/rc/*.class").FullName $tf $apiJar --output "$build/classes"
if($LASTEXITCODE){throw 'Erro D8'}

Invoke-Jar tools/apk.jar d -s $Apk -o "$build/app"
$p="$build/app/AndroidManifest.xml"
(Get-Content $p -Raw -Encoding UTF8).Replace('com.guanxu.technology.video_car','com.guanxu.technology.video_car.advanced').Replace('@string/app_name','RC Vis&#227;o') | Set-Content $p -Encoding UTF8
$p="$build/app/res/layout/activity_control.xml"
(Get-Content $p -Raw -Encoding UTF8).TrimEnd().Replace('android:id="@id/ijk_video_view"','android:layout_gravity="center" android:id="@id/ijk_video_view"') -replace '</FrameLayout>$','    <rc.Lens android:layout_width="88dp" android:layout_height="38dp" android:layout_gravity="bottom|center_horizontal" android:layout_marginBottom="8dp" /></FrameLayout>' | Set-Content $p -Encoding UTF8
& ./src/prepare.ps1 "$build/app"
Copy-Item tools/ssd.tflite "$build/app/assets/rc_ssd.tflite"
foreach($arch in 'arm64-v8a','armeabi-v7a'){
    Copy-Item "$build/tensorflow-lite/jni/$arch/libtensorflowlite_jni.so" "$build/app/lib/$arch/"
}
Invoke-Jar tools/apk.jar b "$build/app" -o "$build/RC-Visao.apk"
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip=[IO.Compression.ZipFile]::Open((Resolve-Path "$build/RC-Visao.apk").Path,'Update')
try {[IO.Compression.ZipFileExtensions]::CreateEntryFromFile($zip,"$PSScriptRoot/$build/classes/classes.dex",'classes4.dex') | Out-Null}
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
