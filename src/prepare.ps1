param([string]$app)
$ErrorActionPreference="Stop"
Copy-Item "$PSScriptRoot/home.xml" "$app/res/layout/activity_play.xml"
Copy-Item "$PSScriptRoot/rc_go.xml","$PSScriptRoot/rc_icon.xml" "$app/res/drawable"
$p="$app/AndroidManifest.xml"
(Get-Content $p -Raw -Encoding UTF8).Replace('@mipmap/app_ic_launcher','@drawable/rc_icon') | Set-Content $p -Encoding UTF8
$p="$app/res/layout/activity_control.xml"
(Get-Content $p -Raw -Encoding UTF8) -replace '<rc.Lens [^>]+/>','<rc.Lens android:layout_width="116dp" android:layout_height="44dp" android:layout_gravity="bottom|center_horizontal" android:layout_marginBottom="10dp" />' | Set-Content $p -Encoding UTF8
$p="$app/apktool.yml"
(Get-Content $p -Raw -Encoding UTF8) -replace 'versionCode: [0-9]+','versionCode: 9' -replace 'versionName: [^\r\n]+','versionName: 3.0.0-beta1' | Set-Content $p -Encoding UTF8
