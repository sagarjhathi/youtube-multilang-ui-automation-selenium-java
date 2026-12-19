package main.test.java.tests;

import java.util.List;

import org.testng.Assert;
import org.testng.annotations.Test;

import main.java.yt_multi_lang_ui_validator.fileReader.DataSheets;
import main.java.yt_multi_lang_ui_validator.fileReader.SheetLookup;
import main.java.yt_multi_lang_ui_validator.pages.YtLandingPage;
import main.java.yt_multi_lang_ui_validator.utilities.GenericUtility;

/**
 * Offline checks (no browser) of the expected texts of the ICON-ONLY collapsed menu (Home, Shorts, Subscriptions, More:
 * the mini menu draws no text, seen live from 2026-12-19), kept in the column "Expected Text New Layout" of
 * data/expectedSideMenuCollapsed.xlsx. The test reads the words from each entry's aria-label and compares them with this
 * column; the usual mini menu keeps using "Expected Text". Each column must accept its own menu only.
 * Run with {@code mvn test -Dsurefire.suiteXmlFiles=src/main/test/java/runners/offline.xml}.
 */
public class IconOnlyCollapsedMenuTest {

	private static final String COLUMN = "Expected Text New Layout";

	private static SheetLookup sheet() {
		return DataSheets.sideMenuCollapsed();
	}

	private static List<String[]> iconOnlyTexts(String language) {
		return GenericUtility.acceptedCollapsedTexts(sheet().get(language).get(COLUMN));
	}

	private static boolean iconOnlyAllows(String language, String pageText) {
		return GenericUtility.indexOfAcceptedText(iconOnlyTexts(language), pageText) >= 0;
	}

	@Test
	public void everyLanguageHasAnIconOnlyTextThatAllowsItself() {
		Assert.assertFalse(sheet().names().isEmpty(), "no rows in the collapsed sheet");
		for (String language : sheet().names()) {
			Assert.assertFalse(sheet().get(language).get(COLUMN).trim().isEmpty(), language + ": the cell '" + COLUMN + "' is empty");
			for (String[] version : iconOnlyTexts(language)) {
				Assert.assertFalse(version[0].contains("{") || version[0].contains("}") || version[0].contains("||"), language + ": group left in " + version[0]);
			}
			String text = iconOnlyTexts(language).get(0)[0];
			Assert.assertTrue(iconOnlyAllows(language, text), language + ": its own icon-only text is not allowed: " + text);
		}
	}

	@Test
	public void theEnglishRowHasTheFourEntries() {
		// Home, Shorts, Subscriptions, More: the entries seen live in the aria-labels
		Assert.assertEquals(iconOnlyTexts("English (US)").get(0)[0], "Home Shorts Subscriptions More");
	}

	@Test
	public void theUsualMiniMenuIsRejectedByTheIconOnlyColumn() {
		for (String language : sheet().names()) {
			String usual = GenericUtility.acceptedCollapsedTexts(sheet().get(language).get("Expected Text")).get(0)[0];
			Assert.assertFalse(iconOnlyAllows(language, usual), language + ": the usual mini menu text is accepted as icon-only: " + usual);
		}
	}

	@Test
	public void theIconOnlyTextIsRejectedByTheUsualColumn() {
		for (String language : sheet().names()) {
			String iconOnly = iconOnlyTexts(language).get(0)[0];
			List<String[]> usual = GenericUtility.acceptedCollapsedTexts(sheet().get(language).get("Expected Text"));
			Assert.assertTrue(GenericUtility.indexOfAcceptedText(usual, iconOnly) < 0, language + ": the icon-only text is accepted as the usual menu: " + iconOnly);
		}
	}

	@Test
	public void aWrongWordIsRejected() {
		for (String language : sheet().names()) {
			String text = iconOnlyTexts(language).get(0)[0];
			Assert.assertFalse(iconOnlyAllows(language, text + "x"), language + ": a changed last word was accepted");
			Assert.assertFalse(iconOnlyAllows(language, "x" + text), language + ": a changed first word was accepted");
		}
	}

	@Test
	public void aMissingOrExtraEntryIsRejected() {
		for (String language : sheet().names()) {
			String text = iconOnlyTexts(language).get(0)[0];
			Assert.assertFalse(iconOnlyAllows(language, text.substring(0, text.lastIndexOf(' '))), language + ": a missing last entry was accepted");
			Assert.assertFalse(iconOnlyAllows(language, text + " Shorts"), language + ": an extra entry was accepted");
		}
	}

	/** Lingua reads the 4 labels of these rows wrongly (Dutch, Bosnian); only the listed languages skip the detection, only on the collapsed menu. */
	@Test
	public void detectionIsSkippedOnlyForTheListedLanguagesOfTheCollapsedMenu() {
		
		for (String listed : new String[] { "Afrikaans", "Dansk", "Hrvatski" }) {
			Assert.assertTrue(GenericUtility.isFlakyDetectionLanguage(listed, true), listed + " should skip detection on the collapsed menu");
			Assert.assertFalse(GenericUtility.isFlakyDetectionLanguage(listed, false), listed + " must not skip detection on the expanded menu");
		}
		Assert.assertFalse(GenericUtility.isFlakyDetectionLanguage("Deutsch", true), "Deutsch must keep its detection check");
		Assert.assertFalse(GenericUtility.isFlakyDetectionLanguage("Français", true), "Français must keep its detection check");
	}

	@Test
	public void theWordsAreJoinedWithASpace() {
		Assert.assertEquals(YtLandingPage.joinMenuWords(java.util.Arrays.asList("Home", "Shorts", "Subscriptions", "More"), true), "Home Shorts Subscriptions More");
	}

	/** Icons without text and without aria-labels leave nothing to compare: a clear error (LoopGuard stops the loop), never an empty text. */
	@Test
	public void anIconOnlyMenuWithoutAnyLabelIsAnError() {
		IllegalStateException error = Assert.expectThrows(IllegalStateException.class, () -> YtLandingPage.joinMenuWords(java.util.Arrays.asList(null, "", " ", null), true));
		Assert.assertTrue(error.getMessage().contains("aria-label"), "the error should name the missing aria-label: " + error.getMessage());
	}

	@Test
	public void oneMissingLabelIsStillComparedAndFails() {
		// a single empty label is not 'nothing to compare': the text is built and the comparison against the expected text fails
		String text = YtLandingPage.joinMenuWords(java.util.Arrays.asList("Home", "Shorts", null, "More"), true);
		Assert.assertFalse(iconOnlyAllows("English (US)", text), "a text with a missing label was accepted: " + text);
	}

	@Test
	public void theUsualMenuKeepsItsBehaviour() {
		Assert.assertEquals(YtLandingPage.joinMenuWords(java.util.Arrays.asList("Home", "Shorts", "Subscriptions", "You"), false), "Home Shorts Subscriptions You");
	}

	@Test
	public void anotherLanguagesMenuIsRejected() {
		String german = iconOnlyTexts("Deutsch").get(0)[0];
		Assert.assertFalse(iconOnlyAllows("Français", german), "German icon-only text was accepted for French");
		Assert.assertFalse(iconOnlyAllows("English (US)", german), "German icon-only text was accepted for English");
	}
}
