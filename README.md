# TenPowerMenu 0.3.5

Android 10 以降向けの試作版。アイコンをタップして開き、背景のタップか戻る操作で閉じます。背景を長押しするか、ホームのアイコンを長押しして「TenPowerMenu の設定」を選ぶと、各ボタンの表示を切り替えられます。

## 電源ボタンで開く

1. TenPowerMenu の設定から「アシスタントの設定」を開き、既定のデジタル アシスタントに TenPowerMenu を選びます。以前のアシスタントへの呼び出しが置き換わります。
2. 端末の設定で、電源ボタンの長押しにデジタル アシスタントを割り当てます。対応状況や設定名は機種により異なります。

Android 12 以降では VoiceInteractionSession のウィンドウ内にメニューを表示します。画面情報やスクリーンショットの提供は無効化し、音声認識や録音は行いません。重ねて表示する権限は不要です。Android 10・11 は ACTION_ASSIST で通常の画面を開きます。ランチャーや端末独自の演出は残ることがあります。

## 表示位置と外観

設定の「画面表示」で位置を調整し、「メニューを試す」で確認できます。

- 自動では SystemUI の physical_power_button_center_screen_location_y を参照して、先頭のアイコンを電源ボタンの位置に合わせます。これはメーカーの設定値で、実測値と異なることがあります。取得できない場合は端末の global_actions_top_padding を読み、切り欠きの安全領域を加算します。どちらも取得できない場合の既定値は 330px です。旧式の配置で収まらない場合は中央に寄せます。
- スライダーで縦画面上端からの割合を指定すると手動に切り替わります。表示領域の端ではメニューが収まるように補正します。左側にも変更できます。標準の右側配置では横向き90°で上端、270°で下端に逆順表示します。
- 角丸は初期値 8dp で「端末標準の角丸を使う」をオンにすると端末テーマの dialogCornerRadius を使います。
- 最小画面幅に応じてボタンの寸法を切り替えます。文字は 12dp、長いラベルは1行で横スクロールします。「画面の保存」がスクリーンショットです。
- メニューは 300ms で 32dp または 36dp 移動しながらフェードします。背景には黒を 20% 重ねます。SystemUI の壁紙による色の変化は再現していません。

## 全画面表示

メニュー表示中は両方のバーの背景と境界線を透明にし、画面全体を同じ濃さで暗くします。バーの自動コントラスト補正を無効にして、明るいアイコンを指定します。端末側の描画により見え方が変わる場合があります。

Android 11 以降では、表示直前のステータスバーとナビゲーションバーの状態を個別に引き継ぎます。呼び出し時に端末が先にバーを表示してしまう場合は、背景長押し →「画面表示」→「メニュー表示中は両方のバーを隠す」をオンにすると、通常画面からの起動時も含めて両方を隠すよう要求します。画面端のスワイプで一時表示できます。Android 10 では手動設定のみ対応します。

「アイコンのスタイル」でメニュー全体の Filled（初期値）・Outlined・Rounded を選べます。ライトは点灯中も通常のボタンと同色で、形と文字が切り替わります。緊急通報は赤のままです。

## ボタン

- 電源メニューとスクリーンショットはユーザー補助サービスを使います。必要な場合だけ端末の「ユーザー補助」で TenPowerMenu を有効にします。
- 消灯中は「ライト」、点灯中は斜線入りのアイコンと「ライトを消す」を表示します。初期設定ではボタンの表示を保ったまま閉じ、次に開いたときに点灯状態を反映します。「ライト操作後もメニューを開いたままにする」をオンにすると、点灯・消灯に合わせてラベルとアイコンがすぐに変わり、続けて操作できます。カメラ使用中などは動作しない場合があります。
- 緊急通報は Google の緊急情報サービス、Android 標準の緊急ダイヤルの順に起動を試みます。どちらも起動できない場合は通常の電話ダイヤルを開きます。番号の指定や自動発信は行いません。
- Root 権限を使う場合は設定で明示的にオンにします。su で UID 0 を確認すると、電源メニューの代わりに「電源を切る」「再起動」を個別に設定できます。許可を取り消した場合は設定もオフにしてください。
- 再起動を長押しするとセーフモードとブートローダーを選べます。いずれの電源操作も確認後に実行します。ブートローダーから通常起動に戻るには端末側での操作が必要です。セーフモードは内部 API のため機種依存です。失敗時に別の再起動方法へ切り替える処理はありません。

## Windows でのビルド

JDK 21 と PowerShell 7 を使用。以下の Google 配布 ZIP をそれぞれ .tools 直下に展開し、./build.ps1 を実行します。ビルド時にボタンの表示・順序、配置、補間曲線のテストも実行します。出力は out/TenPowerMenu.apk です。更新用のデバッグ署名鍵 .tools/debug.jks はローカルに保持してください。

- https://dl.google.com/android/repository/build-tools_r35_windows.zip
- https://dl.google.com/android/repository/platform-35_r02.zip

## 参考

[AOSP Android 10 SystemUI](https://android.googlesource.com/platform/frameworks/base/+/android-10.0.0_r1/packages/SystemUI/) の global_actions_column.xml、global_actions_grid_item.xml、GlobalActionsColumnLayout.java、GlobalActionsDialog.java を参照。Pixel 4a（Android 10、440dpi）の縦画面で、上余白 330px ＋ 切り欠き 136px ＋ 枠の上マージン 22px で純正画像と同じ上端 488px を確認しました。寸法は values-sw320dp、values-sw392dp、values-sw410dp の定義を使用しています。

メニューのアイコンには [Google Material Icons](https://github.com/google/material-design-icons) の Filled・Outlined・Rounded 各 24px 版（settings_power、power_settings_new、restart_alt、screenshot、flashlight_on、flashlight_off、emergency）を VectorDrawable に変換して使用しています。[Apache License 2.0](assets/material-icons-license.txt)
