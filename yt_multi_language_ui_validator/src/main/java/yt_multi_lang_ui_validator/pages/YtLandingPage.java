package main.java.yt_multi_lang_ui_validator.pages;

import java.time.Duration;
import java.util.List;

import org.apache.logging.log4j.Logger;
import org.openqa.selenium.By;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.WebDriverWait;

import main.java.yt_multi_lang_ui_validator.base.BasePage;
import main.java.yt_multi_lang_ui_validator.config.ConfigManager;
import main.java.yt_multi_lang_ui_validator.logger.LoggerUtility;
import main.java.yt_multi_lang_ui_validator.safeActions.SafeActions;
import main.java.yt_multi_lang_ui_validator.utilities.ScreenshotUtilUpdated;

public class YtLandingPage  extends BasePage{

	private static final Logger log = LoggerUtility.getLogger(YtLandingPage.class);
	private final SafeActions safeAct;

	public YtLandingPage() {
		super();
		this.safeAct = new SafeActions(driver);
		log.info("Initialized YtLandingPage with driver: {}", driver);
	}


	// ------------------------------------------------------------------
	// Locators, grouped by place on the page
	// ------------------------------------------------------------------

	// top bar
	public By settingsButton=By.xpath("//ytd-topbar-menu-button-renderer[@class='style-scope ytd-masthead style-default']");

	public By sideMenuButton=By.xpath("//ytd-topbar-logo-renderer[@id='logo']/preceding-sibling::*[@id='guide-button']");

	/** The usual search box (an input), or the newer one (a textarea with an "Ask YouTube" button). The input part is unchanged on purpose. */
	public static final String SEARCH_BOX_XPATH="//input[@class='ytSearchboxComponentInput yt-searchbox-input title'] | //textarea[contains(@class,'ytSearchboxComponentInput') and contains(@class,'yt-searchbox-input')]";
	public By searchBox=By.xpath(SEARCH_BOX_XPATH);

	public By countryCodeLabel=By.xpath("(//span[@id='country-code'])[1]");

	// side menu
	public By expandedSideMenuEntries=By.xpath("//ytd-guide-entry-renderer[@class='style-scope ytd-guide-section-renderer']");

	public By collapsedSideMenuEntries=By.xpath("//ytd-mini-guide-renderer[@class='style-scope ytd-app']//ytd-mini-guide-entry-renderer");

	// new side menu layout (seen live 2026-12-18): Home, Shorts, Subscriptions and a folded "More" group that holds the other entries
	public By moreGroupHeader=By.xpath("//ytd-guide-section-renderer//ytd-guide-entry-renderer[@id='header-entry']");

	public By newLayoutEntries=By.xpath("//ytd-guide-section-renderer//ytd-guide-entry-renderer[not(@id='header-entry')]");

	// settings menu
	public By settingsMenu=By.xpath("//ytd-multi-page-menu-renderer");

	/** The rows you see inside the open settings menu (Appearance, Language, Location...). Language independent. */
	public By settingsMenuRows=By.xpath("//ytd-multi-page-menu-renderer//ytd-compact-link-renderer");

	public By languageRow=By.xpath("(//div[@id='content-icon'])[2]");

	public By locationRow=By.xpath("(//div[@id='content-icon'])[4]");

	public By locationRows=By.xpath("//yt-multi-page-menu-section-renderer[@class='style-scope ytd-multi-page-menu-renderer']//ytd-compact-link-renderer");

	// search filter
	public By searchFilterButton = By.xpath("//div[@id='filter-button']");

	public By searchFilterPopup=By.xpath("//ytd-search-filter-options-dialog-renderer[@class='style-scope ytd-popup-container']");

	public By searchFilterCloseButton=By.xpath("//yt-icon[@icon='close']");


	// ------------------------------------------------------------------
	// Open and close
	// ------------------------------------------------------------------

	public void openLandingPage() {

		String url=ConfigManager.get("Url");
		driver.get(url);
		log.info("Opened YouTube landing page.");
	}


	/** One plain click on the settings button: opens the menu when it is closed and closes it when it is open. */
	public void toggleSettingsMenu() throws InterruptedException {
		log.info("Clicking settings ellipses button...");
		safeAct.safeFindElement(settingsButton).click();
	}

	/** Opens the settings menu only if it is closed, so repeated calls never toggle it shut. */
	public void openSettingsMenu() {
		if (!isSettingsMenuOpen()) {
			log.info("Settings menu is closed, opening it...");
			safeAct.safeFindElement(settingsButton).click();
		}
		wait.until(d -> isSettingsMenuOpen());
	}

	/** Closes the settings menu only if it is open, so repeated calls never toggle it open. */
	public void closeSettingsMenu() {
		if (isSettingsMenuOpen()) {
			log.info("Settings menu is open, closing it...");
			safeAct.safeFindElement(settingsButton).click();
		}
		wait.until(d -> !isSettingsMenuOpen());
	}

	/**
	 * The dropdown exists only while the settings menu is open. The ellipses click just before this one can be missed,
	 * and a page refresh (the SafeActions retry) would only close the menu again. So the menu is given a moment to
	 * show and, if it still has not, opened here.
	 */
	public void openLanguageList() throws InterruptedException {
		log.info("Clicking language dropdown...");
		recoverSettingsMenuIfClosed();
		safeAct.safeFindElement(languageRow).click();
	}

	public void openLocationList() {
		log.info("Clicking on location dropdown under settings..");
		recoverSettingsMenuIfClosed();
		safeAct.safeClick(locationRow);

	}

	/** Collapses the side menu. Does nothing if it is already collapsed; clicks once more if the first click was missed. */
	public void collapseSideMenuIfExpanded() {
		log.info("Clicking left ellipses in the landing page");
		if (isSideMenuCollapsed()) {
			log.info("Side menu is already collapsed, no click needed");
			return;
		}
		safeAct.safeFindElement(sideMenuButton).click();
		if (!sideMenuCollapsesWithin(3)) {
			log.warn("Side menu did not collapse, clicking left ellipses once more");
			ScreenshotUtilUpdated.capture("menu-collapse-failed", "side menu", 0);
			safeAct.safeFindElement(sideMenuButton).click();
			if (!sideMenuCollapsesWithin(3)) {
				// the collapsed-menu tests would read an expanded menu and fail later with a confusing text difference
				throw new IllegalStateException("Side menu did not collapse after 2 clicks (the mini menu entries are not displayed)");
			}
		}
	}

	/** The side menu is collapsed while its mini-guide entries are displayed. */
	private boolean isSideMenuCollapsed() {
		try {
			return driver.findElements(collapsedSideMenuEntries).stream().anyMatch(WebElement::isDisplayed);
		} catch (StaleElementReferenceException e) {
			return false;
		}
	}

	private boolean sideMenuCollapsesWithin(int seconds) {
		try {
			new WebDriverWait(driver, Duration.ofSeconds(seconds)).until(d -> isSideMenuCollapsed());
			return true;
		} catch (TimeoutException e) {
			return false;
		}
	}

	public void typeInSearchBox(String input) {
		log.info("Giving input into the search bar with input as  = "+input);
		safeAct.safeClick(searchBox);
		safeAct.safeFindElement(searchBox).sendKeys(input);
	}

	public void openSearchFilter() {
		log.info("Clicking on global filter button in landing page..");
		safeAct.safeClick(searchFilterButton);
	}

	public void closeSearchFilter() {
		log.info("Closing the global filter pop-up in landing page..");
		safeAct.safeFindElement(searchFilterCloseButton).click();
	}


	// ------------------------------------------------------------------
	// Pick
	// ------------------------------------------------------------------

	public WebElement languageEntry(String name) {
		By locator=By.xpath("//yt-multi-page-menu-section-renderer[@class='style-scope ytd-multi-page-menu-renderer']//yt-formatted-string[@id='label' and text()='" + name + "']");
		log.info("Looking for language element with name: {}", name);
		WebElement safeElement = safeAct.safeFindElement(locator);
		log.info("Language element locator: {}", locator);
		return safeElement;
	}


	public By languageEntryLocator(String name) {
		By locator=By.xpath("//yt-multi-page-menu-section-renderer[@class='style-scope ytd-multi-page-menu-renderer']//yt-formatted-string[@id='label' and text()='" + name + "']");
		safeAct.safeFindElement(locator);
		log.info("Looking for language element with name: {}", name);
		return locator;
	}


	// ------------------------------------------------------------------
	// Read
	// ------------------------------------------------------------------

	public List<WebElement> readLocationRows() {
		log.info("Fetching the location list ...");
		long startedAt = System.currentTimeMillis(); // measure only: getText() below is one browser round trip per row
		List<WebElement>list=safeAct.safeFindElements(locationRows);
		list.removeIf(el -> el.getText().trim().isEmpty());
		log.info("Fetched the location list, count = " + list.size() + " in " + (System.currentTimeMillis() - startedAt) + " ms");
		return list;

	}

	/** The two side menus YouTube shows, or UNKNOWN while the page has not drawn enough to tell them apart. */
	public enum SideMenuLayout { NEW, USUAL, UNKNOWN }

	/** Entries the new menu shows before its More group is opened (Home, Shorts, Subscriptions); the usual menu has more. */
	private static final int NEW_MENU_ENTRIES_BEFORE_MORE = 3;
	private static final long LAYOUT_WAIT_MS = 8000;
	private static final long LAYOUT_POLL_MS = 250;

	/**
	 * Decides the layout from what the page shows right now. A positive sign is needed for each answer:
	 * the More row means NEW; more than 3 entries without it means USUAL; anything less is UNKNOWN (not drawn yet),
	 * never a guess of "usual" (a half-drawn new menu has only the 3 common entries).
	 */
	public static SideMenuLayout decideLayout(boolean moreRowPresent, int usualEntryCount) {
		if (moreRowPresent) {
			return SideMenuLayout.NEW;
		}
		return usualEntryCount > NEW_MENU_ENTRIES_BEFORE_MORE ? SideMenuLayout.USUAL : SideMenuLayout.UNKNOWN;
	}

	/**
	 * True when YouTube shows the new side menu: a folded "More" group after Home, Shorts and Subscriptions.
	 * Waits (up to 8 s, asks again every 250 ms) until the page shows a sign of one of the two menus; a menu that is
	 * already drawn is answered at once. Throws when it is still unclear, so the loop retries the item.
	 */
	public boolean isNewSideMenuLayout() {
		long deadline = System.currentTimeMillis() + LAYOUT_WAIT_MS;
		int entries;
		while (true) {
			entries = driver.findElements(expandedSideMenuEntries).size();
			SideMenuLayout layout = decideLayout(!driver.findElements(moreGroupHeader).isEmpty(), entries);
			if (layout != SideMenuLayout.UNKNOWN) {
				return layout == SideMenuLayout.NEW;
			}
			if (System.currentTimeMillis() >= deadline) {
				break;
			}
			try {
				Thread.sleep(LAYOUT_POLL_MS);
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
				break;
			}
		}
		throw new IllegalStateException("Could not tell the side menu layout: after " + LAYOUT_WAIT_MS + " ms there is no More row and the usual menu has "
				+ entries + " entries (" + NEW_MENU_ENTRIES_BEFORE_MORE + " or less) | page=" + driver.getCurrentUrl());
	}

	public List<WebElement> readExpandedSideMenuEntries() throws InterruptedException{
		log.info("Fetching the side menu in expanded view");
		safeAct.safeFindElements(expandedSideMenuEntries); // waits until the menu is on the page (Home, Shorts and Subscriptions exist in both layouts)
		if (isNewSideMenuLayout()) {
			return readNewLayoutEntries();
		}
		return readUntilStable(() -> safeAct.safeFindElements(expandedSideMenuEntries));
	}

	/** New layout: unfold the "More" group when it is folded (its entries have no text yet), then read every entry except the "More" row itself. */
	private List<WebElement> readNewLayoutEntries() throws InterruptedException {
		if (driver.findElements(newLayoutEntries).stream().anyMatch(entry -> entry.getText().isBlank())) {
			log.info("New side menu layout: opening the More group");
			safeAct.safeFindElement(moreGroupHeader).click();
		}
		return readUntilStable(() -> driver.findElements(newLayoutEntries).stream().filter(entry -> !entry.getText().isBlank()).toList());
	}


	public List<WebElement> readCollapsedSideMenuEntries() throws InterruptedException{
		log.info("Fetching the side menu in collapsed view");
		List<WebElement> sideMenuList=readUntilStable(() -> safeAct.safeFindElements(collapsedSideMenuEntries));
		return sideMenuList;
	}

	/** True when the mini menu draws no text (icons only, the new menu: Home, Shorts, Subscriptions, More). */
	public boolean isCollapsedMenuIconOnly(List<WebElement> entries) {
		return !entries.isEmpty() && entries.stream().allMatch(entry -> entry.getText().isBlank());
	}

	/** The mini menu words, space separated. An icon-only entry has no visible text, so its link's aria-label (the page's own name, also its hover tooltip) is used. */
	public String collapsedMenuText(List<WebElement> entries) {
		boolean iconOnly = isCollapsedMenuIconOnly(entries);
		List<String> words = new java.util.ArrayList<>();
		for (WebElement entry : entries) {
			words.add(iconOnly ? entry.findElement(By.xpath(".//a[@id='endpoint']")).getAttribute("aria-label") : entry.getText());
		}
		return joinMenuWords(words, iconOnly);
	}

	/** Joins the words with a space. An icon-only menu whose labels are all empty is an error, not a text to compare (nothing could be checked). */
	public static String joinMenuWords(List<String> words, boolean iconOnly) {
		StringBuilder text = new StringBuilder();
		for (String word : words) {
			text.append(word == null ? "" : word).append(" ");
		}
		if (iconOnly && text.toString().isBlank()) {
			throw new IllegalStateException("The collapsed menu shows icons without text and its entries have no aria-label either (" + words.size() + " entries): there is nothing to compare");
		}
		return text.toString().trim();
	}


	/** Extra reads allowed after the first one while the menu is still changing. */
	private static final int MENU_MAX_EXTRA_READS = 10;
	/** Identical reads in a row (the first one included) that count as a settled menu. */
	private static final int MENU_STABLE_READS = 3;
	private static final long MENU_READ_INTERVAL_MS = 500;

	/**
	 * The menu can still be filling up after a language switch, so a single read may return only the first entries.
	 * Reads the menu, then reads it again every 500 ms until the joined text is identical on 3 reads in a row
	 * (at most 10 extra reads). Returns the last read if it never settles, so the comparison stays strict.
	 */
	public static List<WebElement> readUntilStable(java.util.function.Supplier<List<WebElement>> reader) throws InterruptedException {
		List<WebElement> elements = reader.get();
		String text = menuText(elements);
		int identicalReads = 1;
		for (int extraRead = 0; extraRead < MENU_MAX_EXTRA_READS && identicalReads < MENU_STABLE_READS; extraRead++) {
			Thread.sleep(MENU_READ_INTERVAL_MS);
			List<WebElement> reRead = reader.get();
			String reReadText = menuText(reRead);
			if (reReadText.equals(text)) {
				identicalReads++;
			} else {
				log.info("The menu was still changing ({} then {} characters), reading it again", text.length(), reReadText.length());
				identicalReads = 1;
			}
			elements = reRead;
			text = reReadText;
		}
		if (identicalReads < MENU_STABLE_READS) {
			log.warn("The menu never settled after {} extra reads, using the last read", MENU_MAX_EXTRA_READS);
			ScreenshotUtilUpdated.capture("menu-not-stable", "menu read", 0);
		}
		return elements;
	}

	/** Joined text of the menu entries; an entry that went stale while reading makes the text unequal, so it is read again. */
	private static String menuText(List<WebElement> elements) {
		StringBuilder text = new StringBuilder();
		for (WebElement element : elements) {
			try {
				text.append(element.getText()).append(' ');
			} catch (StaleElementReferenceException e) {
				text.append("<stale>").append(System.nanoTime());
			}
		}
		return text.toString();
	}

	public String readSettingsMenuText() {
		log.info("Getting the setting ellipses options");
		String str=safeAct.safeFindElement(settingsMenu).getText().trim();
		return str;
	}

	public String readSearchFilterText() {
		log.info("Fetching the data from the global filter in landing page");
		String str=safeAct.safeFindElement(searchFilterPopup).getText().trim();
		return str;
	}

	public String readCountryCode() {
		log.info("Retrieving country code from YouTube logo...");
		String code= safeAct.safeFindElement(countryCodeLabel).getText();
		log.info("Detected country code: {}", code);
		return code;
	}


	// ------------------------------------------------------------------
	// Recover
	// ------------------------------------------------------------------

	/** Recovery step: call right after the ellipses click and before using a dropdown that lives inside the settings menu. */
	public void recoverSettingsMenuIfClosed() {
		if (!settingsMenuOpensWithin(3)) {
			log.warn("Settings menu is not open, opening it before using a dropdown inside it");
			ScreenshotUtilUpdated.capture("menu-not-open", "settings menu", 0);
			openSettingsMenu();
		}
	}

	private boolean settingsMenuOpensWithin(int seconds) {
		try {
			new WebDriverWait(driver, Duration.ofSeconds(seconds)).until(d -> isSettingsMenuOpen());
			return true;
		} catch (TimeoutException e) {
			return false;
		}
	}

	/** The menu counts as open only while at least one of its rows is actually displayed on screen. */
	private boolean isSettingsMenuOpen() {
		try {
			return driver.findElements(settingsMenuRows).stream().anyMatch(WebElement::isDisplayed);
		} catch (StaleElementReferenceException e) {
			return false;
		}
	}

}
