package dev.kimchi64.kimchiCore.gui.template

import dev.kimchi64.kimchiCore.gui.annotation.GuiDsl
import dev.kimchi64.kimchiCore.gui.handler.ClickAction
import dev.kimchi64.kimchiCore.gui.result.GuiResult
import dev.kimchi64.kimchiCore.gui.toGuiTitle
import net.kyori.adventure.text.Component
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.event.inventory.ClickType
import org.bukkit.inventory.ItemStack
import xyz.xenondevs.invui.Click
import xyz.xenondevs.invui.gui.Markers
import xyz.xenondevs.invui.gui.PagedGui
import xyz.xenondevs.invui.item.AbstractItem
import xyz.xenondevs.invui.item.AbstractPagedGuiBoundItem
import xyz.xenondevs.invui.item.ItemProvider
import xyz.xenondevs.invui.item.ItemWrapper
import xyz.xenondevs.invui.window.Window

/**
 * ページネーション付き GUI テンプレートビルダー
 *
 * ```kotlin
 * player.showPaginatedGui<ShopItem> {
 *     title = "アイテム一覧"
 *     itemsPerPage = 28
 *
 *     items(ShopItemRegistry.all())
 *
 *     render { item ->
 *         item.createPurchaseItemStack()
 *     }
 *
 *     onItemClick { item, action ->
 *         if (action.isLeftClick) {
 *             player.inventory.addItem(item.createPurchaseItemStack())
 *             GuiResult.Success(Unit)
 *         } else {
 *             GuiResult.Silent
 *         }
 *     }
 * }
 * ```
 */
@GuiDsl
class PaginatedGuiBuilder<T> {
    var title: String = "一覧"
    var itemsPerPage: Int = 28

    private var itemsList: List<T> = emptyList()
    private var itemRenderer: ((T) -> ItemStack)? = null
    private var onItemClickHandler: ((T, ClickAction) -> GuiResult<Unit>)? = null
    private var filterPredicate: ((T) -> Boolean) = { true }
    private var onBackHandler: ((Player) -> Unit)? = null

    /**
     * 表示するアイテムを設定
     */
    fun items(items: List<T>) {
        this.itemsList = items
    }

    /**
     * アイテムの表示方法を定義
     */
    fun render(renderer: (T) -> ItemStack) {
        itemRenderer = renderer
    }

    /**
     * アイテムクリック時のハンドラー
     */
    fun onItemClick(handler: (T, ClickAction) -> GuiResult<Unit>) {
        onItemClickHandler = handler
    }

    /**
     * フィルター条件を設定
     */
    fun filter(predicate: (T) -> Boolean) {
        filterPredicate = predicate
    }

    /**
     * 戻るボタンクリック時のハンドラー
     * 設定すると左下に戻るボタンが表示される
     */
    fun onBack(handler: (Player) -> Unit) {
        onBackHandler = handler
    }

    internal fun buildAndShow(player: Player): GuiResult<Unit> {
        val renderer = itemRenderer ?: return GuiResult.Failure.Custom("itemRenderer が設定されていません")

        val filteredItems = itemsList.filter(filterPredicate)

        val items =
            filteredItems.map { item ->
                PaginatedItem(item, renderer, onItemClickHandler)
            }

        val borderItem =
            ItemStack(Material.BLACK_STAINED_GLASS_PANE).apply {
                editMeta { meta ->
                    meta.displayName(Component.text(""))
                }
            }

        val guiBuilder =
            PagedGui
                .itemsBuilder()
                .setStructure(
                    "x x x x x x x x x",
                    "x x x x x x x x x",
                    "x x x x x x x x x",
                    "x x x x x x x x x",
                    "x x x x x x x x x",
                    "# # < # B # > # #",
                ).addIngredient('x', Markers.CONTENT_LIST_SLOT_HORIZONTAL)
                .addIngredient('#', borderItem)
                .addIngredient('<', PageButtonItem(-1, "前のページ", "最初のページです"))
                .addIngredient('>', PageButtonItem(1, "次のページ", "最後のページです"))
                .setContent(items)

        val backHandler = onBackHandler
        if (backHandler != null) {
            guiBuilder.addIngredient('B', BackButtonItem(backHandler))
        } else {
            guiBuilder.addIngredient('B', borderItem)
        }

        val gui = guiBuilder.build()

        return try {
            Window
                .builder()
                .setViewer(player)
                .setTitle(title.toGuiTitle())
                .setUpperGui(gui)
                .build()
                .open()

            GuiResult.Success(Unit)
        } catch (e: Exception) {
            GuiResult.Failure.OpenFailed(e.message ?: "Unknown error")
        }
    }

    private class PaginatedItem<T>(
        private val item: T,
        private val renderer: (T) -> ItemStack,
        private val clickHandler: ((T, ClickAction) -> GuiResult<Unit>)?,
    ) : AbstractItem() {
        override fun getItemProvider(viewer: Player): ItemProvider = ItemWrapper(renderer(item))

        override fun handleClick(
            clickType: ClickType,
            player: Player,
            click: Click,
        ) {
            val handler = clickHandler ?: return

            val action =
                ClickAction(
                    player = player,
                    clickType = clickType,
                )

            handler(item, action)
        }
    }
}

/**
 * ページネーション付き GUI を表示する拡張関数
 *
 * ```kotlin
 * player.showPaginatedGui<ShopItem> {
 *     title = "アイテム一覧"
 *
 *     items(ShopItemRegistry.all())
 *
 *     render { item ->
 *         item.createPurchaseItemStack()
 *     }
 *
 *     onItemClick { item, action ->
 *         GuiResult.Success(Unit)
 *     }
 * }
 * ```
 */
fun <T> Player.showPaginatedGui(block: PaginatedGuiBuilder<T>.() -> Unit): GuiResult<Unit> {
    val builder = PaginatedGuiBuilder<T>().apply(block)
    return builder.buildAndShow(this)
}

/**
 * ページ移動ボタン
 *
 * @param step 移動するページ数（次ページは 1，前ページは -1）
 */
private class PageButtonItem(
    private val step: Int,
    private val label: String,
    private val endLabel: String,
) : AbstractPagedGuiBoundItem() {
    private val canMove: Boolean
        get() = gui.page + step in 0..<gui.pageCount

    override fun getItemProvider(viewer: Player): ItemProvider =
        ItemWrapper(
            ItemStack(Material.ARROW).apply {
                editMeta { meta ->
                    meta.displayName(
                        Component.text(if (canMove) "$label (${gui.page + 1}/${gui.pageCount})" else endLabel),
                    )
                }
            },
        )

    override fun handleClick(
        clickType: ClickType,
        player: Player,
        click: Click,
    ) {
        if (canMove) gui.page += step
    }
}

/**
 * 戻るボタンアイテム
 */
private class BackButtonItem(
    private val onBack: (Player) -> Unit,
) : AbstractItem() {
    override fun getItemProvider(viewer: Player): ItemProvider =
        ItemWrapper(
            ItemStack(Material.BARRIER).apply {
                editMeta { meta ->
                    meta.displayName(Component.text("§c戻る"))
                    meta.lore(listOf(Component.text("§7クリックで前の画面に戻る")))
                }
            },
        )

    override fun handleClick(
        clickType: ClickType,
        player: Player,
        click: Click,
    ) {
        onBack(player)
    }
}
