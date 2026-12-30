# KimchiCore Changelog

# Unreleased

## Breaking Changes

- RuneCore から KimchiCore に名前を変更しました．パッケージは `dev.kimchi64`，権限ノードは `kimchicore.*`，設定フォルダは `plugins/KimchiCore` です
- 動作環境を Folia 26.3 / Java 25 に変更しました
- Multiverse-Core への依存を廃止しました．資源ワールドはデータパックで追加します
- 通貨を Rune からドル (`$`) に変更しました
- ガチャ，経験値，カスタムアイテム，パッチノート，PvP ワールド，`/settings` を削除しました

## Added

- `/shigen [nether|end]` と `/spawn` を追加しました
- 座標へ移動する `/xtp <x> <y> <z>` を追加しました．料金は `teleport.costs.xtp` で変更できます
- 資源ワールドの週次リセットと，毎日の再起動を追加しました．リセットのたびに地形が変わります
- 資源ワールドのワープポイントが地形の変化で埋まったり宙に浮いたりしている場合は，近くの安全な場所に移動するようにしました

## Fixed

- PvP のデスが 2 回数えられる問題を修正しました
- 管理者用コマンドの権限ノードが確認されていなかった問題を修正しました
- `/warp add point` が使えない問題と，`/warp go` `/warp delete` の補完が出ない問題を修正しました
- ゴミ箱の確認画面を閉じたり，ゴミ箱を開いたまま切断したりすると，アイテムが消える問題を修正しました
- `/playtime` と `/playerinfo` が，プレイ時間ではなくワールド内の時刻を表示していた問題を修正しました

# v0.1.0 - Initial release
