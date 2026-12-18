package main.test.java.tests;

import java.lang.reflect.Proxy;

import org.testng.Assert;
import org.testng.ITestResult;
import org.testng.annotations.Test;

import main.java.yt_multi_lang_ui_validator.utilities.Canary;
import main.test.java.retry.RetryFailedTest;

/**
 * Offline checks (no browser) of the test retry rule: one retry, never after a failed assertion (a wrong text must
 * not turn green on a second try), and no retry at all in canary mode.
 * Run with {@code mvn test -Dsurefire.suiteXmlFiles=src/main/test/java/runners/offline.xml}.
 */
public class RetryRuleTest {

	/** A result that only knows its name and its throwable (the only two things the analyzer reads). */
	private static ITestResult resultWith(Throwable throwable) {
		return (ITestResult) Proxy.newProxyInstance(ITestResult.class.getClassLoader(), new Class<?>[] { ITestResult.class },
				(proxy, method, args) -> {
					if (method.getName().equals("getThrowable")) {
						return throwable;
					}
					if (method.getName().equals("getName")) {
						return "fakeTest";
					}
					throw new UnsupportedOperationException("the retry rule should not call " + method.getName());
				});
	}

	private static void requireNoCanary() {
		// canary mode switches the retry off on purpose; this test is about the normal rule
		Assert.assertFalse(Canary.isCanary(), "run this test without CANARY=true");
	}

	@Test
	public void failedAssertionIsNeverRetried() {
		requireNoCanary();
		Assert.assertFalse(new RetryFailedTest().retry(resultWith(new AssertionError("wrong text"))));
	}

	@Test
	public void failedSoftAssertSummaryIsNeverRetried() {
		requireNoCanary();
		// the loops end with softAssert.assertAll(); what it throws must count as an assertion too
		org.testng.asserts.SoftAssert softAssert = new org.testng.asserts.SoftAssert();
		softAssert.assertEquals("found", "expected");
		AssertionError thrown = null;
		try {
			softAssert.assertAll();
		} catch (AssertionError e) {
			thrown = e;
		}
		Assert.assertNotNull(thrown, "assertAll throws after a soft failure");
		Assert.assertFalse(new RetryFailedTest().retry(resultWith(thrown)));
	}

	@Test
	public void otherErrorIsRetriedExactlyOnce() {
		requireNoCanary();
		RetryFailedTest analyzer = new RetryFailedTest();
		ITestResult result = resultWith(new RuntimeException("page did not open"));
		Assert.assertTrue(analyzer.retry(result), "first failure: one retry");
		Assert.assertFalse(analyzer.retry(result), "second failure: no more retries");
	}

	@Test
	public void failureWithoutAThrowableIsRetriedOnce() {
		requireNoCanary();
		RetryFailedTest analyzer = new RetryFailedTest();
		ITestResult result = resultWith(null);
		Assert.assertTrue(analyzer.retry(result));
		Assert.assertFalse(analyzer.retry(result));
	}

	@Test
	public void eachTestGetsItsOwnRetry() {
		requireNoCanary();
		ITestResult result = resultWith(new RuntimeException("browser crashed"));
		Assert.assertTrue(new RetryFailedTest().retry(result));
		Assert.assertTrue(new RetryFailedTest().retry(result), "a new analyzer (a new test) has its own retry");
	}
}
