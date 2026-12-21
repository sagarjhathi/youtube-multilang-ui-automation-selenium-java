package main.test.java.tests;

import org.testng.Assert;
import org.testng.annotations.Test;

import main.java.yt_multi_lang_ui_validator.pages.YtLandingPage;
import main.java.yt_multi_lang_ui_validator.pages.YtLandingPage.SideMenuLayout;

/**
 * Offline checks (no browser) of the decision "new or usual side menu". The page can be half drawn after a language
 * switch (Home, Shorts, Subscriptions, no More row yet): that must never be read as the usual menu.
 * Run with {@code mvn test -Dsurefire.suiteXmlFiles=src/main/test/java/runners/offline.xml}.
 */
public class SideMenuLayoutDecisionTest {

	@Test
	public void moreRowMeansNewMenuEvenWithThreeEntries() {
		Assert.assertEquals(YtLandingPage.decideLayout(true, 3), SideMenuLayout.NEW);
	}

	@Test
	public void noMoreRowAndFourOrMoreEntriesMeansUsualMenu() {
		Assert.assertEquals(YtLandingPage.decideLayout(false, 4), SideMenuLayout.USUAL);
		Assert.assertEquals(YtLandingPage.decideLayout(false, 8), SideMenuLayout.USUAL);
	}

	@Test
	public void noMoreRowAndExactlyThreeEntriesIsUnknown() {
		// the half-drawn new menu of the TypeScript twin's nightly #155: it must not pass as the usual menu
		Assert.assertEquals(YtLandingPage.decideLayout(false, 3), SideMenuLayout.UNKNOWN);
	}

	@Test
	public void noMoreRowAndNoEntriesIsUnknown() {
		Assert.assertEquals(YtLandingPage.decideLayout(false, 0), SideMenuLayout.UNKNOWN);
	}
}
