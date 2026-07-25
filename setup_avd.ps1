$sdkmanager = "$env:LOCALAPPDATA\Android\Sdk\cmdline-tools\latest\bin\sdkmanager.bat"
$avdmanager = "$env:LOCALAPPDATA\Android\Sdk\cmdline-tools\latest\bin\avdmanager.bat"

"y`n" * 100 | Out-File -FilePath "licenses.txt" -Encoding ascii
Get-Content "licenses.txt" | & $sdkmanager --licenses

& $sdkmanager "platform-tools" "platforms;android-34" "system-images;android-34;google_apis;x86_64" "build-tools;34.0.0"

"no`n" | & $avdmanager create avd -n SmartSpendAVD -k "system-images;android-34;google_apis;x86_64" --force

Remove-Item "licenses.txt"
