package main.test.java.tests;

import org.testng.Assert;
import org.testng.annotations.Test;

import main.java.yt_multi_lang_ui_validator.utilities.GenericUtility;

/**
 * Offline checks (no browser) of the run size rule: a count above the number of rows stops the run with a clear
 * message instead of quietly checking fewer items. Not checked when "run for all" is on.
 * Run with {@code mvn test -Dsurefire.suiteXmlFiles=src/main/test/java/runners/offline.xml}.
 */
public class RunSizeLimitTest {

	@Test
	public void locationCountAboveRowsThrowsAndNamesTheKey() {
		IllegalArgumentException error = Assert.expectThrows(IllegalArgumentException.class,
				() -> GenericUtility.locationCountFor(false, false, 200, 111));
		Assert.assertEquals(error.getMessage(),
				"Run setting 'locationCount' is 200 but there are only 111 rows (runForAll is off); lower it or turn runForAll on");
	}

	@Test
	public void scheduledRunNamesTheCiKey() {
		IllegalArgumentException error = Assert.expectThrows(IllegalArgumentException.class,
				() -> GenericUtility.locationCountFor(true, false, 200, 111));
		Assert.assertTrue(error.getMessage().contains("'locationCountCI'"), error.getMessage());
	}

	@Test
	public void locationCountEqualToRowsPasses() {
		Assert.assertEquals(GenericUtility.locationCountFor(false, false, 111, 111), 111);
	}

	@Test
	public void locationCountBelowRowsIsUsedAsIs() {
		Assert.assertEquals(GenericUtility.locationCountFor(false, false, 10, 111), 10);
	}

	@Test
	public void runForAllWithHugeCountPasses() {
		Assert.assertEquals(GenericUtility.locationCountFor(false, true, 100000, 111), 111);
		// languages: 53 languages + the header row = 54 rows; all of them are read
		Assert.assertEquals(GenericUtility.languageRowsFor(false, true, 100000, 54), 54);
	}

	@Test
	public void languageCountAboveLanguagesThrowsWithPlainNumbers() {
		// 54 rows = header + 53 languages, so the message must say 53, not 54
		IllegalArgumentException error = Assert.expectThrows(IllegalArgumentException.class,
				() -> GenericUtility.languageRowsFor(false, false, 54, 54));
		Assert.assertEquals(error.getMessage(),
				"Run setting 'languageCount' is 54 but there are only 53 rows (runForAll is off); lower it or turn runForAll on");
	}

	@Test
	public void languageCountEqualToLanguagesPassesAndHeaderRowIsNotCounted() {
		// 53 languages asked for: the header row is added on top, 54 rows are read
		Assert.assertEquals(GenericUtility.languageRowsFor(false, false, 53, 54), 54);
	}

	@Test
	public void countBelowOneStillThrowsItsOwnMessage() {
		IllegalArgumentException error = Assert.expectThrows(IllegalArgumentException.class,
				() -> GenericUtility.locationCountFor(false, false, 0, 111));
		Assert.assertEquals(error.getMessage(), "Setting 'locationCount' must be at least 1 but is 0");
	}
}
