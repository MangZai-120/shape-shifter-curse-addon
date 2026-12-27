package net.jackcooper.shapeShifterCurseAddon.loot;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.loot.v2.LootTableEvents;
import net.minecraft.item.Items;
import net.minecraft.loot.entry.ItemEntry;
import net.minecraft.util.collection.DataPool;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.util.Identifier;
import net.jackcooper.shapeShifterCurseAddon.config.ConfigChangeListener;
import net.jackcooper.shapeShifterCurseAddon.config.ConfigChangeManager;
import net.jackcooper.shapeShifterCurseAddon.config.SSCAddonConfig;
import net.jackcooper.shapeShifterCurseAddon.config.SSCAddonServerConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.minecraft.item.ItemStack;

public class StoryBookLoot implements ConfigChangeListener {

	private static final Logger LOGGER = LoggerFactory.getLogger(StoryBookLoot.class);
	private static float chance = 0.038f;
	private static List<BookData> loadedBooks = new ArrayList<>();
	private static SSCAddonServerConfig.BookLanguage loadedLanguage = null;

	private StoryBookLoot() {
		// This utility class should not be instantiated
	}

	private static void loadConfig() {
		try (InputStream is = StoryBookLoot.class.getResourceAsStream("/data/ssc_addon/story_books/config.json")) {
			if (is != null) {
				JsonObject root = JsonParser.parseReader(new InputStreamReader(is, StandardCharsets.UTF_8)).getAsJsonObject();
				if (root.has("chance")) {
					chance = root.get("chance").getAsFloat();
				}
			}
		} catch (Exception e) {
			LOGGER.error("Failed to load story book config", e);
		}
	}

	private static List<BookData> parseBookFile(String fileName) {
		List<BookData> books = new ArrayList<>();
		try (InputStream is = StoryBookLoot.class.getResourceAsStream("/data/ssc_addon/story_books/" + fileName)) {
			if (is == null) {
				LOGGER.error("Failed to load {}: file not found", fileName);
				return books;
			}
			JsonObject root = JsonParser.parseReader(new InputStreamReader(is, StandardCharsets.UTF_8)).getAsJsonObject();
			JsonArray booksArray = root.getAsJsonArray("books");

			for (JsonElement element : booksArray) {
				JsonObject bookObj = element.getAsJsonObject();
				BookData bookData = new BookData();
				bookData.id = bookObj.get("id").getAsString();

				bookData.title = bookObj.get("title").getAsString();
				bookData.author = bookObj.get("author").getAsString();
				bookData.content = bookObj.get("content").getAsString();

				books.add(bookData);
			}
		} catch (Exception e) {
			LOGGER.error("Failed to parse story book file {}", fileName, e);
		}
		return books;
	}

	private static void loadBooks() {
		SSCAddonServerConfig config = SSCAddonConfig.server();
		// Reload if language changed or not loaded
		if (!loadedBooks.isEmpty() && loadedLanguage == config.bookLanguage) return;

		loadedBooks.clear();
		loadedLanguage = config.bookLanguage;

		String fileName = (config.bookLanguage == SSCAddonServerConfig.BookLanguage.ENGLISH) ? "books_en.json" : "books_cn.json";

		loadedBooks = parseBookFile(fileName);
		LOGGER.info("Loaded {} books from {}", loadedBooks.size(), fileName);
	}

	/**
	 * 强制重新加载书籍列表（用于配置更新后刷新）
	 */
	public static void reloadBooks() {
		loadedBooks.clear();
		loadedLanguage = null;
		loadConfig();
		loadBooks();
		LOGGER.info("Books reloaded. Total: {}", loadedBooks.size());
	}

	/**
	 * 获取所有书籍ID列表（用于命令自动补全）
	 */
	public static List<String> getBookIds() {
		loadBooks();
		return loadedBooks.stream()
				.map(book -> book.id)
				.toList(); // 使用 Stream.toList() 替代 collect(Collectors.toList())
	}

	/**
	 * 获取所有书籍ID列表（指定语言）
	 */
	public static List<String> getBookIds(String language) {
		String fileName = (language != null && language.equalsIgnoreCase("en_us")) ? "books_en.json" : "books_cn.json";
		List<BookData> books = parseBookFile(fileName);
		return books.stream()
				.map(book -> book.id)
				.toList(); // 同样使用 Stream.toList()
	}

	/**
	 * 获取书籍数量
	 */
	public static int getBookCount() {
		loadBooks();
		return loadedBooks.size();
	}

	/**
	 * 通过数字章节获取书籍（向后兼容）
	 */
	public static ItemStack getStoryBook(int chapter) {
		return getStoryBookById(String.valueOf(chapter), null);
	}

	/**
	 * 获取所有书籍的ItemStack列表
	 */
	public static List<ItemStack> getAllStoryBooks() {
		loadBooks();
		List<ItemStack> stacks = new ArrayList<>();
		for (BookData book : loadedBooks) {
			stacks.add(createBookStack(book));
		}
		return stacks;
	}

	/**
	 * 通过数字章节和语言获取书籍（向后兼容）
	 */
	public static ItemStack getStoryBook(int chapter, String language) {
		return getStoryBookById(String.valueOf(chapter), language);
	}

	/**
	 * 通过字符串ID获取书籍（主要方法）
	 *
	 * @param bookId   书籍ID（JSON中定义的id字段）
	 * @param language 语言（null使用配置，"en_us"或"zh_cn"指定）
	 * @return 书籍ItemStack，如果未找到返回EMPTY
	 */
	public static ItemStack getStoryBookById(String bookId, String language) {
		List<BookData> sourceBooks;

		if (language != null && !language.isEmpty()) {
			String fileName = language.equalsIgnoreCase("en_us") ? "books_en.json" : "books_cn.json";
			sourceBooks = parseBookFile(fileName);
		} else {
			loadBooks();
			sourceBooks = loadedBooks;
		}

		for (BookData book : sourceBooks) {
			if (book.id.equals(bookId)) {
				return createBookStack(book);
			}
		}

		return ItemStack.EMPTY;
	}

	/**
	 * 通过ID获取书籍数据（不生成ItemStack）
	 */
	public static BookData getBookDataById(String bookId, String language) {
		List<BookData> sourceBooks;

		if (language != null && !language.isEmpty()) {
			String fileName = language.equalsIgnoreCase("en_us") ? "books_en.json" : "books_cn.json";
			sourceBooks = parseBookFile(fileName);
		} else {
			loadBooks();
			sourceBooks = loadedBooks;
		}

		for (BookData book : sourceBooks) {
			if (book.id.equals(bookId)) {
				return book;
			}
		}

		return null;
	}

	private static ItemStack createBookStack(BookData book) {
		ItemStack stack = new ItemStack(Items.WRITTEN_BOOK);
		stack.setNbt(createBookNbt(book));
		return stack;
	}

	private static NbtCompound createBookNbt(BookData book) {
		NbtCompound nbt = new NbtCompound();
		// Truncate title to 32 chars max (Vanilla limit)
		String safeTitle = book.title;
		if (safeTitle.length() > 32) {
			safeTitle = safeTitle.substring(0, 32);
		}
		nbt.putString("title", safeTitle);
		nbt.putString("author", book.author);
		nbt.putInt("generation", 0);
		// 写入语言无关的唯一书籍标识（不受标题32字符截断影响），供成就(inventory_changed)精确匹配章节
		nbt.putString("ssc_book_id", book.id);
		nbt.put("pages", book.copyPages());
		return nbt;
	}

	public static void init() {
		ConfigChangeManager.register(new StoryBookLoot());
		LootTableEvents.MODIFY.register((resourceManager, lootManager, id, tableBuilder, source) -> {
			if (isTargetChest(id)) {
				loadConfig();
				loadBooks();
				if (loadedBooks.isEmpty()) return;
				DataPool.Builder<NbtCompound> chapters = DataPool.builder();
				for (BookData book : loadedBooks) {
					chapters.add(createBookNbt(book), 1);
				}
				tableBuilder.pool(ChestLootPools.singleItem(ItemEntry.builder(Items.WRITTEN_BOOK)
						.apply(WeightedNbtLootFunction.builder(chapters.build())), chance));
			}
		});
	}

	public static boolean isTargetChest(Identifier id) {
		String path = id.getPath();
		return path.startsWith("chests/village") ||
				path.equals("chests/abandoned_mineshaft") ||
				path.equals("chests/igloo_chest") ||
				path.equals("chests/simple_dungeon") ||
				path.equals("chests/woodland_mansion") ||
				path.startsWith("chests/underwater_ruin") ||
				path.startsWith("chests/shipwreck") ||
				path.equals("chests/buried_treasure") ||
				path.equals("chests/ruined_portal");
	}

	@Override
	public void onConfigChanged() {
		reloadBooks();
	}

	public static class BookData {
		public String id;
		public String title;
		public String author;
		public String content;

		private transient String paginatedContent;
		private transient NbtList encodedPages;

		private synchronized NbtList copyPages() {
			String text = content;
			if (encodedPages == null || !Objects.equals(paginatedContent, text)) {
				NbtList pages = new NbtList();
				for (String page : StoryBookLayout.paginate(text)) {
					JsonObject json = new JsonObject();
					json.addProperty("text", page);
					pages.add(NbtString.of(json.toString()));
				}
				encodedPages = pages;
				paginatedContent = text;
			}
			// Each loot entry and book gets its own editable list; NbtString values are immutable.
			return encodedPages.copy();
		}
	}

}
