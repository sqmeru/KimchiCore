# KimchiCore

[![Build](https://github.com/sqmeru/KimchiCore/actions/workflows/ci.yml/badge.svg)](https://github.com/sqmeru/KimchiCore/actions/workflows/ci.yml)
[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](LICENSE)

Minecraft サーバーに，所持金，ショップ，ワープ，資源ワールドなどをまとめて追加するプラグインです．

- [Discord](https://discord.gg/jSsce2T4Xv)

## できること

- **お金**: モブを倒すとドル (`$`) が貯まります．プレイヤー間の送金や，ショップでの買い物に使えます．
- **移動**: 拠点の登録とワープ，ほかのプレイヤーへのテレポート，座標を指定したテレポートができます．
- **資源ワールド**: 素材を集めるための専用ワールドです．毎週月曜に作り直され，地形も新しくなります．家を建てる「生活ワールド」には影響しません．
- **自動再起動**: 毎日 4:00 に，予告をしてから再起動します．

使えるコマンドは [コマンド一覧](docs/commands.md) にまとめています．

## 動作環境

| 必要なもの | バージョン | 補足 |
|---|---|---|
| [Folia](https://papermc.io/software/folia) | 26.3 | Paper をもとにした，大人数向けのサーバーソフトです．Paper や Spigot では動作を確認していません |
| Java | 25 | 下のガイドの方法なら，自分で用意する必要はありません |
| MariaDB | 12 | 所持金などを保存するデータベースです．これもガイドの方法で一緒に用意されます |

ほかに必須のプラグインはありません．LuckPerms などの権限プラグインがなくても，すべての機能を使えます．

## はじめかた

Docker を使って，サーバーとデータベースをまとめて用意する方法をおすすめしています．Docker を使ったことがなくても進められるように，順番に説明しています．

1. [サーバーの作り方](docs/deploy.md): はじめて導入するときに読んでください
2. [サーバーの運用](docs/operation.md): 設定の変更，バックアップ，更新，困ったとき
3. [コマンド一覧](docs/commands.md): プレイヤー用と管理者用のコマンド，権限

## 開発に参加する

開発環境の準備やコードの決まりは [Contributing Guide](.github/CONTRIBUTING.md) を参照してください．

## ライセンス

KimchiCore は [GNU General Public License v3.0](LICENSE) の下でライセンスされています．改変したものを配布する場合は，同じライセンスでソースコードを公開する必要があります．

<sub>
  © 2025-2026 kimchi5005.
  <br />
  KimchiCore is not affiliated with Mojang Studios or Microsoft.
</sub>
