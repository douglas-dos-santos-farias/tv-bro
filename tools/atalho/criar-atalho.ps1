<#
.SYNOPSIS
Cria um atalho de um site no Fire TV: um mini app que abre o TV Bro direto no endereço.
.EXAMPLE
.\tools\atalho\criar-atalho.ps1 -Site globoplay.globo.com -Ip 192.168.15.18
.EXAMPLE
.\tools\atalho\criar-atalho.ps1 -Site https://pluto.tv -Ip 192.168.15.18 -Imagem .\pluto.png -Nome "Pluto TV"
#>
param(
    [Parameter(Mandatory)][string]$Site,
    # sem IP, só gera o APK
    [string]$Ip,
    [string]$Imagem,
    [string]$Nome,
    # o TV Bro que abre o site (o do fork)
    [string]$Navegador = 'com.phlox.tvwebbrowser.foss.dev'
)
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12

function Invoke-Tool([string]$Exe) {
    & $Exe @args
    if ($LASTEXITCODE -ne 0) { throw "Falhou: $Exe $args" }
}
function Write-Utf8([string]$Path, [string]$Text) {
    [IO.File]::WriteAllText($Path, $Text, (New-Object Text.UTF8Encoding $false))
}

# endereço, nome e identificação do app
if ($Site -notmatch '^https?://') { $Site = "https://$Site" }
$uri = [Uri]$Site
if (-not $uri.Host) { throw "Endereço inválido: $Site" }
$dominio = $uri.Host -replace '^www\.', ''
if (-not $Nome) {
    $Nome = $dominio.Split('.')[0]
    $Nome = $Nome.Substring(0, 1).ToUpper() + $Nome.Substring(1)
}
$slug = (($dominio + $uri.PathAndQuery).ToLower() -replace '[^a-z0-9]+', '_').Trim('_')
$pacote = "app.tvbro.atalho.s_$slug"

# ferramentas já instaladas
$sdk = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } else { 'C:\Android\Sdk' }
if (-not $env:JAVA_HOME) {
    $jdk = Get-ChildItem 'C:\Program Files\Eclipse Adoptium\jdk-*' -ErrorAction SilentlyContinue | Select-Object -Last 1
    if (-not $jdk) { throw 'JDK não encontrado: defina JAVA_HOME.' }
    $env:JAVA_HOME = $jdk.FullName
}
$buildTools = (Get-ChildItem "$sdk\build-tools" | Sort-Object Name | Select-Object -Last 1).FullName
$androidJar = Join-Path (Get-ChildItem "$sdk\platforms" | Sort-Object Name | Select-Object -Last 1).FullName 'android.jar'
$keystore = "$env:USERPROFILE\.android\debug.keystore"
if (-not (Test-Path $keystore)) { throw "Chave de assinatura não encontrada ($keystore): compile o TV Bro uma vez." }

$pasta = Join-Path ([IO.Path]::GetTempPath()) "atalho-$slug"
if (Test-Path $pasta) { Remove-Item -Recurse -Force $pasta }
New-Item -ItemType Directory -Force "$pasta\res\drawable-nodpi", "$pasta\classes" | Out-Null

# ícone: a imagem informada, senão o do site, senão a primeira letra
function Read-Imagem([string]$Path) {
    $bytes = [IO.File]::ReadAllBytes($Path)
    $stream = New-Object IO.MemoryStream(, $bytes)
    if ($bytes.Length -gt 4 -and $bytes[0] -eq 0 -and $bytes[1] -eq 0 -and $bytes[2] -eq 1) {
        return (New-Object Drawing.Icon($stream, 256, 256)).ToBitmap()
    }
    return [Drawing.Image]::FromStream($stream)
}
function Get-SiteIcon {
    $base = "$($uri.Scheme)://$($uri.Authority)"
    $candidatos = @("$base/apple-touch-icon.png")
    try {
        $html = (Invoke-WebRequest -UseBasicParsing -TimeoutSec 10 $Site).Content
        foreach ($tag in [regex]::Matches($html, '(?i)<link[^>]+rel=["''][^"'']*icon[^"'']*["''][^>]*>')) {
            if ($tag.Value -match '(?i)href=["'']([^"'']+)["'']') {
                $candidatos += (New-Object Uri($uri, [Net.WebUtility]::HtmlDecode($Matches[1]))).AbsoluteUri
            }
        }
    } catch {}
    $candidatos += "$base/favicon.ico"
    $melhor = $null
    foreach ($url in ($candidatos | Select-Object -Unique)) {
        try {
            $arquivo = "$pasta\icone-baixado"
            Invoke-WebRequest -UseBasicParsing -TimeoutSec 10 $url -OutFile $arquivo
            $img = Read-Imagem $arquivo
            if (-not $melhor -or $img.Width -gt $melhor.Width) { $melhor = $img }
        } catch {}
    }
    return $melhor
}

if ($Imagem) {
    try { $origem = Read-Imagem (Resolve-Path $Imagem).Path }
    catch { throw "Não consegui ler a imagem '$Imagem'. Use PNG, JPG, GIF, BMP ou ICO (WEBP e SVG não servem)." }
} else { $origem = Get-SiteIcon }
$icone = New-Object Drawing.Bitmap 320, 320
$g = [Drawing.Graphics]::FromImage($icone)
$g.InterpolationMode = 'HighQualityBicubic'
$g.SmoothingMode = 'AntiAlias'
$g.TextRenderingHint = 'AntiAliasGridFit'
$g.Clear([Drawing.ColorTranslator]::FromHtml('#0F171E'))
if ($origem) {
    # a imagem informada ocupa o quadrado; a do site ganha margem
    $lado = if ($Imagem) { 320 } else { 240 }
    $escala = [Math]::Min($lado / $origem.Width, $lado / $origem.Height)
    $w = [int]($origem.Width * $escala); $h = [int]($origem.Height * $escala)
    $g.DrawImage($origem, [int]((320 - $w) / 2), [int]((320 - $h) / 2), $w, $h)
} else {
    $fonte = New-Object Drawing.Font('Segoe UI', 160, [Drawing.FontStyle]::Bold, [Drawing.GraphicsUnit]::Pixel)
    $centro = New-Object Drawing.StringFormat
    $centro.Alignment = 'Center'; $centro.LineAlignment = 'Center'
    $g.DrawString($Nome.Substring(0, 1).ToUpper(), $fonte, [Drawing.Brushes]::White, (New-Object Drawing.RectangleF(0, 0, 320, 320)), $centro)
}
$g.Dispose()
$icone.Save("$pasta\res\drawable-nodpi\icone.png", [Drawing.Imaging.ImageFormat]::Png)

# o mini app
$rotulo = [Security.SecurityElement]::Escape($Nome) -replace '^([@?])', '\$1'
$versao = [int]([DateTimeOffset]::UtcNow.ToUnixTimeSeconds() / 60)
Write-Utf8 "$pasta\AndroidManifest.xml" @"
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    package="$pacote" android:versionCode="$versao" android:versionName="1">
    <uses-sdk android:minSdkVersion="22" android:targetSdkVersion="28" />
    <application android:label="$rotulo" android:icon="@drawable/icone" android:banner="@drawable/icone">
        <activity android:name="app.tvbro.atalho.Abrir" android:exported="true"
            android:theme="@android:style/Theme.NoDisplay">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
                <category android:name="android.intent.category.LEANBACK_LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
"@
$destino = $uri.AbsoluteUri.Replace('\', '%5C').Replace('"', '%22')
Write-Utf8 "$pasta\Abrir.java" @"
package app.tvbro.atalho;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Toast;

public class Abrir extends Activity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse("$destino"));
        intent.setClassName("$Navegador", "com.phlox.tvwebbrowser.activity.main.MainActivity");
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        intent.putExtra("channel_reuse_tab", true);
        try {
            startActivity(intent);
        } catch (RuntimeException e) {
            Toast.makeText(this, "O TV Bro não está instalado neste aparelho", Toast.LENGTH_LONG).show();
        }
        finish();
    }
}
"@

Invoke-Tool "$buildTools\aapt2.exe" compile --dir "$pasta\res" -o "$pasta\res.zip"
Invoke-Tool "$buildTools\aapt2.exe" link -o "$pasta\base.apk" -I $androidJar --manifest "$pasta\AndroidManifest.xml" "$pasta\res.zip"
Invoke-Tool "$env:JAVA_HOME\bin\javac.exe" -encoding UTF-8 '-Xlint:-options' -source 8 -target 8 -classpath $androidJar -d "$pasta\classes" "$pasta\Abrir.java"
Invoke-Tool "$buildTools\d8.bat" --min-api 22 --lib $androidJar --output $pasta "$pasta\classes\app\tvbro\atalho\Abrir.class"
Invoke-Tool "$env:JAVA_HOME\bin\jar.exe" uf "$pasta\base.apk" -C $pasta classes.dex
Invoke-Tool "$buildTools\zipalign.exe" -f 4 "$pasta\base.apk" "$pasta\alinhado.apk"
$apk = "$pasta\$slug.apk"
Invoke-Tool "$buildTools\apksigner.bat" sign --ks $keystore --ks-pass pass:android --ks-key-alias androiddebugkey --out $apk "$pasta\alinhado.apk"

if (-not $Ip) {
    Write-Host "APK pronto: $apk"
    return
}
$alvo = if ($Ip -match ':') { $Ip } else { "${Ip}:5555" }
$adb = "$sdk\platform-tools\adb.exe"
Invoke-Tool $adb connect $alvo
Invoke-Tool $adb -s $alvo install -r $apk
Write-Host "Atalho '$Nome' instalado no Fire TV ($pacote)."
Write-Host "Para remover: adb -s $alvo uninstall $pacote"
