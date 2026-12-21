package main.java.yt_multi_lang_ui_validator.utilities;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.ThreadContext;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;

import main.java.yt_multi_lang_ui_validator.base.BasePage;
import main.java.yt_multi_lang_ui_validator.config.ConfigManager;
import main.java.yt_multi_lang_ui_validator.fileReader.FileReader;
import main.java.yt_multi_lang_ui_validator.fileReader.SheetLookup;
import main.java.yt_multi_lang_ui_validator.logger.LoggerUtility;
import main.java.yt_multi_lang_ui_validator.safeActions.SafeActions;

public class GenericUtility extends BasePage {
	
	
	 private static final  Logger log=LoggerUtility.getLogger(GenericUtility.class);
	 SafeActions safeAct = new SafeActions(driver);
		
	
	public String readHtmlLang() {
        log.info("readHtmlLang() - locating <html> and reading lang property");
        try {
            WebElement html = driver.findElement(By.xpath("//html"));
            String langProp = html.getDomProperty("lang");
            log.info("Language attribute read: {}", langProp);
            return langProp;
        } catch (Exception e) {
            log.error("Failed to read html lang attribute: {}", e.getMessage());
            ScreenshotUtilUpdated.capture("lang-attr-unreadable", "page", 0);
            return null;
        }
    }
	
	
	
	

	
	
	
	

 
	// ---- convenience methods ----
    public void clickEnter(By locator) {
        log.info("clickEnter({})", locator);
        WebElement el = safeAct.safeFindElement(locator);
        el.sendKeys(Keys.ENTER);
        log.info("Sent ENTER to {}", locator);
    }
    
    
    
    
    
    
    public void smoothScrollToElement(By locator) {
        log.info("[{}] Within smoothScrollToElement method", ThreadContext.get("testName"));

        try {
            SafeActions safeAct = new SafeActions(driver);
            WebElement element = safeAct.safeFindElement(locator);

            ((JavascriptExecutor) driver).executeScript(
                "arguments[0].scrollIntoView({ behavior: 'smooth', block: 'center' });",
                element
            );
            wait.until(ExpectedConditions.visibilityOfElementLocated(locator));
            log.info("[{}] Successfully scrolled to element: {}", ThreadContext.get("testName"), locator);

        } catch (Exception e) {
            log.error("[{}] Error while scrolling to element: {} - {}", ThreadContext.get("testName"), locator, e.getMessage());
        }
    }  
    
    
 
 

	/** Row-count override for the language-driven tests (masterdata.properties: runForAllLanguages / languageCount, with the CI suffix on a scheduled run). */
	public int languageRowsToRun(int fullRowCount) {
    	 boolean isCron = Boolean.parseBoolean(System.getenv("IS_CRON"));
		
		
		String suffix = isCron ? "CI" : "";

		boolean runForAllLanguages = ConfigManager.getBoolean("runForAllLanguages" + suffix, false);
		int languageCount = ConfigManager.getInt("languageCount" + suffix, 5);
		return languageRowsFor(isCron, runForAllLanguages, languageCount, fullRowCount);
	}

	/** The checks of {@link #languageRowsToRun} on values already read (static, so an offline test can call it without a browser). */
	public static int languageRowsFor(boolean isCron, boolean runForAll, int languageCount, int fullRowCount) {
		String key = "languageCount" + (isCron ? "CI" : "");
		requireAtLeastOne(key, languageCount);
		// row 0 of the sheets is the header: the languages are fullRowCount - 1
		requireCountFits(key, runForAll, languageCount, fullRowCount - 1);

		// the count is a number of languages and row 0 of the sheets is the header, so one more row is read
		return countToRun(isCron, runForAll, languageCount + 1, fullRowCount);
	}

	/** How many of the languages in the master list this run checks: all of them, or the first N (see {@link #languageRowsToRun}). */
	public int languageCountToRun(int languageTotal) {
		return languageRowsToRun(languageTotal + 1) - 1;
	}

	/** Row-count override for the location-driven tests (masterdata.properties: runForAllLocations / locationCount, with the CI suffix on a scheduled run). */
	public int locationCountToRun(int fullRowCount) {
		boolean isCron = Boolean.parseBoolean(System.getenv("IS_CRON"));
	
		String suffix = isCron ? "CI" : "";

		boolean runForAllLocations = ConfigManager.getBoolean("runForAllLocations" + suffix, false);
		int locationCount = ConfigManager.getInt("locationCount" + suffix, 5);
		return locationCountFor(isCron, runForAllLocations, locationCount, fullRowCount);
	}

	/** The checks of {@link #locationCountToRun} on values already read (static, so an offline test can call it without a browser). */
	public static int locationCountFor(boolean isCron, boolean runForAll, int locationCount, int fullRowCount) {
		String key = "locationCount" + (isCron ? "CI" : "");
		requireAtLeastOne(key, locationCount);
		requireCountFits(key, runForAll, locationCount, fullRowCount);

		return countToRun(isCron, runForAll, locationCount, fullRowCount);
	}

	/**
	 * The rows {start, endExclusive} of one half of the location list for a run of "count" locations.
	 * The split is at the real middle of the whole list (the same split the country test names use), not at the
	 * middle of the count. So a small count still takes locations from BOTH halves of the real list: each half
	 * gets its share of the count, taken from the start of that half.
	 */
	public static int[] locationRange(boolean firstHalf, int count, int totalLocations) {
		int middle = (totalLocations + 1) / 2;
		int firstHalfCount = (count + 1) / 2;
		if (firstHalf) {
			return new int[] { 0, Math.min(firstHalfCount, middle) };
		}
		return new int[] { middle, Math.min(middle + (count - firstHalfCount), totalLocations) };
	}

	/** True when this run checks ALL locations (runForAllLocations, with the CI suffix on a scheduled run). */
	public static boolean runForAllLocations() {
		boolean isCron = Boolean.parseBoolean(System.getenv("IS_CRON"));
		return ConfigManager.getBoolean("runForAllLocations" + (isCron ? "CI" : ""), false);
	}

	/**
	 * A page list with fewer locations than the country sheet, in a run that checks ALL locations, means the list
	 * did not load fully: the run would check fewer locations and still pass. Pure, so it is tested offline.
	 * A longer page list is not a problem here (a new location fails on its own row, by name).
	 *
	 * @return null when all is well, otherwise the error text
	 */
	public static String locationListProblem(boolean runForAll, int sheetCount, int pageCount) {
		if (runForAll && pageCount < sheetCount) {
			return "The page lists " + pageCount + " locations but the country sheet has " + sheetCount
					+ "; the list may not have loaded fully";
		}
		return null;
	}

	/** A count of 0 or less would run no items and the test would pass having checked nothing. */
	private static void requireAtLeastOne(String key, int count) {
		if (count < 1) {
			throw new IllegalArgumentException("Setting '" + key + "' must be at least 1 but is " + count);
		}
	}

	/**
	 * A count above the number of rows would quietly check fewer items than the setting says. Stops the run instead.
	 * Not checked when "run for all" is on: the count is not used then.
	 */
	private static void requireCountFits(String key, boolean runForAll, int count, int availableRows) {
		if (!runForAll && count > availableRows) {
			throw new IllegalArgumentException("Run setting '" + key + "' is " + count + " but there are only " + availableRows
					+ " rows (runForAll is off); lower it or turn runForAll on");
		}
	}

	/**
	 * Applies the "run for all" override toggle to an already-resolved count. The caller
	 * fetches and names its own isCron/runForAll/override values so it's clear at each call
	 * site exactly which masterdata.properties keys were read.
	 */
	private static int countToRun(boolean isCron, boolean runForAll, int overrideCount, int fullRowCount) {
		log.info("[{}] Execution is {} Hence referring to {} keys from UtilData",
				ThreadContext.get("testName"),
				isCron ? "scheduled type /CRON Job on CI" : "Not CRON Job",
				isCron ? "CI" : "normal");

		if (runForAll) {
			return fullRowCount;
		}

		int rowCount = Math.min(overrideCount, fullRowCount);
		log.info("[{}] Row count is == {}", ThreadContext.get("testName"), rowCount);
		return rowCount;
	}

	/**
	 * Makes expected (sheet) and actual (page) text comparable: non-breaking/other horizontal spaces become a
	 * plain space, invisible format characters (e.g. LRM/RLM bidi marks) are dropped, and the Turkish/Azeri
	 * dotted capital I (which the page renders as plain I) is folded to I. Newlines are kept.
	 */
	public static String normalizeText(String text) {
		if (text == null) {
			return "";
		}
		String cleaned = text.replaceAll("\\h", " ")
				.replaceAll("\\p{Cf}", "")
				.replace((char) 0x130, 'I');
		// The page renders uppercase Greek with the tonos accent (e.g. TYPOS shown with an accented Y); the sheet has none.
		String decomposed = java.text.Normalizer.normalize(cleaned, java.text.Normalizer.Form.NFD)
				.replaceAll("(?<=\\p{IsGreek})\\u0301", "");
		return java.text.Normalizer.normalize(decomposed, java.text.Normalizer.Form.NFC);
	}

	/**
	 * Side-menu entries such as "YouTube Music" are shown inconsistently across languages/runs, so they are
	 * stripped (case-insensitive) from both expected and actual text before comparing. Whitespace is
	 * collapsed afterwards so removing a keyword mid-string doesn't leave a double space behind.
	 */
	public static String stripKeywords(String text, String... keywords) {
		String result = normalizeText(text);
		for (String keyword : keywords) {
			result = result.replaceAll("(?i)" + java.util.regex.Pattern.quote(normalizeText(keyword)), " ");
		}
		return result.replaceAll("\\s+", " ").trim();
	}

	/** Separator between the options of one placeholder in a sheet cell, e.g. "Regstreeks || Ophef || (none)". */
	private static final String OPTION_SEPARATOR = " || ";

	/** Written in an options cell for "this entry is not shown"; it becomes an empty option. */
	private static final String NO_ENTRY = "(none)";

	/**
	 * Splits an options cell into its options, in the order written (the first one is the usual one).
	 * Every option is trimmed and "(none)" becomes the empty string.
	 */
	public static List<String> splitOptions(String cell) {
		List<String> options = new ArrayList<>();
		String rest = cell;
		int separatorAt = rest.indexOf(OPTION_SEPARATOR);
		while (separatorAt >= 0) {
			options.add(toOption(rest.substring(0, separatorAt)));
			rest = rest.substring(separatorAt + OPTION_SEPARATOR.length());
			separatorAt = rest.indexOf(OPTION_SEPARATOR);
		}
		options.add(toOption(rest));
		return options;
	}

	private static String toOption(String text) {
		String option = text.trim();
		return option.equals(NO_ENTRY) ? "" : option;
	}

	/** A group of alternative words written inline in an expected text: "{usual || other}". A brace group without "||" (like {slot}) is not one. */
	private static final java.util.regex.Pattern ALTERNATIVES = java.util.regex.Pattern.compile("\\{([^{}]*\\|\\|[^{}]*)\\}");

	/**
	 * Every version of a text whose words may vary. A word with more than one accepted wording is written inline as
	 * {usual || other}; the first option is the usual one. "Home {Ev || Əsas səhifə} Shorts" gives two texts. Several
	 * groups give every combination, the all-usual text first. Only the listed words vary: the rest of the text must
	 * still be equal.
	 *
	 * @return {text, description of the choices}; one entry holding the unchanged text when there is no group
	 * @throws IllegalArgumentException for an empty or a repeated option (a typo in the sheet must not pass silently)
	 */
	public static List<String[]> expandAlternatives(String text) {
		List<String[]> versions = new ArrayList<>();
		java.util.regex.Matcher group = ALTERNATIVES.matcher(text);
		if (!group.find()) {
			versions.add(new String[] { text, "" });
			return versions;
		}
		List<String> seen = new ArrayList<>();
		for (String raw : group.group(1).split("\\|\\|", -1)) {
			String option = raw.trim();
			if (option.isEmpty() || seen.contains(option)) {
				throw new IllegalArgumentException("Alternatives group '" + group.group() + "' has an empty or repeated option, in the text: " + text);
			}
			seen.add(option);
			String rest = text.substring(0, group.start()) + option + text.substring(group.end());
			for (String[] version : expandAlternatives(rest)) {
				versions.add(new String[] { version[0], "word=" + option + (version[1].isEmpty() ? "" : " " + version[1]) });
			}
		}
		return versions;
	}

	/**
	 * The allowed texts of a collapsed side-menu row: only the inline alternatives, no placeholders. The texts are
	 * only trimmed, the collapsed menu is compared as it is shown (no keyword stripping).
	 */
	public static List<String[]> acceptedCollapsedTexts(String base) {
		List<String[]> accepted = new ArrayList<>();
		for (String[] version : expandAlternatives(base)) {
			accepted.add(new String[] { version[0].trim(), version[1] });
		}
		return accepted;
	}

	/**
	 * Every version of the side menu that YouTube may show for one language. The base text holds a
	 * {placeholder} for each part that varies; each placeholder has a list of options. Starting with the base
	 * as the only text, every text so far is replaced by one copy per option of the next placeholder, so
	 * 3 slot options x 2 premium options give 6 texts. Each text is then cleaned like the page text.
	 *
	 * @param base    the language's text with the placeholders, e.g. "Home Shorts {slot} {premium} Kids"
	 * @param options the options per placeholder name, in the order the placeholders are filled
	 * @return for each allowed text {cleaned text, description of the options used}; the first one is the usual
	 *         version. A missing entry (an empty option) is described as "(none)".
	 */
	public static List<String[]> acceptedSideMenuTexts(String base, Map<String, List<String>> options) {
		List<String> texts = new ArrayList<>();
		List<String> descriptions = new ArrayList<>();
		// words written inline as {usual || other} come first: one text per choice, the usual choices first
		for (String[] version : expandAlternatives(base)) {
			texts.add(version[0]);
			descriptions.add(version[1]);
		}
		for (Map.Entry<String, List<String>> placeholder : options.entrySet()) {
			List<String> nextTexts = new ArrayList<>();
			List<String> nextDescriptions = new ArrayList<>();
			for (int index = 0; index < texts.size(); index++) {
				for (String option : placeholder.getValue()) {
					nextTexts.add(texts.get(index).replace("{" + placeholder.getKey() + "}", option));
					String shown = option.isEmpty() ? NO_ENTRY : option;
					String used = placeholder.getKey() + "=" + shown;
					nextDescriptions.add(descriptions.get(index).isEmpty() ? used : descriptions.get(index) + " " + used);
				}
			}
			texts = nextTexts;
			descriptions = nextDescriptions;
		}
		List<String[]> accepted = new ArrayList<>();
		for (int index = 0; index < texts.size(); index++) {
			accepted.add(new String[] { comparableSideMenuText(texts.get(index)), descriptions.get(index) });
		}
		return accepted;
	}

	/**
	 * The allowed texts of one sheet row: column 1 holds the base text, columns 2 and 3 the options of
	 * {slot} and {premium}.
	 */
	public static List<String[]> loadAcceptedSideMenuTexts(FileReader reader, int row) {
		Map<String, List<String>> options = new LinkedHashMap<>();
		options.put("slot", splitOptions(reader.getCellValue(row, 2)));
		options.put("premium", splitOptions(reader.getCellValue(row, 3)));
		return acceptedSideMenuTexts(reader.getCellValue(row, 1), options);
	}

	/**
	 * Same for a row found by language name. The base text is given (it is the row's "Expected Text"), so canary
	 * mode can change it before the allowed versions are built; the options are the row's "slot" and "premium".
	 */
	public static List<String[]> loadAcceptedSideMenuTexts(SheetLookup.SheetRow row, String base) {
		Map<String, List<String>> options = new LinkedHashMap<>();
		options.put("slot", splitOptions(row.get("slot")));
		options.put("premium", splitOptions(row.get("premium")));
		return acceptedSideMenuTexts(base, options);
	}

	/**
	 * Same for the NEW side menu (Home, Shorts, Subscriptions and a folded "More" group): its base text has only the
	 * {premium} placeholder (the Premium entry is a trial offer on some sessions) and the optional {charts} entry after Live
	 * (shown on some sessions); they use the row's "premium" and "charts" options.
	 */
	public static List<String[]> loadAcceptedNewLayoutTexts(SheetLookup.SheetRow row, String base) {
		Map<String, List<String>> options = new LinkedHashMap<>();
		options.put("premium", splitOptions(row.get("premium")));
		options.put("charts", splitOptions(row.get("charts")));
		return acceptedSideMenuTexts(base, options);
	}

	/** Index of the allowed text that equals the (already cleaned) page text, or -1 when none does. */
	public static int indexOfAcceptedText(List<String[]> accepted, String pageText) {
		for (int index = 0; index < accepted.size(); index++) {
			if (accepted.get(index)[0].equals(pageText)) {
				return index;
			}
		}
		return -1;
	}

	/**
	 * One log line for a text comparison, e.g. "Side menu | Afrikaans | match | 123 chars | slot: Live 'Regstreeks'".
	 * A mismatch is logged as MISMATCH (warning) so a pass and a failure can be told apart in the report.
	 *
	 * @param what   what was compared ("Side menu", "Collapsed side menu", "Search filter", "Country code")
	 * @param item   language or location
	 * @param chars  length of the compared page text
	 * @param extra  optional text appended after the length, may be null
	 * @return {@code match}, so the call can be used inside a condition
	 */
	public static boolean logComparison(String what, String item, boolean match, int chars, String extra) {
		String line = what + " | " + item + " | " + (match ? "match" : "MISMATCH") + " | " + chars + " chars" + (extra == null ? "" : " | " + extra);
		if (match) {
			log.info("[{}] {}", ThreadContext.get("testName"), line);
		} else {
			log.warn("[{}] {}", ThreadContext.get("testName"), line);
		}
		return match;
	}

	/**
	 * Soft assertion that also tells the loop guard when the values differ, so the item is counted as failed in the
	 * summary instead of passed.
	 */
	public static void softAssertEquals(org.testng.asserts.SoftAssert softAssert, LoopGuard guard, String item, Object actual, Object expected, String message) {
		softAssert.assertEquals(actual, expected, message);
		if (!java.util.Objects.equals(actual, expected)) {
			guard.mismatch(item); // also keeps the picture of the page as it was checked
		}
	}

	/** Side-menu text as compared: normalised, and without the entries YouTube shows inconsistently. */
	public static String comparableSideMenuText(String text) {
		// "YouTube Labs" is untranslated and shown only on some runs, like Music and TV; keep it optional until it is seen on every run
		return stripKeywords(text, "YouTube Music", "YouTube TV", "YouTube Labs");
	}


	/**
	 * English / brand words YouTube leaves untranslated in every language's UI. Matched as whole words,
	 * case-insensitive. Extend this list if a new untranslated label starts confusing Lingua.
	 */
	private static final List<String> UNTRANSLATED_ENGLISH_WORDS = List.of(
			"YouTube", "Shorts", "Music", "Premium", "Kids", "Studio", "TV");

	/**
	 * Removes the untranslated English words from text before it is handed to Lingua, so they don't dilute or
	 * skew the detection of the real UI language. Nothing is removed when the language under test is English
	 * (the English words are then the expected content). If stripping would leave nothing, the original text
	 * is returned so Lingua always has something to work with.
	 *
	 * @param text         the UI text fetched from the page
	 * @param languageName the language selected in the UI, as written in the sheet (e.g. "Deutsch", "English (US)")
	 */
	public static String removeEnglishWordsForNonEnglish(String text, String languageName) {
		if (text == null || languageName == null || languageName.trim().regionMatches(true, 0, "English", 0, 7)) {
			return text;
		}
		String result = text;
		for (String word : UNTRANSLATED_ENGLISH_WORDS) {
			result = result.replaceAll("(?iu)(?<![\\p{L}\\p{N}])" + java.util.regex.Pattern.quote(word) + "(?![\\p{L}\\p{N}])", " ");
		}
		result = result.replaceAll("\\s+", " ").trim();
		return result.isEmpty() ? text : result;
	}


	/**
	 * Repeats a very short text (e.g. a single language name) so Lingua has more to score. The expected language is
	 * already known from the sheet, so this only gives the detector enough input to confirm it; it adds no new
	 * information. Blank text is returned unchanged.
	 */
	public static String repeatTextForDetection(String text, int times) {
		if (text == null || text.isBlank() || times <= 1) {
			return text;
		}
		return String.join(" ", java.util.Collections.nCopies(times, text.trim()));
	}

	/**
	 * Language check for the Lingua tests: both the {@code <html lang>} attribute and the Lingua result must
	 * match the expected values. For flaky-detection languages the Lingua result is ignored and only the
	 * attribute is asserted, but only when the text came from the side menu ({@code sideMenuText}); the settings
	 * and filter texts are checked for every language. The collapsed and expanded side menus have their own
	 * flaky lists ({@code collapsedMenu} picks one).
	 */
	public void assertLanguageDetectedAndAttributeMatch(org.testng.asserts.SoftAssert softAssert, LoopGuard guard, String langText,
			String detectedLanguage, String expectedLanguage, String detectedAttribute, String expectedAttribute, boolean sideMenuText, boolean collapsedMenu) {
		softAssertEquals(softAssert, guard, langText, detectedAttribute, expectedAttribute, "Html lang attribute differs | language=" + langText);
		boolean attributeMatch = java.util.Objects.equals(detectedAttribute, expectedAttribute);
		if (sideMenuText && ConfigManager.getBoolean("skipFlakyLanguageDetection", true) && isFlakyDetectionLanguage(langText, collapsedMenu)) {
			log.info("[{}] Skipping language detection check for flaky language={}", ThreadContext.get("testName"), langText);
			guard.count("detection skipped");
			logLanguageCheck(langText, attributeMatch, detectedAttribute, expectedAttribute, "detection skipped (flaky), Lingua said " + detectedLanguage);
			return;
		}
		softAssertEquals(softAssert, guard, langText, detectedLanguage, expectedLanguage, "Lingua detection differs | language=" + langText);
		boolean detectionMatch = java.util.Objects.equals(detectedLanguage, expectedLanguage);
		logLanguageCheck(langText, attributeMatch && detectionMatch, detectedAttribute, expectedAttribute,
				"detection " + detectedLanguage + (detectionMatch ? " = " : " != ") + expectedLanguage);
	}

	/** One log line per language for the Lingua tests, e.g. "Language check | Deutsch | match | lang 'de-DE' = 'de-DE' | detection GERMAN = GERMAN". */
	private static void logLanguageCheck(String langText, boolean match, String detectedAttribute, String expectedAttribute, String detection) {
		String line = "Language check | " + langText + " | " + (match ? "match" : "MISMATCH") + " | lang '" + detectedAttribute
				+ "' " + (java.util.Objects.equals(detectedAttribute, expectedAttribute) ? "=" : "!=") + " '" + expectedAttribute + "' | " + detection;
		if (match) {
			log.info("[{}] {}", ThreadContext.get("testName"), line);
		} else {
			log.warn("[{}] {}", ThreadContext.get("testName"), line);
		}
	}


	/**
	 * Languages whose Lingua detection result is unreliable on the collapsed side-menu texts (short, mixed with English words);
	 * the detection assertion is skipped for these in the collapsed side-menu test only. The other languages matched in every run.
	 */
	// non-ASCII chars written as (char) codes so the source compiles regardless of platform encoding
	private static final List<String> FLAKY_DETECTION_LANGUAGES_COLLAPSED = List.of(
			"Afrikaans", // detector returns DUTCH on the icon-only menu's words (Tuis Kortvideo's Intekeninge Meer)
			"Az" + (char) 0x259 + "rbaycan", // detector returns TURKISH
			"Bahasa Indonesia", // detector returns ENGLISH
			"Dansk", // detector returns DUTCH
			"Hrvatski"); // detector returns BOSNIAN

	/** Same idea for the expanded side menu, where only Bahasa Indonesia is still misdetected (ENGLISH); the others matched. */
	private static final List<String> FLAKY_DETECTION_LANGUAGES_EXPANDED = List.of("Bahasa Indonesia");

	public static boolean isFlakyDetectionLanguage(String language, boolean collapsedMenu) {
		List<String> flaky = collapsedMenu ? FLAKY_DETECTION_LANGUAGES_COLLAPSED : FLAKY_DETECTION_LANGUAGES_EXPANDED;
		return language != null && flaky.contains(language.trim());
	}

}
