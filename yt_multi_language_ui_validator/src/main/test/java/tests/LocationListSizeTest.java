package main.test.java.tests;

import org.testng.Assert;
import org.testng.annotations.Test;

import main.java.yt_multi_lang_ui_validator.utilities.GenericUtility;

/**
 * Offline checks (no browser) of the location list size rule: in a run for ALL locations, a page list shorter than the
 * country sheet is an error (the list did not load fully), never a quiet pass with fewer locations checked.
 * Run with {@code mvn test -Dsurefire.suiteXmlFiles=src/main/test/java/runners/offline.xml}.
 */
public class LocationListSizeTest {

	@Test
	public void fewerRowsWithRunForAllIsAnErrorNamingBothNumbers() {
		String problem = GenericUtility.locationListProblem(true, 111, 40);
		Assert.assertEquals(problem, "The page lists 40 locations but the country sheet has 111; the list may not have loaded fully");
	}

	@Test
	public void equalRowsPass() {
		Assert.assertNull(GenericUtility.locationListProblem(true, 111, 111));
	}

	@Test
	public void moreRowsPass() {
		// a new location: the loop fails on that row by name, this check stays quiet
		Assert.assertNull(GenericUtility.locationListProblem(true, 111, 112));
	}

	@Test
	public void runForAllOffNeverReports() {
		Assert.assertNull(GenericUtility.locationListProblem(false, 111, 40));
		Assert.assertNull(GenericUtility.locationListProblem(false, 111, 0));
	}
}
