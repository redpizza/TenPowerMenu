# TenPowerMenu

Android 10 以降向けの試作版。ホーム画面のアイコンで開き、枠外タップか戻る操作で閉じます。物理キーの割り当ては変更しません。

電源を切る・再起動はどちらも標準電源メニューを開きます。スクリーンショットは端末の撮影機能を呼び出します。これらの操作を使う場合のみ、設定のユーザー補助で TenPowerMenu を有効にしてください。緊急通報は通常の電話ダイヤルを開くだけです。

## Windows でのビルド

JDK 21 と PowerShell 7 を使用。以下の Google 配布 ZIP をそれぞれ .tools 直下に展開し、./build.ps1 を実行します。出力は out/TenPowerMenu.apk です。更新用のデバッグ署名鍵 .tools/debug.jks はローカルに保持してください。

- https://dl.google.com/android/repository/build-tools_r35_windows.zip
- https://dl.google.com/android/repository/platform-35_r02.zip

## 参考

[AOSP Android 10 SystemUI](https://android.googlesource.com/platform/frameworks/base/+/android-10.0.0_r1/packages/SystemUI/) の global_actions_column.xml、global_actions_item.xml、GlobalActionsColumnLayout.java、GlobalActionsDialog.java を参照。位置は中央寄せに簡略化し、日本語ラベル用に幅を調整しています。

メニューのアイコンには [Google Material Icons](https://github.com/google/material-design-icons) の Filled 24px 版（power_settings_new、restart_alt、screenshot、emergency）を VectorDrawable に変換して使用しています。[Apache License 2.0](assets/material-icons-license.txt)
