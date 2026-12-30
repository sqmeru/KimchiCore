package dev.kimchi64.kimchiCore.command.annotation

/**
 * コマンド実行をプレイヤー経由に制限する場合のアノテーション．
 *
 * [dev.kimchi64.kimchiCore.command.KimchiCommand] を継承したクラスにこのアノテーションを付与するとコマンドがプレイヤー経由での実装に制限される，詳しくは [Contributing Guide](https://github.com/sqmeru/KimchiCore/blob/main/.github/CONTRIBUTING.md#プレイヤー専用のコマンドを実装する) を参照すること．
 */
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
annotation class PlayerOnlyCommand
