package main.test.java.tests;

import java.util.List;

import org.testng.Assert;
import org.testng.annotations.Test;

import main.java.yt_multi_lang_ui_validator.fileReader.DataSheets;
import main.java.yt_multi_lang_ui_validator.fileReader.SheetLookup;
import main.java.yt_multi_lang_ui_validator.utilities.GenericUtility;

/**
 * Offline checks (no browser) of the expected texts of the NEW side menu (Home, Shorts, Subscriptions and a folded "More"
 * group, seen live from 2026-12-18), kept in the column "Expected Text New Layout" of data/expectedSideMenuExpanded.xlsx.
 * The test picks that column or the usual "Expected Text" depending on the menu the page shows, so each column must accept
 * its own menu only: a wrong word, a missing or extra entry, or another language's menu must be rejected.
 * Run with {@code mvn test -Dsurefire.suiteXmlFiles=src/main/test/java/runners/offline.xml}.
 */
public class NewSideMenuLayoutTest {

	private static final String COLUMN = "Expected Text New Layout";

	private static SheetLookup sheet() {
		return DataSheets.sideMenuExpanded();
	}

	/** The allowed texts of the new menu for one language, built the way the test builds them. */
	private static List<String[]> newLayoutTexts(String language) {
		return GenericUtility.loadAcceptedNewLayoutTexts(sheet().get(language), sheet().get(language).get(COLUMN));
	}

	private static boolean newLayoutAllows(String language, String pageText) {
		return GenericUtility.indexOfAcceptedText(newLayoutTexts(language), GenericUtility.comparableSideMenuText(pageText)) >= 0;
	}

	private static boolean usualLayoutAllows(String language, String pageText) {
		List<String[]> usual = GenericUtility.loadAcceptedSideMenuTexts(sheet().get(language), sheet().get(language).get("Expected Text"));
		return GenericUtility.indexOfAcceptedText(usual, GenericUtility.comparableSideMenuText(pageText)) >= 0;
	}

	@Test
	public void everyLanguageHasANewLayoutTextThatAllowsItself() {
		Assert.assertFalse(sheet().names().isEmpty(), "no rows in the expanded sheet");
		for (String language : sheet().names()) {
			String base = sheet().get(language).get(COLUMN);
			Assert.assertFalse(base.trim().isEmpty(), language + ": the cell '" + COLUMN + "' is empty");
			for (String[] version : newLayoutTexts(language)) {
				Assert.assertFalse(version[0].contains("{") || version[0].contains("}") || version[0].contains("||"), language + ": group left in " + version[0]);
			}
			String usual = newLayoutTexts(language).get(0)[0];
			Assert.assertTrue(newLayoutAllows(language, usual), language + ": its own new-layout text is not allowed: " + usual);
		}
	}

	@Test
	public void eachMenuIsRejectedByTheOtherColumn() {
		for (String language : sheet().names()) {
			String newText = newLayoutTexts(language).get(0)[0];
			String usualText = GenericUtility.loadAcceptedSideMenuTexts(sheet().get(language), sheet().get(language).get("Expected Text")).get(0)[0];
			Assert.assertNotEquals(newText, usualText, language + ": both columns hold the same text, the layouts could not be told apart");
			Assert.assertFalse(usualLayoutAllows(language, newText), language + ": the usual column accepts the new menu");
			Assert.assertFalse(newLayoutAllows(language, usualText), language + ": the new column accepts the usual menu");
		}
	}

	@Test
	public void aWrongWordIsRejected() {
		for (String language : sheet().names()) {
			String text = newLayoutTexts(language).get(0)[0];
			Assert.assertFalse(newLayoutAllows(language, "Xx " + text.substring(text.indexOf(' ') + 1)), language + ": a changed first word was accepted");
		}
	}

	@Test
	public void anExtraEntryIsRejected() {
		for (String language : sheet().names()) {
			Assert.assertFalse(newLayoutAllows(language, newLayoutTexts(language).get(0)[0] + " Extra"), language + ": an extra entry was accepted");
		}
	}

	@Test
	public void aMissingLastEntryIsRejected() {
		for (String language : sheet().names()) {
			String text = newLayoutTexts(language).get(0)[0];
			Assert.assertFalse(newLayoutAllows(language, text.substring(0, text.lastIndexOf(' '))), language + ": a menu without its last word was accepted");
		}
	}

	/** The new menu as the page shows it with the optional Charts entry (shown on some sessions), the usual Premium entry. */
	private static String withCharts(String language) {
		SheetLookup.SheetRow row = sheet().get(language);
		String chartsWord = GenericUtility.splitOptions(row.get("charts")).get(1);
		return row.get(COLUMN).replace("{premium}", GenericUtility.splitOptions(row.get("premium")).get(0)).replace("{charts}", chartsWord);
	}

	@Test
	public void theChartsEntryIsOptional() {
		for (String language : sheet().names()) {
			Assert.assertTrue(newLayoutAllows(language, withCharts(language)), language + ": the menu with the Charts entry is not allowed");
			Assert.assertTrue(newLayoutAllows(language, newLayoutTexts(language).get(0)[0]), language + ": the menu without the Charts entry is not allowed");
			Assert.assertNotEquals(withCharts(language), newLayoutTexts(language).get(0)[0], language + ": the Charts word is empty");
		}
	}

	@Test
	public void theChartsEntryInTheWrongPlaceOrTwiceIsRejected() {
		for (String language : sheet().names()) {
			String chartsWord = GenericUtility.splitOptions(sheet().get(language).get("charts")).get(1);
			String without = newLayoutTexts(language).get(0)[0];
			Assert.assertFalse(newLayoutAllows(language, without + " " + chartsWord), language + ": Charts at the end was accepted");
			Assert.assertFalse(newLayoutAllows(language, chartsWord + " " + without), language + ": Charts at the start was accepted");
			Assert.assertFalse(newLayoutAllows(language, withCharts(language).replace(chartsWord, chartsWord + " " + chartsWord)), language + ": Charts twice was accepted");
		}
	}

	@Test
	public void anotherLanguagesMenuIsRejected() {
		for (String language : sheet().names()) {
			for (String other : sheet().names()) {
				String otherText = newLayoutTexts(other).get(0)[0];
				if (!newLayoutTexts(language).get(0)[0].equals(otherText)) {
					Assert.assertFalse(newLayoutAllows(language, otherText), language + " accepted the menu of " + other);
				}
			}
		}
	}
}
