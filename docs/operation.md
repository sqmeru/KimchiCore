# サーバーの運用

[サーバーの作り方](deploy.md) で作ったサーバーを，日々管理するための手順です．コマンドは，すべて `compose.yml` があるフォルダーで実行します．

```bash
cd ~/kimchi-server
```

## よく使う操作

| やりたいこと | コマンド |
|---|---|
| 起動する | `docker compose up -d` |
| 止める | `docker compose stop` |
| Minecraft だけ再起動する | `docker compose restart minecraft` |
| 動いているか確認する | `docker compose ps` |
| ログを見る (`Ctrl + C` で終了) | `docker compose logs -f --tail 100 minecraft` |
| サーバーコンソールを開く (`exit` で終了) | `docker compose exec minecraft rcon-cli` |

サーバーコンソールでは，先頭の `/` を付けずにコマンドを入力します．たとえば，`op Alice` で Alice を管理者にできます．

> [!NOTE]
>
> ゲーム内で `/stop` を実行しても，サーバーは自動で起動し直します．止めたままにするときは，`docker compose stop` を使ってください．

## 設定を変更する

設定ファイルは 2 つあり，**反映の方法が違います**．

| 変更したいもの | ファイル | 反映するコマンド |
|---|---|---|
| お金，料金，スポーン地点，再起動の時刻など | `data/plugins/KimchiCore/config.yml` | `docker compose restart minecraft` |
| メモリ，最大人数，説明文，難易度など | `compose.yml` | `docker compose up -d` |

`compose.yml` の変更は，`restart` では反映されません．

### config.yml のおもな項目

| 項目 | 内容 | 初期値 |
|---|---|---|
| `plugin.motd` | 参加したときにチャットに出る文章 | |
| `plugin.noKnownPlayers.firstMotd` | はじめて参加した人に出る文章 | |
| `plugin.noKnownPlayers.tutorialDollar` | はじめて参加した人に渡すお金 | `1000` |
| `teleport.requestTimeoutSeconds` | テレポートの申請が無効になるまでの秒数 | `60` |
| `teleport.defaultWarpSlots` | 1 人が登録できるワープ地点の数 | `3` |
| `teleport.costs.maxCost` | テレポートとワープの料金の上限 | `3000` |
| `teleport.costs.crossWorldBaseCost` | 別のワールドへ移動するときに加算される料金 | `150` |
| `teleport.costs.xtp` | `/xtp` の料金．`0` で無料 | `500` |
| `world.keepInventory` | 死んでもアイテムを落とさないようにするか | `true` |
| `world.resourcePvp` | 資源ワールドで PvP を許可するか．資源ネザーと資源エンドには適用されません | `false` |
| `world.resourceBorderRadius` | 資源ワールドの広さ (中心からのブロック数)．`0` で変更しない．資源ネザーと資源エンドには適用されません | `0` |
| `spawn` | `/spawn` の行き先の座標 | |
| `restart` | 毎日の再起動 ([下で説明](#毎日の再起動と資源ワールドのリセット)) | 4:00 |
| `resourceReset` | 資源ワールドのリセット ([下で説明](#毎日の再起動と資源ワールドのリセット)) | 月曜 4:00 |

## 毎日の再起動と資源ワールドのリセット

初期設定では，次のように動きます．

- **毎日 4:00** に再起動します．30 分前から，チャットで予告します．
- **毎週月曜 4:00** の再起動では，資源ワールド，資源ネザー，資源エンドを作り直します．

リセットは，次の流れで進みます．

1. 資源ワールドにいる人を，スポーン地点に移動させます．
2. サーバーを停止します．
3. Docker が自動で起動し直し，その直前に `shigen-reset.sh` が資源ワールドを消します．
4. 新しい地形の資源ワールドができます．

リセットで**消えるもの**は，資源ワールドに置いた建物やチェストなど，そのワールドにあるものすべてです．プレイヤーには「資源ワールドに大事なものを置かない」と案内してください．

リセットで**消えないもの**は，生活ワールド，持ち物，所持金，ワープ地点の登録です．資源ワールドのワープ地点が埋まったり宙に浮いたりした場合は，近くの安全な場所に着きます．

### 日時を変える

`config.yml` で変更し，Minecraft を再起動します．

```yaml
restart:
  enabled: true
  time: "04:00"

resourceReset:
  enabled: true
  day: "MONDAY"     # MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY, SATURDAY, SUNDAY
  time: "04:00"
```

- リセットは，`resourceReset` の日時を過ぎた**最初の再起動のとき**に行われます．特に理由がなければ，2 つの `time` は同じにしてください．
- リセットだけをやめたいときは，`resourceReset` の `enabled` を `false` にします．

次の予定は，起動したときのログで確認できます．

```bash
docker compose logs minecraft | grep "Next restart"
```

### 今すぐリセットしたい

1. `restart.time` と `resourceReset.time` を 10 分ほど先の同じ時刻に，`resourceReset.day` を今日の曜日に変更します．
2. `docker compose restart minecraft` で反映します．
3. リセットが終わったら，設定を元に戻し，もう一度再起動します．

## バックアップ

ワールドとデータベースの**両方**を保存します．片方だけでは，所持金とワールドの状態が食い違います．

```bash
mkdir -p backup

# ワールドが書き換わらないように，Minecraft だけを止める
docker compose stop minecraft

# ワールド，プラグイン，設定を保存する
sudo tar czf backup/data.tar.gz data compose.yml server-setup

# データベースを保存する ("change-me" は自分のパスワードに変える)
docker compose exec -T mariadb mariadb-dump -ukimchicore -p"change-me" --single-transaction kimchicore_db > backup/database.sql

docker compose start minecraft
```

- 同じ名前のファイルは上書きされます．何回分か残す場合は，`backup` フォルダーの名前を日付などに変えてください．
- サーバーが壊れたときに備えて，別のパソコンやストレージにもコピーしておいてください．

### バックアップから戻す

```bash
docker compose stop minecraft

# 今のデータは，念のため名前を変えて残しておく
sudo mv data data.old
sudo tar xzf backup/data.tar.gz

docker compose exec -T mariadb mariadb -ukimchicore -p"change-me" kimchicore_db < backup/database.sql

docker compose start minecraft
```

正しく戻ったことを確認できたら，`data.old` は削除してかまいません．

## KimchiCore を更新する

1. [バックアップ](#バックアップ) を取ります．
2. [新しい Jar をダウンロード](deploy.md#3-プラグインをダウンロードする) します．
3. Minecraft を止めます．

    ```bash
    docker compose stop minecraft
    ```

4. `data/plugins/` の古い `KimchiCore-x.x.x-all.jar` を削除し，新しいものを置きます．**2 つ同時に置かないでください．**
5. `server-setup` フォルダーも新しいものに置き換えます．Jar とスクリプトは組み合わせて動くので，必ず一緒に更新してください．

    ```bash
    git clone --depth 1 https://github.com/sqmeru/KimchiCore.git repo
    rm -rf server-setup
    cp -r repo/server-setup .
    chmod +x server-setup/shigen-reset.sh
    rm -rf repo
    ```

6. 起動します．

    ```bash
    docker compose up -d
    ```

変更点は [CHANGELOG](../CHANGELOG.md) で確認できます．新しい設定項目は，今ある `config.yml` には自動で追加されません．[最新の config.yml](../src/main/resources/config.yml) と見比べて，必要なものを書き足してください．

> [!WARNING]
>
> Minecraft のバージョン (`compose.yml` の `VERSION`) は，KimchiCore が対応するまで変更しないでください．バージョンを上げたワールドは，元に戻せません．
>
> 対応版に上げたあとは，最初のリセットで資源ワールドの地形が変わることを確認してください．地形の変更は Folia の内部ファイルを書き換えて行っているので，Minecraft の更新で動かなくなる可能性があります．

## ほかのプラグインを入れる

Jar を `data/plugins/` に置き，Minecraft を再起動します．

**Folia に対応したプラグインだけが動きます．** Paper や Spigot 用と書かれているだけのものは，読み込まれません．配布ページで Folia への対応を確認してください．Multiverse-Core は Folia に対応していないため，使えません．

## 困ったとき

まず，ログの最後のほうを確認します．

```bash
docker compose logs --tail 100 minecraft
```

### `Failed to connect to database` と出て，起動と停止を繰り返す

`compose.yml` の `MARIADB_PASSWORD` と，`config.yml` の `database.password` が違っている可能性があります．

最初の起動のあとに `MARIADB_PASSWORD` を書き換えても，データベースのパスワードは変わりません．最初に決めたパスワードを，両方のファイルに書いてください．

### `is not an executable file` と出て，起動しない

`shigen-reset.sh` に実行する権限がありません．次のコマンドで直ります．

```bash
chmod +x server-setup/shigen-reset.sh
docker compose restart minecraft
```

### `World for '...' is not loaded` と出る，または `/shigen` で移動できない

資源ワールドのデータパックが読み込まれていません．次の 2 点を確認してください．

- `server-setup/shigen-datapack/pack.mcmeta` があること
- `compose.yml` に `DATAPACKS: "/datapacks/shigen"` があること

### `A requested resource world reset was not performed` と出る

起動前のスクリプトが動いていません．`compose.yml` に `PRE_START_SCRIPT: "/server-setup/shigen-reset.sh"` があることを確認し，`docker compose up -d` を実行してください．

### サーバーが止まったまま，自動で起動しない

`compose.yml` の `minecraft` に `restart: unless-stopped` があることを確認してください．`docker compose stop` で止めた場合は自動で起動しないので，`docker compose up -d` で起動します．

### 接続できない

- `docker compose ps` で，`minecraft` が `healthy` になっているか確認します．`health: starting` なら，まだ起動の途中です．
- Minecraft のバージョンが 26.3 か確認します．
- ファイアウォールで TCP の 25565 番が開いているか確認します．

### ファイルを編集しようとすると `Permission denied` と出る

`data` の中のファイルは，コンテナ用のユーザーのものになっています．`sudo nano data/plugins/KimchiCore/config.yml` のように，`sudo` を付けて開いてください．

### 解決しないとき

ログの内容を添えて，[Discord](https://discord.gg/jSsce2T4Xv) で質問してください．パスワードや IP アドレスが写っていないか，送る前に確認してください．
