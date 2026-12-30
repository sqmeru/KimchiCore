package dev.kimchi64.kimchiCore

import io.papermc.paper.plugin.loader.PluginClasspathBuilder
import io.papermc.paper.plugin.loader.PluginLoader
import io.papermc.paper.plugin.loader.library.impl.MavenLibraryResolver
import org.eclipse.aether.artifact.DefaultArtifact
import org.eclipse.aether.graph.Dependency
import org.eclipse.aether.repository.RemoteRepository

/**
 * InvUI を Paper の library loader を通してロードするためのクラス
 */
@Suppress("UnstableApiUsage")
class KimchiCoreLoader : PluginLoader {
    override fun classloader(classpathBuilder: PluginClasspathBuilder) {
        val resolver = MavenLibraryResolver()

        // InvUI のリポジトリを追加
        resolver.addRepository(
            RemoteRepository
                .Builder(
                    "xenondevs",
                    "default",
                    "https://repo.xenondevs.xyz/releases/",
                ).build(),
        )

        // InvUI の依存関係を追加
        resolver.addDependency(
            Dependency(
                DefaultArtifact("xyz.xenondevs.invui:invui:2.6.0"),
                null,
            ),
        )

        classpathBuilder.addLibrary(resolver)
    }
}
