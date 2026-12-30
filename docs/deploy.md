# サーバーの作り方

KimchiCore を入れた Minecraft サーバーを，はじめから作る手順です．Docker を使ったことがない方でも進められるように書いています．上から順に進めてください．

作業時間のほとんどは，ダウンロードの待ち時間です．

## はじめに: Docker とは

Docker は，アプリを「必要なもの一式が入った箱」ごと動かす仕組みです．この箱を**コンテナ**と呼びます．Java やデータベースを自分でインストールしなくても，設定ファイルを 1 つ書けば，必要なものがそろった状態で動きます．

このガイドでは，次の 2 つのコンテナを動かします．

| コンテナ | 役割 |
|---|---|
| `minecraft` | Minecraft サーバー本体 (Folia) です．KimchiCore はこの中で動きます |
| `mariadb` | 所持金やワープ地点を保存するデータベースです |

2 つの設定は `compose.yml` というファイルにまとめて書きます．このファイルを読んでコンテナをまとめて動かすのが，`docker compose` コマンドです．

> [!NOTE]
>
> コンテナは，作り直すと中身が消えます．そのため，ワールドやデータベースは，コンテナの外にあるフォルダーに保存する設定にしてあります．

## 用意するもの

- **Linux のサーバー** (Ubuntu など)
  - メモリは 8 GB 以上，できれば 16 GB 以上をおすすめします．
  - Folia は離れた場所にいるプレイヤーを別々の CPU コアで処理するので，コア数が多いほど有利です．
- **Docker**
  - [公式の手順](https://docs.docker.com/engine/install/) から，使っている OS を選んでインストールしてください．`docker compose` も一緒に入ります．
- **GitHub のアカウント** (プラグインのダウンロードに使います)
- **Minecraft Java Edition 26.3** (動作の確認に使います)

インストールできたら，次のコマンドを実行します．どちらもバージョンが表示されれば準備完了です．

```bash
docker --version
docker compose version
```

> [!TIP]
>
> この先で `permission denied` と表示されたら，コマンドの先頭に `sudo` を付けて実行してください．
> 例: `sudo docker compose up -d`

## 1. フォルダーを作る

サーバーのファイルをすべて入れるフォルダーを作り，その中に移動します．**以降のコマンドは，すべてこのフォルダーの中で実行します．**

```bash
mkdir -p ~/kimchi-server/data/plugins/KimchiCore
cd ~/kimchi-server
```

最終的に，次のような構成になります．

```text
kimchi-server/
├── compose.yml              … コンテナの設定 (手順 4 で作ります)
├── server-setup/            … 資源ワールド用のファイル (手順 2)
├── data/                    … Minecraft サーバーのデータ
│   ├── plugins/
│   │   ├── KimchiCore-x.x.x-all.jar  … プラグイン本体 (手順 3)
│   │   └── KimchiCore/
│   │       └── config.yml   … KimchiCore の設定 (手順 5)
│   └── world/               … ワールド (自動で作られます)
└── database/                … データベース (自動で作られます)
```

## 2. 必要なファイルをコピーする

KimchiCore のリポジトリを一時的にダウンロードし，必要なファイルだけをコピーします．

```bash
git clone --depth 1 https://github.com/sqmeru/KimchiCore.git repo
cp -r repo/server-setup .
cp repo/src/main/resources/config.yml data/plugins/KimchiCore/config.yml
chmod +x server-setup/shigen-reset.sh
rm -rf repo
```

コピーしたファイルの役割は次のとおりです．

| ファイル | 役割 |
|---|---|
| `server-setup/shigen-datapack` | 資源ワールドを追加するデータパックです |
| `server-setup/shigen-reset.sh` | 週に一度，サーバーが起動する直前に資源ワールドを作り直すスクリプトです |
| `config.yml` | KimchiCore の設定ファイルです |

## 3. プラグインをダウンロードする

1. GitHub にログインし，[ビルドの一覧](https://github.com/sqmeru/KimchiCore/actions/workflows/ci.yml?query=branch%3Amain+is%3Asuccess) を開きます．
2. 一番上にあるものを開きます．
3. ページの下にある **Artifacts** から，`kimchi-core-jar-` で始まるものをダウンロードします．
4. ZIP ファイルを展開し，中の `KimchiCore-x.x.x-all.jar` を `data/plugins/` に置きます．

ダウンロードできるのは，ビルドから 90 日間です．

## 4. compose.yml を作る

`kimchi-server` フォルダーに `compose.yml` という名前のファイルを作り，次の内容を貼り付けます．

```yaml
services:
  minecraft:
    image: itzg/minecraft-server:java25
    # 停止したら自動で起動し直す．毎日の再起動と週次リセットに必要なので，消さないこと
    restart: unless-stopped
    # 停止するとき，ワールドの保存が終わるまで待つ時間
    stop_grace_period: 2m
    ports:
      - "25565:25565"
    volumes:
      - ./data:/data
      - ./server-setup/shigen-datapack:/datapacks/shigen:ro
      - ./server-setup/shigen-reset.sh:/server-setup/shigen-reset.sh:ro
    environment:
      # Minecraft の利用規約 (https://aka.ms/MinecraftEULA) に同意する
      EULA: "TRUE"
      TYPE: "FOLIA"
      VERSION: "26.3"
      TZ: "Asia/Tokyo"

      # ↓ サーバーに合わせて変更する
      MEMORY: "4G"
      MAX_PLAYERS: "20"
      MOTD: "Kimchi Server"
      DIFFICULTY: "normal"
      OPS: "YourName"

      # ↓ 資源ワールドに必要な設定．変更しないこと
      LEVEL: "world"
      DATAPACKS: "/datapacks/shigen"
      PRE_START_SCRIPT: "/server-setup/shigen-reset.sh"
    depends_on:
      mariadb:
        condition: service_healthy

  mariadb:
    image: mariadb:12.2.2
    restart: unless-stopped
    volumes:
      - ./database:/var/lib/mysql
    environment:
      TZ: "Asia/Tokyo"
      MARIADB_RANDOM_ROOT_PASSWORD: "yes"
      MARIADB_DATABASE: "kimchicore_db"
      MARIADB_USER: "kimchicore"
      # ↓ 必ず変更する
      MARIADB_PASSWORD: "change-me"
    healthcheck:
      test: ["CMD", "healthcheck.sh", "--connect", "--innodb_initialized"]
      interval: 10s
      timeout: 5s
      retries: 5
```

次の項目を，自分のサーバーに合わせて書き換えます．

| 項目 | 書き換える内容 |
|---|---|
| `MEMORY` | Minecraft に使わせるメモリです．OS とデータベースの分として，2〜3 GB は残してください．8 GB のサーバーなら `5G` ほどが目安です |
| `MAX_PLAYERS` | 同時に入れる人数です |
| `MOTD` | サーバー一覧に表示される説明文です |
| `OPS` | 管理者 (OP) にするプレイヤー名です．複数いる場合は `"Alice,Bob"` のようにカンマで区切ります |
| `MARIADB_PASSWORD` | データベースのパスワードです．英数字だけの長い文字列にしてください |

> [!WARNING]
>
> - 行の先頭にある空白にも意味があります．ずれると動かないので，そのまま残してください．
> - `MARIADB_PASSWORD` が反映されるのは，最初に起動したときだけです．起動する前に決めてください．

## 5. KimchiCore の設定をする

`data/plugins/KimchiCore/config.yml` を開き，`database` の `password` を，`compose.yml` の `MARIADB_PASSWORD` と**同じもの**に変更します．

```yaml
database:
  host: "mariadb"
  port: 3306
  name: "kimchicore_db"
  username: "kimchicore"
  password: "change-me"   # compose.yml と同じパスワードにする
```

`host` の `mariadb` は，`compose.yml` に書いたコンテナの名前です．ほかの項目は，あとから変更できます．

## 6. 起動する

```bash
docker compose up -d
```

`-d` は，裏で動かし続けるという意味です．ターミナルを閉じても，サーバーは止まりません．

はじめて起動するときは，必要なものをダウンロードするので数分かかります．次のコマンドで様子を確認してください．

```bash
docker compose logs -f minecraft
```

次の行が出れば起動完了です．

```log
[KimchiCore] Database connected.
[KimchiCore] KimchiCore enabled.
Done (10.906s)! For help, type "help"
```

`Ctrl + C` を押すと，ログの表示だけが終わります．サーバーは動いたままです．

ここでエラーが出た場合は，[困ったとき](operation.md#困ったとき) を参照してください．

> [!NOTE]
>
> LuckPerms などの権限プラグインは，入れなくてもかまいません．プレイヤー用のコマンドは最初から全員が使え，管理者用のコマンドは `OPS` に書いた人が使えます．

## 7. 接続する

1. サーバーのファイアウォールで，**TCP の 25565 番**を開けます．VPS やクラウドの場合は，契約している会社の管理画面でも許可が必要なことがあります．
2. Minecraft 26.3 で，サーバーの IP アドレスに接続します．
3. `/menu` でメニューが開き，`/playerinfo` で所持金が `$1,000` になっていれば，KimchiCore は動いています．

データベースのポートは，外部に公開していません．開ける必要もありません．

## 8. スポーン地点を決める

`/spawn` の行き先は，**自分のワールドに合わせて必ず変更してください．** 初期設定の座標は別のワールドのものなので，そのままでは壁の中に出て窒息することがあります．変更が終わるまで，`/spawn`，`/world`，`/shigen` は使わないでください．

1. 生活ワールド (はじめて接続したときに出るワールド) で，スポーン地点にしたい場所に立ちます．
2. `F3` キーを押し，左側に表示される `XYZ` の数字を控えます．
3. 同じ場所で `/setworldspawn` を実行します．はじめて参加した人と，ベッドのない人は，ここに出るようになります．
4. `config.yml` の `spawn` に，控えた数字を書きます．

    ```yaml
    spawn:
      x: 120.5
      y: 72
      z: -34.5
    ```

5. 再起動して反映します．

    ```bash
    docker compose restart minecraft
    ```

## 9. 移動を確認する

もう一度接続し，次のコマンドを試します．

| コマンド | 確認すること |
|---|---|
| `/spawn` | 手順 8 で決めた場所に移動する |
| `/shigen` | 資源ワールドに移動する |
| `/shigen nether` | 資源ネザーに移動する |
| `/shigen end` | 資源エンドに移動する |

すべて移動できれば，導入は完了です．

## 次に読むもの

- 設定の変更，バックアップ，更新の方法は [サーバーの運用](operation.md) にまとめています．**公開する前に，バックアップの方法を確認しておいてください．**
- プレイヤーに案内するコマンドは [コマンド一覧](commands.md) にあります．
