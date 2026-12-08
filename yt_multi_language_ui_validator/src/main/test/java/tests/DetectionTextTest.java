package main.test.java.tests;

import org.testng.Assert;
import org.testng.annotations.Test;
import main.java.yt_multi_lang_ui_validator.utilities.GenericUtility;

/**
 * Offline checks (no browser) of the text prepared for Lingua: the untranslated English brand words are removed
 * before detection, but only as whole words and never for English. A wrong strip would skew the detected language.
 * Run with {@code mvn test -Dsurefire.suiteXmlFiles=src/main/test/java/runners/offline.xml}.
 */
public class DetectionTextTest {

	@Test
	public void englishKeepsItsBrandWords() {
		Assert.assertEquals(GenericUtility.removeEnglishWordsForNonEnglish("Home YouTube Shorts", "English (US)"), "Home YouTube Shorts");
	}

	@Test
	public void brandWordsAreRemovedForOtherLanguages() {
		Assert.assertEquals(GenericUtility.removeEnglishWordsForNonEnglish("Startseite YouTube Shorts Abos Music", "Deutsch"), "Startseite Abos");
	}

	@Test
	public void onlyWholeWordsAreRemovedAndCaseDoesNotMatter() {
		// "Musical" and "Studios" only contain a brand word, they are not one; "youtube" and "KIDS" are
		Assert.assertEquals(GenericUtility.removeEnglishWordsForNonEnglish("Musical youtube KIDS Studios", "Deutsch"), "Musical Studios");
	}

	@Test
	public void textThatWouldBecomeEmptyIsReturnedUnchanged() {
		Assert.assertEquals(GenericUtility.removeEnglishWordsForNonEnglish("YouTube Shorts", "Deutsch"), "YouTube Shorts");
	}

	@Test
	public void missingTextOrLanguageIsReturnedUnchanged() {
		Assert.assertNull(GenericUtility.removeEnglishWordsForNonEnglish(null, "Deutsch"));
		Assert.assertEquals(GenericUtility.removeEnglishWordsForNonEnglish("Home", null), "Home");
	}

	@Test
	public void shortTextIsRepeatedForDetection() {
		Assert.assertEquals(GenericUtility.repeatTextForDetection(" azerbaycan ", 3), "azerbaycan azerbaycan azerbaycan");
		Assert.assertEquals(GenericUtility.repeatTextForDetection("abc", 1), "abc");
		Assert.assertEquals(GenericUtility.repeatTextForDetection("  ", 4), "  ");
	}
}
