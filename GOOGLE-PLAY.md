# Google Play – postup na neskôr (odložené)

Stav: **zatiaľ sa nerobí** (rozhodnutie majiteľa, 2. 12. 2026).
Cieľ: mať odkaz na Google Play, ktorý sa dá poslať, aby si človek stiahol Myšku Nelku.

> Údaje o poplatku a testovaní boli z tretích strán (blogy, 12/2026) – pred platbou overiť v pomocníkovi Play Console.

## 1. Registrácia a platba (majiteľ, ~15 min)
1. https://play.google.com/console/signup → prihlásiť sa Google účtom.
2. Typ účtu **Osobný (Personal)** (Organizácia potrebuje firmu + D-U-N-S číslo).
3. Meno, adresa, telefón, kontaktný e-mail (overí sa telefón aj e-mail).
4. Prijať Developer Distribution Agreement.
5. Zaplatiť **25 USD jednorazovo** kartou (nevratné, ani pri neúspešnom overení).
6. Overenie totožnosti (OP/pas) – zvyčajne pár dní.

## 2. Povinné testovanie
- Nové osobné účty: **uzavretý test, min. 12 testerov prihlásených nepretržite 14 dní**,
  až potom žiadosť o verejné vydanie (produkciu).
- Už počas testu existuje **odkaz na Google Play** – testerov pridať podľa Gmail adresy,
  poslať im odkaz a nainštalujú si to z Play obchodu.

## 3. Technická príprava (Claude)
- `targetSdkVersion` v `android/app/AndroidManifest.xml` je 34 → zvýšiť na verziu, ktorú Play aktuálne vyžaduje.
- Play prijíma len **AAB (Android App Bundle)**, nie APK → upraviť `android/build.sh`
  (teraz staví APK cez aapt + platformu 23).
- Podpis: `release.keystore` zo zálohy (nie je v repozitári, nikdy ho necommitovať);
  v Play zapnúť Play App Signing, keystore slúži ako upload key.
- **Zásady ochrany súkromia** – povinné pre detskú appku; môže byť stránka na GitHub Pages (`docs/`).
- Do obchodu: popis, ikona 512×512, snímky obrazovky.
- Pre recenzenta Google popísať, ako prejsť **schvaľovaním zariadenia** (`gate()` v `docs/index.html`),
  inak ho zastaví zámka a appku môžu zamietnuť.

## 4. Pozor
- Cieľová skupina **deti do 13 rokov** → program „Families": žiadne reklamy ani zber údajov, prísnejšia kontrola.

## Medzitým
- Webová verzia: https://lukasmrvan-dotcom.github.io/myska-nelka/index.html
- Priamy odkaz na APK: treba nahrať APK (alebo `release.keystore`) a zverejniť ho ako GitHub Release
  → `https://github.com/lukasmrvan-dotcom/myska-nelka/releases/latest/download/myska-nelka.apk`
