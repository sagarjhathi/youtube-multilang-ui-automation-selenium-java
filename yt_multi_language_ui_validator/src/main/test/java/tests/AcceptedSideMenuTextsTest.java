package main.test.java.tests;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.testng.Assert;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;
import main.java.yt_multi_lang_ui_validator.fileReader.FileReader;
import main.java.yt_multi_lang_ui_validator.utilities.GenericUtility;

/**
 * Offline checks (no browser) of the allowed side-menu versions kept in data/expectedSideMenuExpanded.xlsx.
 * Listed in offline.xml; run with {@code mvn test -Dsurefire.suiteXmlFiles=src/main/test/java/runners/offline.xml}.
 */
public class AcceptedSideMenuTextsTest {

	private static final String SHEET_FILE = "data/expectedSideMenuExpanded.xlsx";
	private static final String SHEET_NAME = "ExpectedSideMenuExpanded";

	private static final String AFRIKAANS_START = "Tuis Kortvideo's Intekeninge Myne Geskiedenis Musiek Flieks en TV";
	private static final String AFRIKAANS_END = "YouTube Kids Aangeegeskiedenis";

	private final List<String> languages = new ArrayList<>();
	private final List<String> bases = new ArrayList<>();
	private final List<String> slotCells = new ArrayList<>();
	private final List<String> premiumCells = new ArrayList<>();
	private final Map<String, List<String[]>> acceptedByLanguage = new LinkedHashMap<>();

	@BeforeClass
	public void readSheet() {
		FileReader reader = new FileReader();
		reader.loadWorkbook(SHEET_FILE);
		reader.loadSheet(SHEET_NAME);
		for (int row = 1; row < reader.getRowCount(); row++) {
			String language = reader.getCellValue(row, 0);
			languages.add(language);
			bases.add(reader.getCellValue(row, 1));
			slotCells.add(reader.getCellValue(row, 2));
			premiumCells.add(reader.getCellValue(row, 3));
			acceptedByLanguage.put(language, GenericUtility.loadAcceptedSideMenuTexts(reader, row));
		}
		reader.closeWorkbook();
	}

	/** True when the page text equals one of the allowed texts of the language, the way the test decides it. */
	private boolean allowed(String language, String pageText) {
		List<String[]> accepted = acceptedByLanguage.get(language);
		Assert.assertNotNull(accepted, "language not in the sheet: " + language);
		return GenericUtility.indexOfAcceptedText(accepted, GenericUtility.comparableSideMenuText(pageText)) >= 0;
	}

	private void assertAllowed(String language, String pageText) {
		Assert.assertTrue(allowed(language, pageText), language + " should be allowed: " + pageText);
	}

	private void assertRejected(String language, String pageText) {
		Assert.assertFalse(allowed(language, pageText), language + " should be rejected: " + pageText);
	}

	private static String afrikaans(String slotAndPremium) {
		return AFRIKAANS_START + " " + slotAndPremium + " " + AFRIKAANS_END;
	}

	// A) generation

	@Test
	public void sixTextsInOrderWithoutDoubleSpaces() {
		Map<String, List<String>> options = new LinkedHashMap<>();
		options.put("slot", GenericUtility.splitOptions("Live || Hype || (none)"));
		options.put("premium", GenericUtility.splitOptions("YouTube Premium || Try Premium for $0"));
		List<String[]> accepted = GenericUtility.acceptedSideMenuTexts("Home Shorts {slot} {premium} Kids", options);

		List<String> texts = new ArrayList<>();
		for (String[] entry : accepted) {
			texts.add(entry[0]);
		}
		Assert.assertEquals(texts, List.of(
				"Home Shorts Live YouTube Premium Kids",
				"Home Shorts Live Try Premium for $0 Kids",
				"Home Shorts Hype YouTube Premium Kids",
				"Home Shorts Hype Try Premium for $0 Kids",
				"Home Shorts YouTube Premium Kids",
				"Home Shorts Try Premium for $0 Kids"));
		Assert.assertEquals(accepted.get(0)[1], "slot=Live premium=YouTube Premium");
		Assert.assertEquals(accepted.get(4)[1], "slot=(none) premium=YouTube Premium");
	}

	@Test
	public void optionsKeepSingleBarsAndCommas() {
		Assert.assertEquals(GenericUtility.splitOptions("A, B | C || D ||  (none) "), List.of("A, B | C", "D", ""));
	}

	@Test
	public void matcherReturnsTheIndexOfTheEqualText() {
		List<String[]> accepted = acceptedByLanguage.get("Afrikaans");
		Assert.assertEquals(GenericUtility.indexOfAcceptedText(accepted, GenericUtility.comparableSideMenuText(afrikaans("Regstreeks YouTube Premium"))), 0);
		Assert.assertTrue(GenericUtility.indexOfAcceptedText(accepted, GenericUtility.comparableSideMenuText(afrikaans("Ophef YouTube Premium"))) > 0);
		Assert.assertEquals(GenericUtility.indexOfAcceptedText(accepted, GenericUtility.comparableSideMenuText(afrikaans("Gaming YouTube Premium"))), -1);
	}

	// B) the texts really seen are allowed

	@Test
	public void afrikaansEveryObservedVersionIsAllowed() {
		assertAllowed("Afrikaans", afrikaans("Ophef YouTube Premium"));
		assertAllowed("Afrikaans", afrikaans("Regstreeks YouTube Premium"));
		assertAllowed("Afrikaans", AFRIKAANS_START + " Regstreeks YouTube Premium YouTube Kids YouTube Labs Aangeegeskiedenis");
		assertAllowed("Afrikaans", AFRIKAANS_START + " Regstreeks Probeer Premium vir $0 YouTube Kids YouTube Labs Aangeegeskiedenis");
		assertAllowed("Afrikaans", afrikaans("Regstreeks Probeer Premium vir $0"));
		assertAllowed("Afrikaans", afrikaans("YouTube Premium"));
	}

	@Test
	public void englishUsEveryObservedVersionIsAllowed() {
		String start = "Home Shorts Subscriptions You History Music Movies & TV";
		assertAllowed("English (US)", start + " Hype YouTube Premium YouTube Kids Report history");
		assertAllowed("English (US)", start + " Live YouTube Premium YouTube Kids Report history");
		assertAllowed("English (US)", start + " Live YouTube Premium YouTube Kids YouTube Labs Report history");
		assertAllowed("English (US)", start + " Live Try Premium for $0 YouTube Kids YouTube Labs Report history");
	}

	@Test
	public void frenchCanadaEveryObservedVersionIsAllowed() {
		String start = "Accueil Shorts Abonnements Vous Historique Musique Films et émissions de télévision";
		assertAllowed("Français (Canada)", start + " Applaudissement YouTube Premium YouTube Kids Historique des rapports");
		assertAllowed("Français (Canada)", start + " Jeux vidéo YouTube Premium YouTube Kids Historique des rapports");
		assertAllowed("Français (Canada)", start + " Jeux vidéo YouTube Premium YouTube Kids YouTube Labs Historique des rapports");
		assertAllowed("Français (Canada)", start + " Jeux vidéo Essayez Premium pour 0 USD YouTube Kids Historique des rapports");
		assertAllowed("Français (Canada)", start + " YouTube Premium YouTube Kids Historique des rapports");
	}

	// C) texts that must be rejected

	@Test
	public void aNewPromoWordingIsRejected() {
		assertRejected("Afrikaans", afrikaans("Regstreeks Probeer Premium vir $1"));
	}

	@Test
	public void anotherEntryInTheSlotIsRejected() {
		assertRejected("Afrikaans", afrikaans("Gaming YouTube Premium"));
	}

	@Test
	public void bothSlotWordsTogetherAreRejected() {
		assertRejected("Afrikaans", afrikaans("Regstreeks Ophef YouTube Premium"));
	}

	@Test
	public void aChangedWordElsewhereIsRejected() {
		assertRejected("Afrikaans", afrikaans("Regstreeks YouTube Premium").replace("Tuis", "Home"));
	}

	@Test
	public void aCutMenuIsRejected() {
		assertRejected("Afrikaans", "Tuis Kortvideo's Intekeninge Myne Geskiedenis");
	}

	@Test
	public void theSlotWordAfterThePremiumEntryIsRejected() {
		assertRejected("Afrikaans", afrikaans("YouTube Premium Regstreeks"));
	}

	// E) alternative words written inline as {usual || other}

	@Test
	public void inlineAlternativesGiveEveryVersionUsualFirst() {
		List<String[]> versions = GenericUtility.expandAlternatives("{Ev || Əsas səhifə} Shorts {A || B || C}");
		List<String> texts = new ArrayList<>();
		for (String[] version : versions) {
			texts.add(version[0]);
		}
		Assert.assertEquals(texts, List.of("Ev Shorts A", "Ev Shorts B", "Ev Shorts C", "Əsas səhifə Shorts A", "Əsas səhifə Shorts B", "Əsas səhifə Shorts C"));
		Assert.assertEquals(versions.get(0)[1], "word=Ev word=A");
	}

	@Test
	public void aTextWithoutAGroupIsUnchanged() {
		// {slot} has no "||" inside, so it is a placeholder and not a group of alternatives
		List<String[]> versions = GenericUtility.expandAlternatives("Home {slot} Kids");
		Assert.assertEquals(versions.size(), 1);
		Assert.assertEquals(versions.get(0)[0], "Home {slot} Kids");
	}

	@Test
	public void emptyOrRepeatedOptionsAreRejectedAtLoad() {
		Assert.expectThrows(IllegalArgumentException.class, () -> GenericUtility.expandAlternatives("{Ev || } Shorts"));
		Assert.expectThrows(IllegalArgumentException.class, () -> GenericUtility.expandAlternatives("{Ev || Ev} Shorts"));
	}

	@Test
	public void collapsedMenuAcceptsTheUsualAndTheOtherWordOnly() {
		List<String[]> accepted = GenericUtility.acceptedCollapsedTexts("{Ev || Əsas səhifə} Shorts Abunəliklər Siz");
		Assert.assertEquals(GenericUtility.indexOfAcceptedText(accepted, "Ev Shorts Abunəliklər Siz"), 0);
		Assert.assertEquals(GenericUtility.indexOfAcceptedText(accepted, "Əsas səhifə Shorts Abunəliklər Siz"), 1);
		// a third word, or a change elsewhere in the text, is still wrong
		Assert.assertEquals(GenericUtility.indexOfAcceptedText(accepted, "Ana səhifə Shorts Abunəliklər Siz"), -1);
		Assert.assertEquals(GenericUtility.indexOfAcceptedText(accepted, "Ev Shorts Abunəliklər"), -1);
		Assert.assertEquals(GenericUtility.indexOfAcceptedText(accepted, "Ev Əsas səhifə Shorts Abunəliklər Siz"), -1);
	}

	@Test
	public void collapsedMenuIsNotStrippedOfKeywords() {
		// the collapsed menu is compared as shown: "YouTube Music" must not be dropped from the expected text
		List<String[]> accepted = GenericUtility.acceptedCollapsedTexts("Home YouTube Music Shorts");
		Assert.assertEquals(GenericUtility.indexOfAcceptedText(accepted, "Home Shorts"), -1);
		Assert.assertEquals(GenericUtility.indexOfAcceptedText(accepted, "Home YouTube Music Shorts"), 0);
	}

	@Test
	public void inlineWordsAndPlaceholdersCombine() {
		Map<String, List<String>> options = new LinkedHashMap<>();
		options.put("slot", GenericUtility.splitOptions("Live || (none)"));
		options.put("premium", GenericUtility.splitOptions("YouTube Premium"));
		List<String[]> accepted = GenericUtility.acceptedSideMenuTexts("{Ev || Əsas səhifə} Shorts {slot} {premium} Kids", options);
		Assert.assertEquals(accepted.size(), 4);
		Assert.assertEquals(GenericUtility.indexOfAcceptedText(accepted, "Ev Shorts Live YouTube Premium Kids"), 0);
		Assert.assertTrue(GenericUtility.indexOfAcceptedText(accepted, "Əsas səhifə Shorts YouTube Premium Kids") > 0);
		Assert.assertEquals(GenericUtility.indexOfAcceptedText(accepted, "Ana Shorts Live YouTube Premium Kids"), -1);
	}

	@Test
	public void everyCollapsedRowExpandsWithoutLeftoverBraces() throws java.io.IOException {
		main.java.yt_multi_lang_ui_validator.fileReader.SheetLookup sheet = main.java.yt_multi_lang_ui_validator.fileReader.DataSheets.sideMenuCollapsed();
		Assert.assertFalse(sheet.names().isEmpty(), "no rows in the collapsed sheet");
		for (String language : sheet.names()) {
			for (String[] version : GenericUtility.acceptedCollapsedTexts(sheet.get(language).get("Expected Text"))) {
				Assert.assertFalse(version[0].contains("{") || version[0].contains("}") || version[0].contains("||"), language + ": group left in " + version[0]);
			}
		}
	}

	// F) the real Azerbaijani rows: Home is shown as "Ev" or as "Əsas səhifə" (run #683)

	private static final String AZERBAIJANI = "Azərbaycan";
	private static final String HOME_OLD = "Ev";
	private static final String HOME_NEW = "Əsas səhifə";

	@Test
	public void azerbaijaniExpandedAcceptsBothHomeWordsOnly() {
		String usual = acceptedByLanguage.get(AZERBAIJANI).get(0)[0];
		Assert.assertTrue(usual.startsWith(HOME_OLD + " "), "the usual version starts with the old word: " + usual);
		String rest = usual.substring(HOME_OLD.length());
		assertAllowed(AZERBAIJANI, HOME_OLD + rest);
		assertAllowed(AZERBAIJANI, HOME_NEW + rest);
		assertRejected(AZERBAIJANI, "Ana səhifə" + rest);
		assertRejected(AZERBAIJANI, HOME_OLD + " " + HOME_NEW + rest);
	}

	@Test
	public void azerbaijaniCollapsedAcceptsBothHomeWordsOnly() throws java.io.IOException {
		String base = main.java.yt_multi_lang_ui_validator.fileReader.DataSheets.sideMenuCollapsed().get(AZERBAIJANI).get("Expected Text");
		List<String[]> accepted = GenericUtility.acceptedCollapsedTexts(base);
		String rest = accepted.get(0)[0].substring(HOME_OLD.length());
		Assert.assertEquals(GenericUtility.indexOfAcceptedText(accepted, HOME_OLD + rest), 0);
		Assert.assertEquals(GenericUtility.indexOfAcceptedText(accepted, HOME_NEW + rest), 1);
		Assert.assertEquals(GenericUtility.indexOfAcceptedText(accepted, "Ana səhifə" + rest), -1);
	}

	// G) the real Swedish rows: "Ditt YouTube" is shown as "Du" (nightly run #693)

	private static final String SWEDISH = "Svenska";
	private static final String YOU_OLD = "Ditt YouTube";
	private static final String YOU_NEW = "Du";

	@Test
	public void swedishExpandedAcceptsBothYouWordsOnly() {
		String usual = acceptedByLanguage.get(SWEDISH).get(0)[0];
		Assert.assertTrue(usual.contains(" " + YOU_OLD + " "), "the usual version holds the old word: " + usual);
		assertAllowed(SWEDISH, usual);
		assertAllowed(SWEDISH, usual.replace(YOU_OLD, YOU_NEW));
		assertRejected(SWEDISH, usual.replace(YOU_OLD, "Din YouTube"));
		assertRejected(SWEDISH, usual.replace(YOU_OLD, YOU_OLD + " " + YOU_NEW));
	}

	@Test
	public void swedishCollapsedAcceptsBothYouWordsOnly() throws java.io.IOException {
		String base = main.java.yt_multi_lang_ui_validator.fileReader.DataSheets.sideMenuCollapsed().get(SWEDISH).get("Expected Text");
		List<String[]> accepted = GenericUtility.acceptedCollapsedTexts(base);
		String usual = accepted.get(0)[0];
		Assert.assertEquals(GenericUtility.indexOfAcceptedText(accepted, usual), 0);
		Assert.assertEquals(GenericUtility.indexOfAcceptedText(accepted, usual.replace(YOU_OLD, YOU_NEW)), 1);
		Assert.assertEquals(GenericUtility.indexOfAcceptedText(accepted, usual.replace(YOU_OLD, "Din YouTube")), -1);
	}

	// D) the data of all rows

	@Test
	public void everyRowIsWellFormed() {
		Assert.assertFalse(languages.isEmpty(), "no rows read from the sheet");
		for (int row = 0; row < languages.size(); row++) {
			String language = languages.get(row);
			Assert.assertEquals(count(bases.get(row), "{slot}"), 1, language + ": {slot} must appear once in the base");
			Assert.assertEquals(count(bases.get(row), "{premium}"), 1, language + ": {premium} must appear once in the base");
			Assert.assertFalse(slotCells.get(row).isEmpty(), language + ": slot options are empty");
			Assert.assertFalse(premiumCells.get(row).isEmpty(), language + ": premium options are empty");
			for (String option : GenericUtility.splitOptions(slotCells.get(row))) {
				Assert.assertFalse(option.contains("{"), language + ": slot option holds a placeholder: " + option);
			}
			for (String option : GenericUtility.splitOptions(premiumCells.get(row))) {
				Assert.assertFalse(option.contains("{"), language + ": premium option holds a placeholder: " + option);
			}

			List<String[]> accepted = acceptedByLanguage.get(language);
			int expectedCount = GenericUtility.splitOptions(slotCells.get(row)).size() * GenericUtility.splitOptions(premiumCells.get(row)).size()
					* GenericUtility.expandAlternatives(bases.get(row)).size();
			Assert.assertEquals(accepted.size(), expectedCount, language + ": number of allowed texts");
			for (int first = 0; first < accepted.size(); first++) {
				Assert.assertFalse(accepted.get(first)[0].contains("{"), language + ": placeholder left unfilled in " + accepted.get(first)[0]);
				Assert.assertFalse(accepted.get(first)[0].contains("  "), language + ": double space in " + accepted.get(first)[0]);
				for (int second = first + 1; second < accepted.size(); second++) {
					Assert.assertNotEquals(accepted.get(first)[0], accepted.get(second)[0],
							language + ": two allowed texts are equal (" + accepted.get(first)[1] + " / " + accepted.get(second)[1] + ")");
				}
			}
		}
	}

	private static int count(String text, String part) {
		int found = 0;
		int at = text.indexOf(part);
		while (at >= 0) {
			found++;
			at = text.indexOf(part, at + part.length());
		}
		return found;
	}
}
