[日本語](README.md) | [English](README.en.md)

# NamaPick

端末内の画像をフォルダ単位で見て、選んで、他のアプリへ渡すための Android ギャラリーアプリ。
Capacitor 製の APK（アプリ本体）と、単一ファイルの Web アプリ `app.html` で構成される。

## リンク
- アプリ本体（APK）: https://raw.githubusercontent.com/nama1223/NamaPick/main/NamaPick.apk
- 紹介ページ: https://nama1223.com/Store/NamaPick/NamaPickStore.html
- Nama Studio トップ: https://nama1223.com/

## インストール

1. このリポジトリの `NamaPick.apk` を Android 端末にダウンロードする
2. 提供元不明アプリの許可を求められたら許可してインストールする
3. 初回起動時に「すべてのファイルへのアクセス」の許可を求められるので許可する

## ファイル構成

| ファイル | 役割 |
|---|---|
| `NamaPick.apk` | インストール用 APK（Capacitor、appId: com.nama1223.namapick）。中には内蔵版 `app.html`（フォールバック）と起動ローダーが入っている |
| `app.html` | アプリ本体（単一ファイル）。画面・ロジックは全部ここ |

## 自動更新の仕組み（重要）

APK は起動時に、このリポジトリの GitHub Pages で公開されている最新 `app.html` を取得しに行く。

- 取得先: `https://nama1223.github.io/NamaPick/app.html`（予備: `https://nama1223.com/NamaPick/app.html`）
- `app.html` の `<meta name="app-build" content="N">` が今のビルドより大きければ、次回起動時に新しい版へ切り替わる
- `<meta name="apk-ver" content="N">` は「必要なネイティブ側の版」。APK 内蔵ローダーの `OWN_APK` より大きい更新は適用されない（ネイティブ変更が必要な更新は APK の作り直しが前提）

### 更新手順（app.html の変更）

1. `app.html` を編集する
2. **`app-build` を必ず +1 する**（上げ忘れると端末に配信されない）
3. このリポジトリの `main` に push する → GitHub Pages に反映されれば、インストール済みの端末は次回起動時に自動で更新される

### APK を作り直す必要がある場合

- ネイティブ側（Java/Kotlin、プラグイン、権限、マニフェスト）を変えた時だけ
- その時は `apk-ver`（とローダー側 `OWN_APK`）を +1 し、新しい `NamaPick.apk` をこのリポジトリのものと差し替える
- ロゴアイコンは旧式アイコン（レガシーPNG）のみで構成する（アダプティブアイコンにするとランチャーのマスクで角が丸くなるため）

## 開発メモ

- もとの Android プロジェクトは手元（Android Studio）で管理し、このリポジトリは配布と自動更新の配信元として使う
- `app.html` の更新配信は GitHub Pages 経由。Pages のビルドに数分かかることがある
