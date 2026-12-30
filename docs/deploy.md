# KimchiCore Deploy Guide

KimchiCore のデプロイガイド． 

> [!WARNING]
> 
> KimchiCore で使用されているデプロイガイドではありません．このデプロイガイドは最低限の環境で構築することを目的にしています．本番環境での使用は推奨していません．

<!-- TOC -->
* [KimchiCore Deploy Guide](#kimchicore-deploy-guide)
  * [前提条件](#前提条件)
    * [推奨環境](#推奨環境)
  * [準備](#準備)
    * [1. Java (JDK) のインストール](#1-java-jdk-のインストール)
    * [2. MariaDB のインストール](#2-mariadb-のインストール)
      * [Docker を使用する場合](#docker-を使用する場合)
      * [ネイティブインストール (Linux Ubuntu/Debian)](#ネイティブインストール-linux-ubuntudebian)
    * [3. KimchiCore のインストール](#3-kimchicore-のインストール)
      * [CI のビルドを使用する (推奨)](#ci-のビルドを使用する-推奨)
      * [ソースからビルドする](#ソースからビルドする)
    * [4. Folia サーバを構築する](#4-folia-サーバを構築する)
      * [サーバーディレクトリの作成](#サーバーディレクトリの作成)
      * [Folia のダウンロードと起動](#folia-のダウンロードと起動)
      * [サーバ設定の調整](#サーバ設定の調整)
      * [KimchiCore と推奨プラグインを導入する](#kimchicore-と推奨プラグインを導入する)
      * [資源ワールドの準備](#資源ワールドの準備)
      * [設定ファイルの作成](#設定ファイルの作成)
      * [権限の設定](#権限の設定)
    * [5. サーバの起動](#5-サーバの起動)
    * [6. データベース接続の確認](#6-データベース接続の確認)
    * [7. プレイヤーとして接続する](#7-プレイヤーとして接続する)
  * [ヒント](#ヒント)
    * [JVM の最適化](#jvm-の最適化)
<!-- TOC -->

## 前提条件

KimchiCore を導入した Folia サーバを構築するためには以下の環境が必要です．

- **Java 25**
  - KimchiCore では Zulu OpenJDK を使用しています．
- **MariaDB 12** 
  - KimchiCore は MariaDB 上にデータベースを構築します．
- **Folia 26.3**
  - KimchiCore は Paper API を使用しているため，Spigot では使用できません．

### 推奨環境

- **OS**: Linux
- **メモリ**: 最低8GB，推奨 16GB 以上
  - Minecraft サーバではプレイヤー人数に比例して必要なメモリ量が増えます．
  - MariaDB の動作も考え， 16GB 以上のメモリを用意しておくことを推奨します．
- **CPU**: 高クロックな CPU
  - Folia は離れた地域を別々のスレッドで処理するため，コア数にも余裕があることを推奨します．

## 準備

### 1. Java (JDK) のインストール

[Zulu JDK](https://www.azul.com/downloads/?version=java-25-lts&os=linux&package=jdk#zulu) や各種ベンダーのドキュメントを参照し， Java 25 の JDK をインストールしてください．

### 2. MariaDB のインストール

#### Docker を使用する場合

- 以下のコマンドを実行するか， Compose で起動してください．

```bash
docker run -d \
  --name kimchicore-mariadb \
  -p 3306:3306 \
  -e MYSQL_ROOT_PASSWORD=root \
  -e MYSQL_DATABASE=kimchicore_db \
  -e MYSQL_USER=kimchicore \
  -e MYSQL_PASSWORD=kimchicore \
  -v mariadb-data:/var/lib/mysql \
  mariadb:12.2.2
```

```yaml
  mariadb:
    image: mariadb:12.2.2
    container_name: kimchicore-mariadb
    ports:
      - "3306:3306"
    volumes:
      - mariadb-data:/var/lib/mysql
    environment:
      MYSQL_DATABASE: "kimchicore_db"
      MYSQL_USER: "kimchicore" # 適切なユーザーに変更する
      MYSQL_PASSWORD: "kimchicore" # 適切なパスワードに変更する
    healthcheck:
      test: ["CMD", "healthcheck.sh", "--connect", "--innodb_initialized"]
      interval: 10s
      timeout: 5s
      retries: 5
```

#### ネイティブインストール (Linux Ubuntu/Debian)

```bash
sudo apt update
sudo apt install mariadb-server

# セキュリティ設定
sudo mysql_secure_installation

# データベースとユーザーの作成
sudo mysql -u root -p
```

```sql
CREATE DATABASE kimchicore_db;
CREATE USER 'kimchicore'@'localhost' IDENTIFIED BY 'kimchicore';
GRANT ALL PRIVILEGES ON kimchicore_db.* TO 'kimchicore'@'localhost';
FLUSH PRIVILEGES;
EXIT;
```

- 初回起動時のマイグレーションなどは自動で行われます．

### 3. KimchiCore のインストール

#### CI のビルドを使用する (推奨)

- `main` ブランチへの push ごとに，CI がビルドした Jar をアーティファクトとして公開しています．
  - CI 完了後の 90 日間ダウンロードできます．ダウンロードには GitHub へのログインが必要です．

1. KimchiCore の [CI](https://github.com/sqmeru/KimchiCore/actions/workflows/ci.yml?query=is%3Asuccess) を開く
2. `main` ブランチで実行が成功している CI を開く
3. `Artifacts` にある `kimchi-core-jar-*` をダウンロードする
4. ダウンロードされた ZIP ファイルの中に Jar が入っています．

![](https://github.com/user-attachments/assets/ff7cd772-86e2-4c5e-94f0-0e3ce93d12b0)

#### ソースからビルドする

```bash
# リポジトリのクローン
git clone https://github.com/sqmeru/KimchiCore.git
cd KimchiCore

# ビルド
./gradlew shadowJar

# 成果物は build/libs/KimchiCore-x.x.x-all.jar に生成される
```

### 4. Folia サーバを構築する

#### サーバーディレクトリの作成

```bash
# サーバー用のディレクトリを作成
mkdir -p ~/minecraft-server
cd ~/minecraft-server
```

#### Folia のダウンロードと起動

[PaperMC](https://papermc.io/downloads/folia) の公式サイトから Folia をダウンロードします．

```bash
# 初回起動
java -Xms2G -Xmx2G -jar folia.jar --nogui

# EULA への同意
echo "EULA=TRUE" > eula.txt
```

#### サーバ設定の調整

```properties
# 基本設定
server-name=KimchiCore Server
motd=KimchiCore を導入した Minecraft サーバー
max-players=15
difficulty=normal
gamemode=survival
pvp=true

# パフォーマンス設定
view-distance=10
simulation-distance=8

# その他
online-mode=true
spawn-protection=16
```

#### KimchiCore と推奨プラグインを導入する

- KimchiCore を `plugins/` に配置します．

```bash
cp /path/to/KimchiCore-x.x.x-all.jar plugins/
```

- また，以下のプラグインの導入を推奨します．
  - [LuckPerms](https://luckperms.net/download)

#### 資源ワールドの準備

`/shigen` で移動する資源ワールドは [データパック](../server-setup/shigen-datapack) で追加します．Folia は稼働中のワールドの作成・削除に対応していないため，週次リセットでの削除はサーバーの起動前に行います．

1. `server-setup/shigen-datapack` を `world/datapacks/shigen` としてコピーします．

    ```bash
    mkdir -p world/datapacks
    cp -r /path/to/KimchiCore/server-setup/shigen-datapack world/datapacks/shigen
    ```

2. サーバーが停止したら自動的に起動し直すようにします．
    - KimchiCore は毎日の再起動とリセットの際に，サーバーを停止するだけです．
3. サーバーの起動前に [shigen-reset.sh](../server-setup/shigen-reset.sh) を実行するようにします．
    - リセットの予定時刻を過ぎて停止した場合にだけ資源ワールドを削除し，次の起動時に再生成させます．
    - `/data` にサーバーのデータを置く環境 ([itzg/minecraft-server](https://github.com/itzg/docker-minecraft-server) など) を前提にしています．それ以外の環境では，スクリプト内の `DATA` を書き換えてください．

itzg/minecraft-server を使う場合の設定例です．

```yaml
services:
  minecraft:
    image: itzg/minecraft-server:java25
    restart: unless-stopped
    environment:
      TYPE: "FOLIA"
      VERSION: "26.3"
      DATAPACKS: "/datapacks/shigen"
      PRE_START_SCRIPT: "/server-setup/shigen-reset.sh"
    volumes:
      - ./server-setup/shigen-datapack:/datapacks/shigen:ro
      - ./server-setup/shigen-reset.sh:/server-setup/shigen-reset.sh:ro
```

> [!NOTE]
>
> リセットのたびに，資源ワールドは新しいシードで生成されます．生活ワールドのシードは変わりません．
>
> シードの差し替えは Folia の内部ファイル (`world_gen_settings.dat` と `level_overrides.dat`) を書き換えて行います．Minecraft のバージョンを上げるときは，リセット後に地形が変わることを確認してください．差し替えに失敗した場合は警告がログに出て，生活ワールドと同じシードで再生成されます．

再起動とリセットの日時は `config.yml` の `restart` と `resourceReset` で変更できます．

#### 設定ファイルの作成

- Folia を一度起動してデフォルト設定を生成します．

```bash
java -Xms2G -Xmx2G -jar folia.jar --nogui
```

- `plugins/KimchiCore/config.yml` にデフォルト設定が生成されるので編集する．

#### 権限の設定

- 権限を LuckPerms で設定します．
  - 権限ノードの一覧は [paper-plugin.yml](../src/main/resources/paper-plugin.yml) を参照してください．

### 5. サーバの起動

- サーバを以下のコマンドで起動します．

```bash
java -Xms2G -Xmx2G -jar folia.jar --nogui
```

- 以下のログが出力されることを確認します．

```log
[KimchiCore] Connecting to database...
[KimchiCore] Database connected.
[KimchiCore] KimchiCore enabled.
```

### 6. データベース接続の確認

- 以下のコマンドを実行し， KimchiCore の DB が生成されているかを確認してください．

```bash
# MariaDB に接続して確認
mysql -u kimchicore -p kimchicore_db

# テーブルが作成されていることを確認
SHOW TABLES;
```

### 7. プレイヤーとして接続する

- Minecraft クライアントから接続し，以下のコマンドを試してください:

```
/playerlist
/playtime
/world
/shigen nether
/spawn
```

## ヒント

### JVM の最適化

```bash
java -Xms4G -Xmx4G \
  -XX:+UseG1GC \
  -XX:+ParallelRefProcEnabled \
  -XX:MaxGCPauseMillis=200 \
  -XX:+UnlockExperimentalVMOptions \
  -XX:+DisableExplicitGC \
  -XX:+AlwaysPreTouch \
  -XX:G1NewSizePercent=30 \
  -XX:G1MaxNewSizePercent=40 \
  -XX:G1HeapRegionSize=8M \
  -XX:G1ReservePercent=20 \
  -XX:G1HeapWastePercent=5 \
  -XX:G1MixedGCCountTarget=4 \
  -XX:InitiatingHeapOccupancyPercent=15 \
  -XX:G1MixedGCLiveThresholdPercent=90 \
  -XX:G1RSetUpdatingPauseTimePercent=5 \
  -XX:SurvivorRatio=32 \
  -XX:+PerfDisableSharedMem \
  -XX:MaxTenuringThreshold=1 \
  -jar folia.jar --nogui
```
