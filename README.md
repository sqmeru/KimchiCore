# KimchiCore

[![Build](https://github.com/sqmeru/KimchiCore/actions/workflows/ci.yml/badge.svg)](https://github.com/sqmeru/KimchiCore/actions/workflows/ci.yml)
[![Apache License 2.0](https://img.shields.io/github/license/sqmeru/KimchiCore?color=%239944ee)](https://github.com/sqmeru/KimchiCore/blob/main/LICENSE)

KimchiCore におけるコアプラグイン．

貢献に関するガイドは [こちら](.github/CONTRIBUTING.md)を参照してください．

- [Contributing Guide](.github/CONTRIBUTING.md)
- [Discord](https://discord.gg/jSsce2T4Xv)

```shell
git clone git@github.com:sqmeru/KimchiCore.git
cd KimchiCore

./gradlew shadowJar
```

_[Supports Folia 26.3](https://papermc.io/software/folia) | [Requires Java 25+ and Gradle 9+](.github/CONTRIBUTING.md#開発環境)_

## セットアップ

- KimchiCore は Minecraft 26.3 の [Folia](https://github.com/PaperMC/Folia) で動作する **Paper プラグイン** です．
  - Paper API を全面的に使用しているため， [Spigot](https://www.spigotmc.org/) では使用できません．
- 必須の依存プラグインはありません．
- 資源ワールドはデータパックで追加します．Folia は稼働中のワールド作成に対応していないため，Multiverse-Core は使用しません．

詳しいセットアップ方法は [KimchiCore Deploy Guide](./docs/deploy.md) を参照してください．

## ライセンス

KimchiCore は GNU General Public License v3.0 の下でライセンスされています．

当プラグインを再利用する場合はこれらのコードを GPL でライセンスし，ソースコードを公開する必要があります．

当プラグインを使用する場合は [GNU General Public License v3.0](https://gpl.mhatta.org/gpl.ja.html) への理解を深めた後， [LICENSE](LICENSE) ファイルを参照してください．

<sub>
  © 2025 Sho Sakuma and Rune of Mer DevTeam.
  <br />
  KimchiCore is not affiliated with Mojang Studios or Microsoft.
</sub>
