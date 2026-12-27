package net.jackcooper.shapeShifterCurseAddon.loot;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

/**
* Vanilla 1.20.1 BookScreen uses 114 pixels and 128 / 9 lines. Loot is created
* on the server, so use measured default font advances without client classes.
*/
final class StoryBookLayout {
	private static final int WIDTH = 114;
	private static final int HEIGHT = 14;
	private static final Pattern SECTION = Pattern.compile("[Ⅰ-ⅧIVX]+\\. ?.+");

	private StoryBookLayout() {
	}

	private record Line(String text, boolean first, boolean last, boolean heading) {
	}

	static List<String> paginate(String text) {
		List<Line> lines = new ArrayList<>();
		for (String paragraph : text.split("\\R")) {
			if (paragraph.isBlank()) {
				if (!lines.isEmpty() && !lines.get(lines.size() - 1).text.isEmpty()) {
					lines.add(new Line("", true, true, false));
				}
			} else {
				wrap(paragraph.stripTrailing(), lines);
			}
		}

		// Minimize unused lines across the whole book. Breaks between paragraphs
		// are preferable to leaving one line of a paragraph alone on either page.
		int count = lines.size();
		int[] costs = new int[count + 1];
		int[] breaks = new int[count];
		for (int start = count - 1; start >= 0; start--) {
			costs[start] = Integer.MAX_VALUE;
			for (int end = start + 1; end <= Math.min(start + HEIGHT, count); end++) {
				Line last = lines.get(end - 1);
				if (last.text.isEmpty()) {
					continue;
				}
				int next = end;
				if (next < count && lines.get(next).text.isEmpty()) {
					next++;
				}
				int unused = HEIGHT - (end - start);
				int cost = costs[next] + 90 + unused * unused;
				if (!last.last) {
					cost += last.first || lines.get(next).last ? 300 : 16;
				} else if (next < count && last.heading) {
					cost += 300;
				}
				if (cost < costs[start]) {
					costs[start] = cost;
					breaks[start] = next;
				}
			}
		}

		List<String> pages = new ArrayList<>();
		for (int start = 0; start < count; start = breaks[start]) {
			int end = breaks[start];
			if (lines.get(end - 1).text.isEmpty()) {
				end--;
			}
			StringBuilder page = new StringBuilder();
			for (int i = start; i < end; i++) {
				if (i != start) {
					page.append('\n');
				}
				page.append(lines.get(i).text);
			}
			pages.add(page.toString());
		}
		return pages;
	}

	private static void wrap(String text, List<Line> result) {
		// Look ahead to avoid stranded punctuation, broken words and very short
		// final lines. Only presentation whitespace changes in the written book.
		int length = text.length();
		// Short verses read better as two balanced phrases than as one full
		// line followed by a clipped-looking fragment.
		boolean verse = length <= 24 && text.indexOf('，') >= 0;
		int[] costs = new int[length + 1];
		int[] breaks = new int[length];
		Arrays.fill(costs, 0, length, Integer.MAX_VALUE);
		for (int start = length; start > 0;) {
			start -= Character.charCount(text.codePointBefore(start));
			int width = 0;
			for (int end = start; end < length;) {
				int c = text.codePointAt(end);
				end += Character.charCount(c);
				width += advance(c);
				if (width > WIDTH) {
					break;
				}
				if (Character.isWhitespace(c)) {
					continue;
				}
				int next = end;
				while (next < length && text.charAt(next) == ' ') {
					next++;
				}
				int gap = next == length && !verse ? Math.max(0, 47 - width) : WIDTH - width;
				int cost = costs[next] + 2500 + gap * gap;
				if (verse && c == '，') {
					cost -= 500;
				}
				if (start != 0 && next == length && width < 36) {
					cost += 2000;
				}
				if (next < length && end == next) {
					cost += breakPenalty(c, text.codePointAt(next));
				}
				if (cost < costs[start]) {
					costs[start] = cost;
					breaks[start] = next;
				}
			}
			// A run of indentation alone can be wider than the book.
			if (breaks[start] == 0) {
				breaks[start] = start + Character.charCount(text.codePointAt(start));
				costs[start] = costs[breaks[start]];
			}
		}
		boolean heading = SECTION.matcher(text).matches();
		for (int start = 0; start < length; start = breaks[start]) {
			int next = breaks[start];
			String line = text.substring(start, next).stripTrailing();
			if (!line.isBlank()) {
				result.add(new Line(line, start == 0, next == length, heading));
			}
		}
	}

	private static int breakPenalty(int left, int right) {
		if (isWord(left) && isWord(right)) {
			return 100_000;
		}
		if (left < 128 && right < 128 && left != '-' && left != '=') {
			return 20_000;
		}
		if ("（《【「“‘(<".indexOf(left) >= 0 || "，。！？；：、）》】」”’.,!?;:%)>".indexOf(right) >= 0
				|| (left == right && (left == '—' || left == '…'))) {
			return 5000;
		}
		return 0;
	}

	private static boolean isWord(int c) {
		return c == '\'' || c == '’' || (c < 128 && Character.isLetterOrDigit(c));
	}

	// MinecraftClient.textRenderer.getWidth measured for both manuscripts.
	// Standard Latin glyphs advance 6 pixels and full-width Unihex glyphs 9.
	private static int advance(int c) {
		return switch (c) {
			case '!', '\'', ',', '.', ':', ';', 'i', '|', '·', 'Ⅰ' -> 2;
			case '`', 'l', '‘', '’' -> 3;
			case ' ', '"', '(', ')', '*', 'I', '[', ']', 't', '{', '}', 'Ⅱ', 'Ⅲ', 'Ⅳ', 'Ⅴ' -> 4;
			case '<', '>', 'f', 'k', '°', '“', '”', 'Ⅶ', 'Ⅷ' -> 5;
			case '×', 'Δ', '■' -> 6;
			case '@', '~', '–' -> 7;
			case '…', '→' -> 8;
			default -> c < 128 ? 6 : 9;
		};
	}
}
