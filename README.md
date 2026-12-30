# Kumanda Eşleme (Torima projektör için)

Nebula Cosmos 4K SE kumandasının tuşlarına istediğin görevi atar. Yönetici: Ali Kıyak

## APK'yı derleme (GitHub)
1. GitHub'da yeni bir repo aç, bu klasördeki her şeyi yükle.
2. `.github` klasörü yüklenmezse: **Add file › Create new file**, ad kısmına
   `.github/workflows/build.yml` yaz, `workflow-build.yml` dosyasının içeriğini yapıştır, kaydet.
3. **Actions** sekmesinde "APK Derle" bitince **KumandaEsleme-APK** dosyasını indir.

## Kurulum ve kullanım
1. APK'yı USB bellekle Torima'ya kur (dosya yöneticisinden aç).
2. Uygulamayı aç › "Erişilebilirlik ayarlarını aç" › **Kumanda Eşleme**'yi AÇ.
3. "Yeni tuş ata" › Nebula kumandasında tuşa bas › Kısa/Uzun seç › görevi seç.
4. Servis açık kaldıkça projektör her açıldığında kendiliğinden çalışır.

Erişilebilirlik menüsü gizliyse (PC'den ADB ile):
adb shell settings put secure enabled_accessibility_services com.alikiyak.kumanda/.KeyMapService
adb shell settings put secure accessibility_enabled 1

## Erişilebilirlik kendi kendine kapanıyorsa
Bilgisayardan ADB ile bir kez şu izni ver; uygulama servisi kapanınca 5 sn içinde geri açar,
projektör her açıldığında da kendisi açar:

adb shell pm grant com.alikiyak.kumanda android.permission.WRITE_SECURE_SETTINGS
