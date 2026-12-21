package main.test.java.tests;

import java.io.StringReader;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.xpath.XPathConstants;
import javax.xml.xpath.XPathFactory;

import org.testng.Assert;
import org.testng.annotations.Test;
import org.w3c.dom.Document;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

import main.java.yt_multi_lang_ui_validator.pages.YtLandingPage;

/**
 * Offline checks (no browser) of the search box locator with the JDK's XPath on tiny XML snippets: the usual input and
 * the newer textarea (with the "Ask YouTube" button) are found, look-alikes are not.
 * Run with {@code mvn test -Dsurefire.suiteXmlFiles=src/main/test/java/runners/offline.xml}.
 */
public class SearchBoxLocatorTest {

	private static int found(String snippet) throws Exception {
		Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder()
				.parse(new InputSource(new StringReader("<root>" + snippet + "</root>")));
		NodeList nodes = (NodeList) XPathFactory.newInstance().newXPath().evaluate(YtLandingPage.SEARCH_BOX_XPATH, doc, XPathConstants.NODESET);
		return nodes.getLength();
	}

	@Test
	public void usualInputIsFound() throws Exception {
		Assert.assertEquals(found("<input class=\"ytSearchboxComponentInput yt-searchbox-input title\"/>"), 1);
	}

	@Test
	public void newTextareaIsFound() throws Exception {
		Assert.assertEquals(found("<textarea class=\"ytSearchboxComponentInput ytSearchboxComponentInputTextArea yt-searchbox-input title\" name=\"search_query\" role=\"combobox\"></textarea>"), 1);
	}

	@Test
	public void otherInputIsNotFound() throws Exception {
		Assert.assertEquals(found("<input class=\"someOtherInput\"/>"), 0);
	}

	@Test
	public void otherTextareaIsNotFound() throws Exception {
		Assert.assertEquals(found("<textarea class=\"comment-box\"></textarea>"), 0);
	}

	@Test
	public void textareaWithoutTheSearchboxInputClassIsNotFound() throws Exception {
		Assert.assertEquals(found("<textarea class=\"ytSearchboxComponentInput\"></textarea>"), 0);
	}
}
